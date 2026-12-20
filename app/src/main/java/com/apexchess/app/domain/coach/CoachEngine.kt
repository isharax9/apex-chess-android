package com.apexchess.app.domain.coach

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.OpeningBook
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.core.chess.Squares
import com.apexchess.app.core.engine.ChessEngineClient
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.SearchParams
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.domain.review.ClassificationInput
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.MoveClassifier
import com.apexchess.app.domain.review.WinProbability

enum class ArrowStyle {
    BEST_MOVE,
    THREAT,
    HINT,
    USER
}

data class BoardArrow(
    val from: Int,
    val to: Int,
    val style: ArrowStyle
)

enum class HintLevel {
    IDEA,
    PIECE,
    EXACT_MOVE
}

data class CoachHint(
    val level: HintLevel,
    val message: String,
    val highlightSquare: Int? = null,
    val arrow: BoardArrow? = null,
    val bestMoveSan: String? = null
)

data class CoachFeedback(
    val classification: MoveClassification,
    val headline: String,
    val explanation: String,
    val playedSan: String,
    val bestMoveUci: String?,
    val bestMoveSan: String?,
    val refutationPvUci: List<String>,
    val arrows: List<BoardArrow>,
    val canRetry: Boolean
)

/**
 * 100% Offline Deterministic Chess Coach powered by Official Stockfish MultiPV
 * and [TacticalDetector]. Drives both live "Play with Coach" sessions and Game Review prose.
 */
