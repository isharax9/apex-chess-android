package com.apexchess.app.domain.review

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.engine.EngineScore

enum class MoveClassification(
    val label: String,
    val symbol: String,
    val colorHex: Long,
    val isKeyError: Boolean = false
) {
    BOOK("Book", "B", 0xFFA88865),
    BRILLIANT("Brilliant", "!!", 0xFF1BADA6),
    GREAT("Great", "!", 0xFF5C8BB0),
    BEST("Best", "★", 0xFF81B64C),
    EXCELLENT("Excellent", "✓", 0xFF96BC4B),
    GOOD("Good", "○", 0xFF96AF8B),
    INACCURACY("Inaccuracy", "?!", 0xFFF7C631),
    MISTAKE("Mistake", "?", 0xFFE58F2A, isKeyError = true),
    MISS("Miss", "×", 0xFFFF7769, isKeyError = true),
    BLUNDER("Blunder", "??", 0xFFCA3431, isKeyError = true)
}

data class ClassificationInput(
    val boardBefore: BoardState,
    val playedMove: ChessMove,
    val bestMoveUci: String?,
    val scoreBefore: EngineScore,
    val scoreAfterForMover: EngineScore,
    val epBefore: Double,
    val epAfter: Double,
    val epSecondBest: Double? = null,
    val isBookMove: Boolean = false,
    val previousOpponentEpLoss: Double = 0.0
)

/**
 * Clean-room move quality classifier built on Stockfish's WDL Expected-Points model,
 * Static Exchange Evaluation (for genuine sacrifices), and MultiPV gap analysis.
 */
object MoveClassifier {

    fun classify(input: ClassificationInput): MoveClassification {
        if (input.isBookMove) return MoveClassification.BOOK

        val epLoss = (input.epBefore - input.epAfter).coerceAtLeast(0.0)
        val isEngineBest = input.bestMoveUci != null &&
            input.playedMove.toUci().equals(input.bestMoveUci, ignoreCase = true)

        // Check for missed mate or walked into mate -> always Blunder / Miss
        if (input.scoreBefore.isMate && input.scoreBefore.value > 0 &&
            (!input.scoreAfterForMover.isMate || input.scoreAfterForMover.value <= 0)
        ) {
            return if (input.epAfter < 0.70) MoveClassification.BLUNDER else MoveClassification.MISS
        }
        if ((!input.scoreBefore.isMate || input.scoreBefore.value >= 0) &&
            input.scoreAfterForMover.isMate && input.scoreAfterForMover.value < 0 &&
            input.epBefore > 0.15
        ) {
            return MoveClassification.BLUNDER
        }

        // Brilliant: sound tactical piece sacrifice that is best/near-best in a non-trivial position
        if ((isEngineBest || epLoss <= 0.015) &&
            input.epBefore in 0.25..0.88 &&
            input.epAfter >= 0.45 &&
            isGenuineSacrifice(input.boardBefore, input.playedMove)
        ) {
            return MoveClassification.BRILLIANT
        }

        // Great: only-move that keeps the advantage or saves the game (2nd best drops sharply)
        if ((isEngineBest || epLoss <= 0.015) &&
            input.epSecondBest != null &&
            (input.epBefore - input.epSecondBest) >= 0.18 &&
            input.epAfter >= 0.35
        ) {
            return MoveClassification.GREAT
        }

        if (isEngineBest || epLoss <= 0.006) return MoveClassification.BEST
        if (epLoss <= 0.022) return MoveClassification.EXCELLENT
        if (epLoss <= 0.052) return MoveClassification.GOOD

        // Miss: opponent just blundered a tactical chance and mover missed the punishment
        if (input.previousOpponentEpLoss >= 0.15 && epLoss >= 0.10 && input.epBefore >= 0.65) {
            return MoveClassification.MISS
        }

        if (epLoss <= 0.105) return MoveClassification.INACCURACY
        if (epLoss <= 0.205) return MoveClassification.MISTAKE
        return MoveClassification.BLUNDER
    }

    private fun isGenuineSacrifice(boardBefore: BoardState, move: ChessMove): Boolean {
        val movingPiece = boardBefore.pieceAt(move.from) ?: return false
        if (movingPiece.type == PieceType.PAWN || movingPiece.type == PieceType.KING) return false
        if (move.promotion != null) return false

        // Move places piece into a negative static exchange (loses >= 2 material units if recaptured)
        val see = MoveGenerator.staticExchangeEval(boardBefore, move)
        if (see <= -2) return true

        // Or intentionally leaves another valuable own piece hanging (e.g., Greek gift / decoy)
        val after = MoveGenerator.applyMove(boardBefore, move)
        val mover = boardBefore.sideToMove
        val beforeHanging = countUndefendedValue(boardBefore, mover)
        val afterHanging = countUndefendedValue(after, mover)
        return (afterHanging - beforeHanging) >= 3
    }

    private fun countUndefendedValue(state: BoardState, color: com.apexchess.app.core.chess.PieceColor): Int {
        var total = 0
        for (sq in 0 until 64) {
            val p = state.squares[sq] ?: continue
            if (p.color != color || p.type == PieceType.KING || p.type == PieceType.PAWN) continue
            val attackers = MoveGenerator.attackersOf(state.squares, sq, color.opposite)
            val defenders = MoveGenerator.attackersOf(state.squares, sq, color)
            if (attackers.isNotEmpty() && defenders.isEmpty()) {
                total += p.type.materialValue
            }
        }
        return total
    }
}
