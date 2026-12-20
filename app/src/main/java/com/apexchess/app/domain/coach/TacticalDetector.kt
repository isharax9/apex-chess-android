package com.apexchess.app.domain.coach

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares
import kotlin.math.abs

enum class TacticalMotif(val title: String) {
    CHECKMATE("Checkmate"),
    FORK("Fork"),
    PIN("Pin"),
    SKEWER("Skewer"),
    HANGING_PIECE("Hanging Piece"),
    BACK_RANK_THREAT("Back-Rank Threat"),
    PROMOTION("Promotion"),
    CASTLING_SAFETY("King Safety"),
    CENTER_CONTROL("Center Control"),
    DEVELOPMENT("Piece Development"),
    PASSED_PAWN("Passed Pawn"),
    MATERIAL_GAIN("Material Gain")
}

data class DetectedMotif(
    val motif: TacticalMotif,
    val description: String,
    val focusSquare: Int? = null
)

/**
 * Pure-Kotlin deterministic tactical & positional chess pattern detector.
 * Inspects board geometry before/after a move to generate human-readable coaching insights offline.
 */
object TacticalDetector {

    private val CENTER_SQUARES = setOf(
        Squares.fromAlgebraic("d4"), Squares.fromAlgebraic("e4"),
        Squares.fromAlgebraic("d5"), Squares.fromAlgebraic("e5")
    )

    fun analyzeMove(boardBefore: BoardState, move: ChessMove): List<DetectedMotif> {
        val motifs = mutableListOf<DetectedMotif>()
        val mover = boardBefore.sideToMove
        val enemy = mover.opposite
        val movingPiece = boardBefore.pieceAt(move.from) ?: return motifs
        val after = MoveGenerator.applyMove(boardBefore, move)

        // 1. Checkmate / Check
        if (MoveGenerator.isInCheck(after)) {
            if (MoveGenerator.generateLegalMoves(after).isEmpty()) {
                motifs.add(DetectedMotif(TacticalMotif.CHECKMATE, "Delivers checkmate!", move.to))
                return motifs
            }
        }

        // 2. Promotion
        if (move.promotion != null) {
            motifs.add(
                DetectedMotif(
                    TacticalMotif.PROMOTION,
                    "Promotes the pawn to a ${pieceName(move.promotion)} on ${Squares.toAlgebraic(move.to)}.",
                    move.to
                )
            )
        }

        // 3. Castling
        if (move.isCastle) {
            motifs.add(
                DetectedMotif(
                    TacticalMotif.CASTLING_SAFETY,
                    "Castles to tuck the king safely away and activate the rook.",
                    move.to
                )
            )
        }

        // 4. Fork detection (piece at move.to attacks >= 2 valuable enemy pieces or King + undefended piece)
        detectFork(after, move.to, mover)?.let { motifs.add(it) }

        // 5. Pin / Skewer detection along slider rays from move.to
        val placedType = move.promotion ?: movingPiece.type
        if (placedType == PieceType.BISHOP || placedType == PieceType.ROOK || placedType == PieceType.QUEEN) {
            detectPinOrSkewer(after, move.to, mover, placedType)?.let { motifs.add(it) }
        }

        // 6. Hanging own piece created or destination square blundered (negative SEE)
        val see = MoveGenerator.staticExchangeEval(boardBefore, move)
        if (see <= -2 && movingPiece.type != PieceType.KING) {
            motifs.add(
                DetectedMotif(
                    TacticalMotif.HANGING_PIECE,
                    "Places the ${pieceName(placedType)} on ${Squares.toAlgebraic(move.to)} where it can be won.",
                    move.to
                )
            )
        } else {
            val newlyHanging = findHangingPieces(after, mover) - findHangingPieces(boardBefore, mover).toSet()
            if (newlyHanging.isNotEmpty()) {
                val sq = newlyHanging.first()
                val p = after.pieceAt(sq)
                if (p != null) {
                    motifs.add(
                        DetectedMotif(
                            TacticalMotif.HANGING_PIECE,
                            "Leaves your ${pieceName(p.type)} on ${Squares.toAlgebraic(sq)} undefended.",
                            sq
                        )
                    )
                }
            }
        }

        // 7. Winning capture
        if (move.capturedPiece != null && see >= 1) {
            motifs.add(
                DetectedMotif(
                    TacticalMotif.MATERIAL_GAIN,
                    "Wins the ${pieceName(move.capturedPiece.type)} on ${Squares.toAlgebraic(move.to)}.",
                    move.to
                )
            )
        }

        // 8. Passed pawn creation
        if (movingPiece.type == PieceType.PAWN && move.promotion == null && isPassedPawn(after, move.to, mover)) {
            motifs.add(
                DetectedMotif(
                    TacticalMotif.PASSED_PAWN,
                    "Advances a passed pawn on ${Squares.toAlgebraic(move.to)} with no enemy pawns blocking it.",
                    move.to
                )
            )
        }

        // 9. Opening development & center control
        if (boardBefore.fullMoveNumber <= 12) {
            val homeRank = if (mover == PieceColor.WHITE) 0 else 7
            if ((movingPiece.type == PieceType.KNIGHT || movingPiece.type == PieceType.BISHOP) &&
                Squares.rankOf(move.from) == homeRank
            ) {
                motifs.add(
                    DetectedMotif(
                        TacticalMotif.DEVELOPMENT,
                        "Develops the ${pieceName(movingPiece.type)} to an active square on ${Squares.toAlgebraic(move.to)}.",
                        move.to
                    )
                )
            }
            if (move.to in CENTER_SQUARES) {
                motifs.add(
                    DetectedMotif(
                        TacticalMotif.CENTER_CONTROL,
                        "Fights for control of the center on ${Squares.toAlgebraic(move.to)}.",
                        move.to
                    )
                )
            }
        }

        // 10. Back-rank danger warning
        if (hasBackRankVulnerability(after, enemy) && (placedType == PieceType.ROOK || placedType == PieceType.QUEEN)) {
            val enemyBackRank = if (enemy == PieceColor.WHITE) 0 else 7
            if (Squares.rankOf(move.to) == enemyBackRank) {
                motifs.add(
                    DetectedMotif(
                        TacticalMotif.BACK_RANK_THREAT,
                        "Invades the opponent's weak back rank on ${Squares.toAlgebraic(move.to)}.",
                        move.to
                    )
                )
            }
        }

        return motifs
    }

