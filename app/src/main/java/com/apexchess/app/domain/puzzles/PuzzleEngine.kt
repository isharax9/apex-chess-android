package com.apexchess.app.domain.puzzles

import android.content.Context
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.GameTermination
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.engine.ChessEngineClient
import com.apexchess.app.core.engine.SearchParams
import com.apexchess.app.data.local.PlyAnalysisEntity
import java.time.LocalDate

enum class PuzzleSource {
    CURATED,
    DAILY,
    PERSONAL_MISTAKE
}

data class ChessPuzzle(
    val id: String,
    val number: Int,
    val rating: Int,
    val theme: String,
    val title: String,
    val fen: String,
    /** Sequence of UCI moves starting with the player's move (alternating player / opponent reply / player...). */
    val solutionUci: List<String>,
    val source: PuzzleSource = PuzzleSource.CURATED,
    val hintText: String? = null
) {
    val playerColor: PieceColor
        get() = FenCodec.parse(fen).sideToMove
}

enum class PuzzleMoveVerdict {
    CORRECT_STEP,       // Correct move, opponent has a reply before next player move
    SOLVED,             // Puzzle completely solved (exact solution or Stockfish-verified alternate win/mate!)
    WRONG               // Incorrect move
}

/**
 * Loads the 120+ curated tactical puzzle bank, computes deterministic Daily Puzzles,
 * mines Personal Mistake Puzzles from reviewed games, and verifies moves with Stockfish alternate-win support.
 */
class PuzzleEngine(
    val curatedPuzzles: List<ChessPuzzle>
) {

    fun dailyPuzzle(epochDay: Long = LocalDate.now().toEpochDay()): ChessPuzzle? {
        if (curatedPuzzles.isEmpty()) return null
        val idx = ((epochDay % curatedPuzzles.size) + curatedPuzzles.size).toInt() % curatedPuzzles.size
        return curatedPuzzles[idx].copy(source = PuzzleSource.DAILY)
    }

    fun nextUnsolvedPuzzle(solvedIds: Set<String>, userPuzzleElo: Int): ChessPuzzle? {
        if (curatedPuzzles.isEmpty()) return null
        // Prefer lowest-numbered unsolved puzzle near or above user's progression path
        return curatedPuzzles.firstOrNull { it.id !in solvedIds }
            ?: curatedPuzzles.minByOrNull { kotlin.math.abs(it.rating - userPuzzleElo) }
    }

    /**
     * Converts player's own Mistakes/Misses/Blunders from Room `ply_analyses` into playable personal puzzles!
     */
    fun buildPersonalPuzzles(mistakePlies: List<PlyAnalysisEntity>): List<ChessPuzzle> {
        return mistakePlies.mapIndexedNotNull { idx, ply ->
            val bestUci = ply.bestMoveUci ?: return@mapIndexedNotNull null
            val board = runCatching { FenCodec.parse(ply.fenBefore) }.getOrNull() ?: return@mapIndexedNotNull null
            if (MoveGenerator.findMoveByUci(board, bestUci) == null) return@mapIndexedNotNull null
            ChessPuzzle(
                id = "personal_${ply.gameId}_${ply.plyIndex}",
                number = idx + 1,
                rating = 1100,
                theme = "Your Game Mistake",
                title = "Fix ${ply.sanMove} (${ply.classification.lowercase().replaceFirstChar { it.uppercase() }})",
                fen = ply.fenBefore,
                solutionUci = listOf(bestUci),
                source = PuzzleSource.PERSONAL_MISTAKE,
                hintText = ply.coachExplanation
            )
        }
    }

    /**
     * Evaluates a user's candidate move on step [solutionStepIndex] of [puzzle].
     * Accepts exact solution move, immediate checkmate, or Stockfish-verified alternate winning move
     * (forced mate or within 35 cp of the solution while clearly winning).
     */
    suspend fun verifyMove(
        board: BoardState,
        move: ChessMove,
        puzzle: ChessPuzzle,
        solutionStepIndex: Int,
        engine: ChessEngineClient?
    ): PuzzleMoveVerdict {
        val expectedUci = puzzle.solutionUci.getOrNull(solutionStepIndex)
        val after = MoveGenerator.applyMove(board, move)
        val outcome = MoveGenerator.evaluateOutcome(after)

        // 1. Immediate checkmate ALWAYS solves the puzzle!
        if (outcome.termination == GameTermination.CHECKMATE) {
            return PuzzleMoveVerdict.SOLVED
        }

        // 2. Exact match to curated solution line
        if (expectedUci != null && move.toUci().equals(expectedUci, ignoreCase = true)) {
            return if (solutionStepIndex + 1 >= puzzle.solutionUci.size) {
                PuzzleMoveVerdict.SOLVED
            } else {
                PuzzleMoveVerdict.CORRECT_STEP
            }
        }

        // 3. Stockfish alternate-win verification (if engine available & ready)
        if (engine != null && expectedUci != null) {
            val expectedMove = MoveGenerator.findMoveByUci(board, expectedUci)
            if (expectedMove != null) {
                val expectedAfter = MoveGenerator.applyMove(board, expectedMove)
                val userEval = runCatching {
                    engine.search(SearchParams(fen = after.toFen(), depth = 10, moveTimeMs = 130L, multiPv = 1))
                }.getOrNull()?.topLine?.score
                val expectedEval = runCatching {
                    engine.search(SearchParams(fen = expectedAfter.toFen(), depth = 10, moveTimeMs = 130L, multiPv = 1))
                }.getOrNull()?.topLine?.score

                if (userEval != null && expectedEval != null) {
                    // Scores are from opponent-to-move perspective, so negate for player
                    val userForPlayer = userEval.negate()
                    val expForPlayer = expectedEval.negate()
                    val bothWinningMate = userForPlayer.isMate && userForPlayer.value > 0
                    val nearEquivalentWin = !userForPlayer.isMate && !expForPlayer.isMate &&
                        userForPlayer.value >= 250 && (expForPlayer.value - userForPlayer.value) <= 45
                    if (bothWinningMate || nearEquivalentWin) {
                        return PuzzleMoveVerdict.SOLVED
                    }
                }
            }
        }

        return PuzzleMoveVerdict.WRONG
    }

    companion object {
        fun fromTsvLines(lines: Sequence<String>): PuzzleEngine {
            val list = mutableListOf<ChessPuzzle>()
            var num = 1
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("id\t")) continue
                val parts = trimmed.split('\t')
                if (parts.size < 6) continue
                val moves = parts[5].trim().split(' ').filter { it.isNotBlank() }
                if (moves.isEmpty()) continue
                list.add(
                    ChessPuzzle(
                        id = parts[0].trim(),
                        number = num++,
                        rating = parts[1].trim().toIntOrNull() ?: 800,
                        theme = parts[2].trim(),
                        title = parts[3].trim(),
                        fen = parts[4].trim(),
                        solutionUci = moves,
                        hintText = parts.getOrNull(6)?.trim()?.ifBlank { null }
                    )
                )
            }
            return PuzzleEngine(list)
        }

        fun loadFromAssets(context: Context): PuzzleEngine =
            context.assets.open("puzzles/puzzles.tsv").bufferedReader().useLines { fromTsvLines(it) }
    }
}
