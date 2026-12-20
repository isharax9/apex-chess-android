package com.apexchess.app.domain.review

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.OpeningBook
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.core.engine.ChessEngineClient
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.SearchParams
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.domain.coach.CoachEngine
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

enum class ReviewSpeed(val label: String, val depth: Int, val moveTimeMs: Long) {
    FAST("Fast", depth = 13, moveTimeMs = 140L),
    BALANCED("Balanced", depth = 16, moveTimeMs = 280L),
    DEEP("Deep", depth = 19, moveTimeMs = 550L)
}

data class ReviewProgress(
    val completedPlies: Int,
    val totalPlies: Int,
    val currentMoveSan: String = ""
) {
    val fraction: Float
        get() = if (totalPlies <= 0) 0f else (completedPlies.toFloat() / totalPlies).coerceIn(0f, 1f)
}

data class PlyReview(
    val plyIndex: Int, // 1-based ply index (1 = White's 1st move)
    val moverColor: PieceColor,
    val uciMove: String,
    val sanMove: String,
    val fenBefore: String,
    val fenAfter: String,
    val scoreAfterForWhite: EngineScore,
    val wdlAfterForWhite: WdlScore?,
    val whiteEpAfter: Double,
    val epLoss: Double,
    val classification: MoveClassification,
    val bestMoveUci: String?,
    val bestMoveSan: String?,
    val refutationPvUci: List<String>,
    val coachHeadline: String,
    val coachExplanation: String
)

data class GameReviewReport(
    val startFen: String,
    val openingEco: String?,
    val openingName: String?,
    val whiteAccuracy: Double,
    val blackAccuracy: Double,
    val whiteEstimatedElo: Int,
    val blackEstimatedElo: Int,
    val whiteCounts: Map<MoveClassification, Int>,
    val blackCounts: Map<MoveClassification, Int>,
    val plies: List<PlyReview>
) {
    val keyMomentPlies: List<PlyReview>
        get() = plies.filter {
            it.classification.isKeyError ||
                it.classification == MoveClassification.BRILLIANT ||
                it.classification == MoveClassification.GREAT
        }

    fun mistakesFor(color: PieceColor): List<PlyReview> =
        plies.filter { it.moverColor == color && it.classification.isKeyError }
}

/**
 * Full-game local Official Stockfish review pipeline.
 * Evaluates every position once (reusing post-move evaluation as the next ply's pre-move baseline!)
 * with MultiPV = 2 and UCI_ShowWDL = true, doubling throughput while retaining Great/Brilliant/Miss precision.
 */