class CoachEngine(
    private val openingBook: OpeningBook? = null
) {

    /**
     * Generates concise, human-readable coaching commentary for a move given pre/post Stockfish evaluations.
     */
    fun buildFeedback(
        boardBefore: BoardState,
        playedMove: ChessMove,
        uciHistoryAfter: List<String>,
        bestMoveUci: String?,
        scoreBefore: EngineScore,
        wdlBefore: WdlScore?,
        scoreAfterForOpponent: EngineScore,
        wdlAfterForOpponent: WdlScore?,
        secondBestEp: Double? = null,
        refutationPvUci: List<String> = emptyList(),
        previousOpponentEpLoss: Double = 0.0
    ): CoachFeedback {
        val playedSan = SanFormatter.toSan(boardBefore, playedMove)
        val epBefore = WinProbability.expectedPointsForMover(scoreBefore, wdlBefore)
        val scoreAfterForMover = scoreAfterForOpponent.negate()
        val wdlAfterForMover = wdlAfterForOpponent?.flipped()
        val epAfter = WinProbability.expectedPointsForMover(scoreAfterForMover, wdlAfterForMover)

        val isBook = openingBook?.isInBook(uciHistoryAfter) == true && uciHistoryAfter.size <= 16

        val classification = MoveClassifier.classify(
            ClassificationInput(
                boardBefore = boardBefore,
                playedMove = playedMove,
                bestMoveUci = bestMoveUci,
                scoreBefore = scoreBefore,
                scoreAfterForMover = scoreAfterForMover,
                epBefore = epBefore,
                epAfter = epAfter,
                epSecondBest = secondBestEp,
                isBookMove = isBook,
                previousOpponentEpLoss = previousOpponentEpLoss
            )
        )

        val bestMove = bestMoveUci?.let { MoveGenerator.findMoveByUci(boardBefore, it) }
        val bestMoveSan = bestMove?.let { SanFormatter.toSan(boardBefore, it) }
        val playedMotifs = TacticalDetector.analyzeMove(boardBefore, playedMove)
        val bestMotifs = bestMove?.let { TacticalDetector.analyzeMove(boardBefore, it) }.orEmpty()

        val boardAfter = MoveGenerator.applyMove(boardBefore, playedMove)
        val refutationMove = refutationPvUci.firstOrNull()?.let { MoveGenerator.findMoveByUci(boardAfter, it) }
        val refutationSan = refutationMove?.let { SanFormatter.toSan(boardAfter, it) }

        val explanation = composeExplanation(
            classification = classification,
            playedSan = playedSan,
            bestMoveSan = bestMoveSan,
            playedMotifs = playedMotifs,
            bestMotifs = bestMotifs,
            refutationSan = refutationSan,
            scoreAfterForMover = scoreAfterForMover,
            openingName = if (isBook) openingBook?.identifyOpening(uciHistoryAfter)?.name else null
        )

        val arrows = buildList {
            if (classification.isKeyError || classification == MoveClassification.INACCURACY) {
                if (bestMove != null && bestMove.toUci() != playedMove.toUci()) {
                    add(BoardArrow(bestMove.from, bestMove.to, ArrowStyle.BEST_MOVE))
                }
                if (refutationMove != null) {
                    add(BoardArrow(refutationMove.from, refutationMove.to, ArrowStyle.THREAT))
                }
            }
        }

        val headline = when (classification) {
            MoveClassification.BOOK -> "$playedSan is a Book move"
            MoveClassification.BRILLIANT -> "$playedSan is Brilliant!"
            MoveClassification.GREAT -> "$playedSan is a Great find!"
            MoveClassification.BEST -> "$playedSan is the Best move"
            MoveClassification.EXCELLENT -> "$playedSan is Excellent"
            MoveClassification.GOOD -> "$playedSan is Good"
            MoveClassification.INACCURACY -> "$playedSan is an Inaccuracy"
            MoveClassification.MISTAKE -> "$playedSan is a Mistake"
            MoveClassification.MISS -> "$playedSan Missed a big chance"
            MoveClassification.BLUNDER -> "$playedSan is a Blunder"
        }

        return CoachFeedback(
            classification = classification,
            headline = headline,
            explanation = explanation,
            playedSan = playedSan,
            bestMoveUci = bestMoveUci,
            bestMoveSan = bestMoveSan,
            refutationPvUci = refutationPvUci,
            arrows = arrows,
            canRetry = classification.isKeyError
        )
    }

    /**
     * Generates a 3-stage progressive hint on the player's turn without giving away the answer immediately.
     */
    suspend fun generateHint(
        board: BoardState,
        level: HintLevel,
        engine: ChessEngineClient
    ): CoachHint {
        val searchResult = engine.search(
            SearchParams(
                fen = board.toFen(),
                depth = 13,
                moveTimeMs = 350L,
                multiPv = 1,
                limitStrength = false,
                skillLevel = 20
            )
        )
        val bestMove = MoveGenerator.findMoveByUci(board, searchResult.bestMoveUci)
            ?: MoveGenerator.generateLegalMoves(board).first()
        val bestSan = SanFormatter.toSan(board, bestMove)
        val piece = board.pieceAt(bestMove.from)
        val motifs = TacticalDetector.analyzeMove(board, bestMove)
        val primaryMotif = motifs.firstOrNull()

        return when (level) {
            HintLevel.IDEA -> {
                val clue = when {
                    primaryMotif != null -> when (primaryMotif.motif) {
                        TacticalMotif.CHECKMATE -> "There is a forcing checkmate right here!"
                        TacticalMotif.FORK -> "Look for a move that attacks two targets at once."
                        TacticalMotif.PIN -> "Look for a way to pin an enemy piece to a stronger piece behind it."
                        TacticalMotif.SKEWER -> "Can you skewer two pieces on the same line?"
                        TacticalMotif.CASTLING_SAFETY -> "Think about getting your king to safety and connecting your rooks."
                        TacticalMotif.PASSED_PAWN -> "Look to push your passed pawn forward."
                        TacticalMotif.DEVELOPMENT -> "Bring an undeveloped minor piece into the game."
                        TacticalMotif.CENTER_CONTROL -> "Challenge the center squares with an active move."
                        TacticalMotif.MATERIAL_GAIN -> "Check if one of your opponent's pieces can be won."
                        else -> "Look for the most active move that improves your piece coordination."
                    }
                    bestMove.isCapture -> "Look closely at available captures—one gives you a clear edge."
                    else -> "Look for a quiet improving move that strengthens your pieces."
                }
                CoachHint(level = level, message = clue)
            }

            HintLevel.PIECE -> {
                val pieceLabel = piece?.let { TacticalDetector.pieceName(it.type) } ?: "piece"
                CoachHint(
                    level = level,
                    message = "Try moving your $pieceLabel on ${Squares.toAlgebraic(bestMove.from)}.",
                    highlightSquare = bestMove.from
                )
            }

            HintLevel.EXACT_MOVE -> {
                val detail = primaryMotif?.description ?: "This is Stockfish's strongest continuation."
                CoachHint(
                    level = level,
                    message = "Play $bestSan. $detail",
                    highlightSquare = bestMove.from,
                    arrow = BoardArrow(bestMove.from, bestMove.to, ArrowStyle.HINT),
                    bestMoveSan = bestSan
                )
            }
        }
    }

    private fun composeExplanation(
        classification: MoveClassification,
        playedSan: String,
        bestMoveSan: String?,
        playedMotifs: List<DetectedMotif>,
        bestMotifs: List<DetectedMotif>,
        refutationSan: String?,
        scoreAfterForMover: EngineScore,
        openingName: String?
    ): String {
        val playedDetail = playedMotifs.firstOrNull { it.motif != TacticalMotif.HANGING_PIECE }?.description
        val hangingDetail = playedMotifs.firstOrNull { it.motif == TacticalMotif.HANGING_PIECE }?.description
        val bestDetail = bestMotifs.firstOrNull()?.description

        return when (classification) {
            MoveClassification.BOOK -> {
                if (openingName != null) "Standard opening theory in the $openingName."
                else "A solid book move following well-tested opening theory."
            }

            MoveClassification.BRILLIANT -> {
                val base = "A stunning tactical sacrifice! "
                base + (playedDetail ?: "Even though material is offered, Stockfish confirms the resulting initiative is crushing.")
            }

            MoveClassification.GREAT -> {
                val base = "The only strong move in a critical position. "
                base + (playedDetail ?: "Every alternative gives up significant advantage.")
            }

            MoveClassification.BEST -> {
                playedDetail ?: "Spot on—this matches Stockfish's top choice and maintains maximum pressure."
            }

            MoveClassification.EXCELLENT -> {
                val alt = if (bestMoveSan != null && bestMoveSan != playedSan) " ($bestMoveSan was slightly sharper.)" else ""
                (playedDetail ?: "A very strong, accurate move.") + alt
            }

            MoveClassification.GOOD -> {
                val alt = if (bestMoveSan != null && bestMoveSan != playedSan) " $bestMoveSan was a bit stronger." else ""
                (playedDetail ?: "A reasonable move that keeps the game playable.") + alt
            }

            MoveClassification.INACCURACY -> buildString {
                if (hangingDetail != null) append(hangingDetail).append(' ')
                else append("This lets some of your advantage slip. ")
                if (bestMoveSan != null) {
                    append("$bestMoveSan was stronger")
                    if (bestDetail != null) append(" — ${bestDetail.replaceFirstChar { it.lowercase() }}") else append('.')
                }
            }

            MoveClassification.MISS -> buildString {
                append("Your opponent left an opening, and $playedSan misses the punishing continuation. ")
                if (bestMoveSan != null) {
                    append("$bestMoveSan would have seized a decisive advantage")
                    if (bestDetail != null) append(" (${bestDetail.trimEnd('.')}).") else append('.')
                }
            }

            MoveClassification.MISTAKE, MoveClassification.BLUNDER -> buildString {
                when {
                    scoreAfterForMover.isMate && scoreAfterForMover.value < 0 ->
                        append("This allows a forced checkmate in ${-scoreAfterForMover.value}! ")
                    hangingDetail != null ->
                        append(hangingDetail).append(' ')
                    else ->
                        append("This seriously worsens your position. ")
                }
                if (refutationSan != null) {
                    append("Your opponent can punish it with $refutationSan. ")
                }
                if (bestMoveSan != null && bestMoveSan != playedSan) {
                    append("Better was $bestMoveSan")
                    if (bestDetail != null) append(" — ${bestDetail.replaceFirstChar { it.lowercase() }}") else append('.')
                }
            }
        }.trim()
    }
}
