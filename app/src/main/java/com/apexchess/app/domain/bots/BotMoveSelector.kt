package com.apexchess.app.domain.bots

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.engine.ChessEngineClient
import com.apexchess.app.core.engine.EngineLine
import com.apexchess.app.core.engine.SearchParams
import kotlin.math.exp
import kotlin.random.Random

data class BotMoveDecision(
    val move: ChessMove,
    val chosenFromBook: Boolean,
    val quip: String? = null
)

/**
 * Hybrid Multi-Tier Bot Move Selector built on Official Stockfish:
 * - Elo < 1320 (below Stockfish's LowestElo=1320): shallow MultiPV search + calibrated
 *   Boltzmann temperature sampling & controlled blunder rate for authentic human beginner play.
 * - Elo 1320..3190: Official Stockfish native UCI_LimitStrength + UCI_Elo + style bias.
 * - Elo > 3190: Unrestricted full-strength Official Stockfish NNUE.
 */
class BotMoveSelector(
    private val random: Random = Random.Default
) {

    suspend fun selectMove(
        bot: BotProfile,
        board: BoardState,
        uciHistory: List<String>,
        engine: ChessEngineClient
    ): BotMoveDecision {
        // 1. Check bot opening repertoire (with 75% adherence for natural variety)
        if (uciHistory.size < 8 && bot.openingRepertoire.isNotEmpty() && random.nextDouble() < 0.75) {
            val matchingNextMoves = bot.openingRepertoire.mapNotNull { line ->
                if (line.size > uciHistory.size && line.subList(0, uciHistory.size) == uciHistory) {
                    line[uciHistory.size]
                } else null
            }.distinct()

            if (matchingNextMoves.isNotEmpty()) {
                val chosenUci = matchingNextMoves[random.nextInt(matchingNextMoves.size)]
                val legalMove = MoveGenerator.findMoveByUci(board, chosenUci)
                if (legalMove != null) {
                    return BotMoveDecision(move = legalMove, chosenFromBook = true)
                }
            }
        }

        // 2. Band-specific Stockfish search
        val chosenMove = when {
            bot.elo < 1320 -> selectLowEloMove(bot, board, engine)
            bot.elo <= 3190 -> selectNativeEloMove(bot, board, engine)
            else -> selectUnrestrictedMove(board, engine)
        }

        return BotMoveDecision(
            move = chosenMove,
            chosenFromBook = false,
            quip = pickContextualQuip(bot, board, chosenMove)
        )
    }

    private suspend fun selectLowEloMove(
        bot: BotProfile,
        board: BoardState,
        engine: ChessEngineClient
    ): ChessMove {
        val legalMoves = MoveGenerator.generateLegalMoves(board)
        require(legalMoves.isNotEmpty()) { "No legal moves for bot" }
        if (legalMoves.size == 1) return legalMoves[0]

        val depth = when {
            bot.elo <= 400 -> 1
            bot.elo <= 750 -> 2
            bot.elo <= 1050 -> 3
            else -> 4
        }
        val nodes = when {
            bot.elo <= 400 -> 120L
            bot.elo <= 750 -> 350L
            bot.elo <= 1050 -> 900L
            else -> 2200L
        }

        val result = engine.search(
            SearchParams(
                fen = board.toFen(),
                depth = depth,
                nodes = nodes,
                multiPv = minOf(12, legalMoves.size),
                limitStrength = false,
                skillLevel = 0
            )
        )

        val candidates = result.lines
            .mapNotNull { line ->
                val uci = line.bestMoveUci ?: return@mapNotNull null
                val m = MoveGenerator.findMoveByUci(board, uci) ?: return@mapNotNull null
                m to line
            }

        if (candidates.isEmpty()) {
            return MoveGenerator.findMoveByUci(board, result.bestMoveUci) ?: legalMoves.first()
        }

        return sampleFromCandidates(bot, board, candidates)
    }

    /**
     * Exposed internally for deterministic JVM unit testing of low-Elo Boltzmann distribution.
     */
    internal fun sampleFromCandidates(
        bot: BotProfile,
        board: BoardState,
        candidates: List<Pair<ChessMove, EngineLine>>
    ): ChessMove {
        // Normalize candidate scores in centipawns
        val scored = candidates.map { (move, line) ->
            var cp = if (line.score.isMate) {
                if (line.score.value > 0) 3000 - line.score.value * 10 else -3000 - line.score.value * 10
            } else {
                line.score.value
            }
            cp += styleBonusCp(bot.style, board, move)
            move to cp
        }.sortedByDescending { it.second }

        val bestCp = scored.first().second

        // Calibrated temperature (higher = more random/human mistakes; lower = sharper)
        val temperature = when {
            bot.elo <= 300 -> 260.0
            bot.elo <= 500 -> 185.0
            bot.elo <= 700 -> 130.0
            bot.elo <= 900 -> 88.0
            bot.elo <= 1100 -> 58.0
            else -> 36.0
        }

        // Cap maximum blunder drop for casual bots so 1000+ bots don't randomly throw queens every move
        val maxAllowedDrop = when {
            bot.elo <= 350 -> 650
            bot.elo <= 600 -> 420
            bot.elo <= 850 -> 280
            bot.elo <= 1100 -> 180
            else -> 120
        }

        val filtered = scored.filter { (bestCp - it.second) <= maxAllowedDrop }.ifEmpty { listOf(scored.first()) }
        val weights = filtered.map { (_, cp) ->
            exp(((cp - bestCp).toDouble()) / temperature)
        }
        val totalWeight = weights.sum()
        var roll = random.nextDouble() * totalWeight
        for (i in filtered.indices) {
            roll -= weights[i]
            if (roll <= 0.0) return filtered[i].first
        }
        return filtered.first().first
    }

    private suspend fun selectNativeEloMove(
        bot: BotProfile,
        board: BoardState,
        engine: ChessEngineClient
    ): ChessMove {
        val thinkMs = when {
            bot.elo < 1800 -> 280L
            bot.elo < 2400 -> 450L
            else -> 650L
        }
        val multiPv = if (bot.style == BotStyle.BALANCED || bot.style == BotStyle.UNRESTRICTED) 1 else 3
        val result = engine.search(
            SearchParams(
                fen = board.toFen(),
                moveTimeMs = thinkMs,
                multiPv = multiPv,
                limitStrength = true,
                uciElo = bot.elo.coerceIn(1320, 3190)
            )
        )

        if (multiPv > 1 && result.lines.size >= 2) {
            val top = result.lines.first()
            val topCp = if (top.score.isMate) 9999 else top.score.value
            val bestStyled = result.lines
                .mapNotNull { line ->
                    val move = line.bestMoveUci?.let { MoveGenerator.findMoveByUci(board, it) }
                        ?: return@mapNotNull null
                    val cp = if (line.score.isMate) {
                        if (line.score.value > 0) 9999 else -9999
                    } else line.score.value
                    if (topCp - cp <= 25) {
                        move to (cp + styleBonusCp(bot.style, board, move))
                    } else null
                }
                .maxByOrNull { it.second }
                ?.first
            if (bestStyled != null) return bestStyled
        }

        return MoveGenerator.findMoveByUci(board, result.bestMoveUci)
            ?: MoveGenerator.generateLegalMoves(board).first()
    }

    private suspend fun selectUnrestrictedMove(
        board: BoardState,
        engine: ChessEngineClient
    ): ChessMove {
        val result = engine.search(
            SearchParams(
                fen = board.toFen(),
                moveTimeMs = 900L,
                multiPv = 1,
                limitStrength = false,
                skillLevel = 20
            )
        )
        return MoveGenerator.findMoveByUci(board, result.bestMoveUci)
            ?: MoveGenerator.generateLegalMoves(board).first()
    }

    private fun styleBonusCp(style: BotStyle, board: BoardState, move: ChessMove): Int {
        val after = MoveGenerator.applyMove(board, move)
        val givesCheck = MoveGenerator.isInCheck(after)
        return when (style) {
            BotStyle.AGGRESSIVE -> (if (givesCheck) 22 else 0) + (if (move.isCapture) 12 else 0)
            BotStyle.TACTICAL -> (if (givesCheck) 18 else 0) + (if (move.isCapture) 16 else 0)
            BotStyle.SOLID -> (if (move.isCastle) 25 else 0) - (if (move.isCapture) 6 else 0)
            BotStyle.ENDGAME -> if (move.isCapture) 15 else 0
            BotStyle.BALANCED, BotStyle.UNRESTRICTED -> 0
        }
    }

    private fun pickContextualQuip(bot: BotProfile, board: BoardState, move: ChessMove): String? {
        if (random.nextDouble() > 0.35) return null
        val after = MoveGenerator.applyMove(board, move)
        return when {
            MoveGenerator.isInCheck(after) && bot.checkQuips.isNotEmpty() ->
                bot.checkQuips[random.nextInt(bot.checkQuips.size)]
            move.isCapture && bot.captureQuips.isNotEmpty() ->
                bot.captureQuips[random.nextInt(bot.captureQuips.size)]
            else -> null
        }
    }
}