    fun findHangingPieces(state: BoardState, color: PieceColor): List<Int> {
        val hanging = mutableListOf<Int>()
        for (sq in 0 until 64) {
            val p = state.squares[sq] ?: continue
            if (p.color != color || p.type == PieceType.KING || p.type == PieceType.PAWN) continue
            val attackers = MoveGenerator.attackersOf(state.squares, sq, color.opposite)
            val defenders = MoveGenerator.attackersOf(state.squares, sq, color)
            if (attackers.isNotEmpty() && defenders.isEmpty()) {
                hanging.add(sq)
            }
        }
        return hanging
    }

    private fun detectFork(state: BoardState, attackerSq: Int, mover: PieceColor): DetectedMotif? {
        val attacker = state.pieceAt(attackerSq) ?: return null
        val enemy = mover.opposite
        val attackedTargets = mutableListOf<Pair<Int, PieceType>>()

        for (sq in 0 until 64) {
            val target = state.squares[sq] ?: continue
            if (target.color != enemy || target.type == PieceType.PAWN) continue
            val attackers = MoveGenerator.attackersOf(state.squares, sq, mover)
            if (attackerSq in attackers) {
                val isMoreValuable = target.type == PieceType.KING || target.type.materialValue > attacker.type.materialValue
                val isUndefended = MoveGenerator.attackersOf(state.squares, sq, enemy).isEmpty()
                if (isMoreValuable || isUndefended) {
                    attackedTargets.add(sq to target.type)
                }
            }
        }

        if (attackedTargets.size >= 2) {
            val t1 = attackedTargets[0]
            val t2 = attackedTargets[1]
            return DetectedMotif(
                TacticalMotif.FORK,
                "Forks the ${pieceName(t1.second)} on ${Squares.toAlgebraic(t1.first)} and the ${pieceName(t2.second)} on ${Squares.toAlgebraic(t2.first)}.",
                attackerSq
            )
        }
        return null
    }