class GameReviewPipeline(
    private val engine: ChessEngineClient,
    private val openingBook: OpeningBook? = null,
    private val coachEngine: CoachEngine = CoachEngine(openingBook)
) {

    suspend fun reviewGame(
        moves: List<ChessMove>,
        startFen: String = BoardState.START_FEN,
        resultPgn: String = "*",
        speed: ReviewSpeed = ReviewSpeed.FAST,
        onProgress: (ReviewProgress) -> Unit = {}
    ): GameReviewReport {
        engine.newGame()

        val states = ArrayList<BoardState>(moves.size + 1)
        var cursor = FenCodec.parse(startFen)
        states.add(cursor)
        for (m in moves) {
            cursor = MoveGenerator.applyMove(cursor, m)
            states.add(cursor)
        }

        val uciList = moves.map { it.toUci() }
        val opening = openingBook?.identifyOpening(uciList)

        data class PosEval(
            val bestMoveUci: String?,
            val scoreForMover: EngineScore,
            val wdlForMover: WdlScore?,
            val secondBestEpForMover: Double?,
            val topPvUci: List<String>
        )

        suspend fun evaluatePosition(state: BoardState): PosEval {
            val outcome = MoveGenerator.evaluateOutcome(state)
            if (outcome.isOver) {
                val terminalScore = when {
                    outcome.winner == null -> EngineScore.EQUAL
                    outcome.winner == state.sideToMove -> EngineScore(isMate = true, value = 1)
                    else -> EngineScore(isMate = true, value = -1)
                }
                val terminalWdl = when {
                    outcome.winner == null -> WdlScore(0, 1000, 0)
                    outcome.winner == state.sideToMove -> WdlScore(1000, 0, 0)
                    else -> WdlScore(0, 0, 1000)
                }
                return PosEval(null, terminalScore, terminalWdl, null, emptyList())
            }

            val legalCount = MoveGenerator.generateLegalMoves(state).size
            val res = engine.search(
                SearchParams(
                    fen = state.toFen(),
                    depth = speed.depth,
                    moveTimeMs = speed.moveTimeMs,
                    multiPv = minOf(2, legalCount),
                    limitStrength = false,
                    skillLevel = 20
                )
            )
            val line1 = res.lines.firstOrNull { it.multiPv == 1 } ?: res.topLine
            val line2 = res.lines.firstOrNull { it.multiPv == 2 }
            val secondEp = line2?.let { WinProbability.expectedPointsForMover(it.score, it.wdl) }
            return PosEval(
                bestMoveUci = line1?.bestMoveUci ?: res.bestMoveUci.takeIf { it != "(none)" },
                scoreForMover = line1?.score ?: EngineScore.EQUAL,
                wdlForMover = line1?.wdl,
                secondBestEpForMover = secondEp,
                topPvUci = line1?.pvMoves.orEmpty()
            )
        }

        val plies = ArrayList<PlyReview>(moves.size)
        onProgress(ReviewProgress(0, moves.size))

        var prevEval = if (moves.isNotEmpty()) evaluatePosition(states[0]) else null
        var prevOpponentEpLoss = 0.0

        val whiteEpLosses = mutableListOf<Double>()
        val whiteEpBeforeList = mutableListOf<Double>()
        val blackEpLosses = mutableListOf<Double>()
        val blackEpBeforeList = mutableListOf<Double>()

        for (i in moves.indices) {
            currentCoroutineContext().ensureActive()
            val boardBefore = states[i]
            val boardAfter = states[i + 1]
            val move = moves[i]
            val san = SanFormatter.toSan(boardBefore, move)

            val evalBefore = prevEval!!
            val evalAfter = evaluatePosition(boardAfter)
            prevEval = evalAfter

            val epBeforeMover = WinProbability.expectedPointsForMover(evalBefore.scoreForMover, evalBefore.wdlForMover)
            val scoreAfterForMover = evalAfter.scoreForMover.negate()
            val wdlAfterForMover = evalAfter.wdlForMover?.flipped()
            val epAfterMover = WinProbability.expectedPointsForMover(scoreAfterForMover, wdlAfterForMover)
            val epLoss = (epBeforeMover - epAfterMover).coerceAtLeast(0.0)

            val historyPrefix = uciList.subList(0, i + 1)
            val feedback = coachEngine.buildFeedback(
                boardBefore = boardBefore,
                playedMove = move,
                uciHistoryAfter = historyPrefix,
                bestMoveUci = evalBefore.bestMoveUci,
                scoreBefore = evalBefore.scoreForMover,
                wdlBefore = evalBefore.wdlForMover,
                scoreAfterForOpponent = evalAfter.scoreForMover,
                wdlAfterForOpponent = evalAfter.wdlForMover,
                secondBestEp = evalBefore.secondBestEpForMover,
                refutationPvUci = evalAfter.topPvUci,
                previousOpponentEpLoss = prevOpponentEpLoss
            )

            val isWhiteAfter = boardAfter.sideToMove == PieceColor.WHITE
            val scoreWhiteAfter = evalAfter.scoreForMover.toWhitePerspective(isWhiteAfter)
            val wdlWhiteAfter = evalAfter.wdlForMover?.let { if (isWhiteAfter) it else it.flipped() }
            val whiteEpAfter = WinProbability.expectedPointsForWhite(
                evalAfter.scoreForMover,
                evalAfter.wdlForMover,
                isWhiteAfter
            )

            if (boardBefore.sideToMove == PieceColor.WHITE) {
                whiteEpLosses.add(epLoss)
                whiteEpBeforeList.add(epBeforeMover)
            } else {
                blackEpLosses.add(epLoss)
                blackEpBeforeList.add(epBeforeMover)
            }

            plies.add(
                PlyReview(
                    plyIndex = i + 1,
                    moverColor = boardBefore.sideToMove,
                    uciMove = move.toUci(),
                    sanMove = san,
                    fenBefore = boardBefore.toFen(),
                    fenAfter = boardAfter.toFen(),
                    scoreAfterForWhite = scoreWhiteAfter,
                    wdlAfterForWhite = wdlWhiteAfter,
                    whiteEpAfter = whiteEpAfter,
                    epLoss = epLoss,
                    classification = feedback.classification,
                    bestMoveUci = evalBefore.bestMoveUci,
                    bestMoveSan = feedback.bestMoveSan,
                    refutationPvUci = evalAfter.topPvUci,
                    coachHeadline = feedback.headline,
                    coachExplanation = feedback.explanation
                )
            )

            prevOpponentEpLoss = epLoss
            onProgress(ReviewProgress(i + 1, moves.size, san))
        }

        val whiteAcc = AccuracyCalculator.gameAccuracy(whiteEpLosses, whiteEpBeforeList)
        val blackAcc = AccuracyCalculator.gameAccuracy(blackEpLosses, blackEpBeforeList)

        val whiteCounts = MoveClassification.entries.associateWith { c ->
            plies.count { it.moverColor == PieceColor.WHITE && it.classification == c }
        }
        val blackCounts = MoveClassification.entries.associateWith { c ->
            plies.count { it.moverColor == PieceColor.BLACK && it.classification == c }
        }

        val whiteWon = resultPgn == "1-0"
        val blackWon = resultPgn == "0-1"
        val drew = resultPgn == "1/2-1/2"

        return GameReviewReport(
            startFen = startFen,
            openingEco = opening?.eco,
            openingName = opening?.name,
            whiteAccuracy = whiteAcc,
            blackAccuracy = blackAcc,
            whiteEstimatedElo = AccuracyCalculator.estimatePerformanceRating(whiteAcc, whiteWon, drew),
            blackEstimatedElo = AccuracyCalculator.estimatePerformanceRating(blackAcc, blackWon, drew),
            whiteCounts = whiteCounts,
            blackCounts = blackCounts,
            plies = plies
        )
    }
}
