package com.apexchess.app.core.chess

object FenCodec {

    fun parse(fen: String): BoardState {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN (expected at least 4 fields): $fen" }

        val squares = arrayOfNulls<Piece>(64)
        val ranks = parts[0].split('/')
        require(ranks.size == 8) { "Invalid FEN board ranks: $fen" }

        for (rIdx in 0 until 8) {
            val rank = 7 - rIdx
            var file = 0
            for (ch in ranks[rIdx]) {
                if (ch.isDigit()) {
                    file += ch - '0'
                } else {
                    require(file in 0..7) { "FEN rank overflow in ${ranks[rIdx]}" }
                    squares[Squares.of(file, rank)] = Piece.fromFenChar(ch)
                        ?: error("Unknown FEN piece char '$ch'")
                    file++
                }
            }
            require(file == 8) { "FEN rank incomplete: ${ranks[rIdx]}" }
        }

        val sideToMove = when (parts[1]) {
            "w" -> PieceColor.WHITE
            "b" -> PieceColor.BLACK
            else -> error("Invalid FEN side to move: ${parts[1]}")
        }

        val castling = CastlingRights.fromFen(parts[2])
        val ep = if (parts[3] == "-") null else Squares.fromAlgebraic(parts[3])
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

        return BoardState(
            squares = squares,
            sideToMove = sideToMove,
            castlingRights = castling,
            enPassantSquare = ep,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove
        )
    }

    fun toEpd(state: BoardState): String = buildString {
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = state.squares[Squares.of(file, rank)]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        append(empty)
                        empty = 0
                    }
                    append(p.toFenChar())
                }
            }
            if (empty > 0) append(empty)
            if (rank > 0) append('/')
        }
        append(' ')
        append(if (state.sideToMove == PieceColor.WHITE) 'w' else 'b')
        append(' ')
        append(state.castlingRights.toFen())
        append(' ')
        append(state.enPassantSquare?.let { Squares.toAlgebraic(it) } ?: "-")
    }

    fun toFen(state: BoardState): String =
        "${toEpd(state)} ${state.halfMoveClock} ${state.fullMoveNumber}"
}