    private fun detectPinOrSkewer(
        state: BoardState,
        sliderSq: Int,
        mover: PieceColor,
        sliderType: PieceType
    ): DetectedMotif? {
        val enemy = mover.opposite
        val dirs = mutableListOf<IntArray>()
        if (sliderType == PieceType.BISHOP || sliderType == PieceType.QUEEN) {
            dirs += listOf(intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1))
        }
        if (sliderType == PieceType.ROOK || sliderType == PieceType.QUEEN) {
            dirs += listOf(intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1))
        }

        val sf = Squares.fileOf(sliderSq)
        val sr = Squares.rankOf(sliderSq)

        for (d in dirs) {
            var f = sf + d[0]
            var r = sr + d[1]
            var firstEnemySq: Int? = null
            var firstEnemyType: PieceType? = null

            while (f in 0..7 && r in 0..7) {
                val sq = Squares.of(f, r)
                val p = state.squares[sq]
                if (p != null) {
                    if (p.color == mover) break
                    if (firstEnemySq == null) {
                        firstEnemySq = sq
                        firstEnemyType = p.type
                    } else {
                        val v1 = if (firstEnemyType == PieceType.KING) 100 else firstEnemyType!!.materialValue
                        val v2 = if (p.type == PieceType.KING) 100 else p.type.materialValue
                        if (v2 > v1 && firstEnemyType != PieceType.PAWN) {
                            return DetectedMotif(
                                TacticalMotif.PIN,
                                "Pins the ${pieceName(firstEnemyType)} on ${Squares.toAlgebraic(firstEnemySq)} against the ${pieceName(p.type)} on ${Squares.toAlgebraic(sq)}.",
                                firstEnemySq
                            )
                        } else if (v1 > v2 && v2 >= 3) {
                            return DetectedMotif(
                                TacticalMotif.SKEWER,
                                "Skewers the ${pieceName(firstEnemyType)} on ${Squares.toAlgebraic(firstEnemySq)} to target the ${pieceName(p.type)} behind it.",
                                firstEnemySq
                            )
                        }
                        break
                    }
                }
                f += d[0]
                r += d[1]
            }
        }
        return null
    }

    private fun isPassedPawn(state: BoardState, pawnSq: Int, color: PieceColor): Boolean {
        val f = Squares.fileOf(pawnSq)
        val r = Squares.rankOf(pawnSq)
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val enemy = color.opposite
        var currR = r + dir
        while (currR in 0..7) {
            for (df in -1..1) {
                val cf = f + df
                if (cf in 0..7) {
                    val p = state.squares[Squares.of(cf, currR)]
                    if (p != null && p.color == enemy && p.type == PieceType.PAWN) return false
                }
            }
            currR += dir
        }
        return (color == PieceColor.WHITE && r >= 4) || (color == PieceColor.BLACK && r <= 3)
    }

    private fun hasBackRankVulnerability(state: BoardState, color: PieceColor): Boolean {
        val kingSq = state.kingSquare(color)
        if (kingSq < 0) return false
        val backRank = if (color == PieceColor.WHITE) 0 else 7
        if (Squares.rankOf(kingSq) != backRank) return false
        val shieldRank = if (color == PieceColor.WHITE) 1 else 6
        val kf = Squares.fileOf(kingSq)
        var blockedCount = 0
        for (df in -1..1) {
            val cf = kf + df
            if (cf in 0..7) {
                val p = state.squares[Squares.of(cf, shieldRank)]
                if (p != null && p.color == color && p.type == PieceType.PAWN) blockedCount++
            }
        }
        return blockedCount >= 2 && abs(kf - 4) >= 1
    }

    fun pieceName(type: PieceType): String = when (type) {
        PieceType.PAWN -> "pawn"
        PieceType.KNIGHT -> "knight"
        PieceType.BISHOP -> "bishop"
        PieceType.ROOK -> "rook"
        PieceType.QUEEN -> "queen"
        PieceType.KING -> "king"
    }
}
