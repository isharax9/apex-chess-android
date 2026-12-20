package com.apexchess.app.core.chess

/**
 * Deterministic 64-bit Zobrist hash tables (SplitMix64) for threefold repetition & opening lookup.
 */
object Zobrist {
    private val pieceKeys = Array(12) { LongArray(64) }
    private val castlingKeys = LongArray(16)
    private val enPassantFileKeys = LongArray(8)
    val sideToMoveKey: Long

    init {
        var state = 0x9E3779B97F4A7C15uL
        fun nextLong(): Long {
            state += 0x9E3779B97F4A7C15uL
            var z = state
            z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
            z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
            return (z xor (z shr 31)).toLong()
        }

        for (p in 0 until 12) {
            for (sq in 0 until 64) {
                pieceKeys[p][sq] = nextLong()
            }
        }
        for (i in 0 until 16) castlingKeys[i] = nextLong()
        for (f in 0 until 8) enPassantFileKeys[f] = nextLong()
        sideToMoveKey = nextLong()
    }

    fun compute(
        squares: Array<Piece?>,
        sideToMove: PieceColor,
        castling: CastlingRights,
        enPassantSquare: Int?
    ): Long {
        var hash = 0L
        for (sq in 0 until 64) {
            val piece = squares[sq] ?: continue
            hash = hash xor pieceKeys[piece.ordinalIndex][sq]
        }
        if (sideToMove == PieceColor.BLACK) hash = hash xor sideToMoveKey
        hash = hash xor castlingKeys[castling.mask]
        if (enPassantSquare != null) {
            hash = hash xor enPassantFileKeys[Squares.fileOf(enPassantSquare)]
        }
        return hash
    }
}
