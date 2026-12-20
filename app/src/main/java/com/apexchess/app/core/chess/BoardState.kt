package com.apexchess.app.core.chess

/**
 * Immutable FIDE chess board state with Zobrist position tracking and material summaries.
 */
class BoardState(
    val squares: Array<Piece?>,
    val sideToMove: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantSquare: Int?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
    val zobristHash: Long = Zobrist.compute(squares, sideToMove, castlingRights, enPassantSquare),
    val positionCounts: Map<Long, Int> = mapOf(zobristHash to 1)
) {
    fun pieceAt(square: Int): Piece? = if (square in 0..63) squares[square] else null

    fun kingSquare(color: PieceColor): Int {
        for (sq in 0 until 64) {
            val p = squares[sq]
            if (p != null && p.type == PieceType.KING && p.color == color) return sq
        }
        return -1
    }

    fun materialSum(color: PieceColor): Int {
        var sum = 0
        for (sq in 0 until 64) {
            val p = squares[sq]
            if (p != null && p.color == color) sum += p.type.materialValue
        }
        return sum
    }

    fun materialDiffForWhite(): Int = materialSum(PieceColor.WHITE) - materialSum(PieceColor.BLACK)

    /**
     * Returns pieces captured FROM [victimColor] (i.e., missing compared to standard start counts).
     */
    fun missingPiecesOf(victimColor: PieceColor): List<PieceType> {
        val standard = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        val present = mutableMapOf<PieceType, Int>()
        for (sq in 0 until 64) {
            val p = squares[sq]
            if (p != null && p.color == victimColor && p.type != PieceType.KING) {
                present[p.type] = (present[p.type] ?: 0) + 1
            }
        }
        val missing = mutableListOf<PieceType>()
        for (type in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)) {
            val count = ((standard[type] ?: 0) - (present[type] ?: 0)).coerceAtLeast(0)
            repeat(count) { missing.add(type) }
        }
        return missing
    }

    /** Position-only EPD key (board + side + castling + ep) for ECO opening book lookups. */
    fun toEpdKey(): String = FenCodec.toEpd(this)

    fun toFen(): String = FenCodec.toFen(this)

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun initial(): BoardState = FenCodec.parse(START_FEN)
    }
}
