package com.apexchess.app.core.chess

object SanFormatter {

    fun toSan(state: BoardState, move: ChessMove): String {
        val piece = state.pieceAt(move.from)
            ?: error("No piece at ${Squares.toAlgebraic(move.from)}")

        val base = when {
            move.isCastleKingside -> "O-O"
            move.isCastleQueenside -> "O-O-O"
            piece.type == PieceType.PAWN -> buildString {
                if (move.isCapture) {
                    append(('a'.code + Squares.fileOf(move.from)).toChar())
                    append('x')
                }
                append(Squares.toAlgebraic(move.to))
                if (move.promotion != null) {
                    append('=')
                    append(move.promotion.sanLetter)
                }
            }
            else -> buildString {
                append(piece.type.sanLetter)
                val ambiguous = MoveGenerator.generateLegalMoves(state).filter { other ->
                    other.from != move.from &&
                        other.to == move.to &&
                        state.pieceAt(other.from)?.type == piece.type
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { Squares.fileOf(it.from) == Squares.fileOf(move.from) }
                    val sameRank = ambiguous.any { Squares.rankOf(it.from) == Squares.rankOf(move.from) }
                    when {
                        !sameFile -> append(('a'.code + Squares.fileOf(move.from)).toChar())
                        !sameRank -> append(('1'.code + Squares.rankOf(move.from)).toChar())
                        else -> append(Squares.toAlgebraic(move.from))
                    }
                }
                if (move.isCapture) append('x')
                append(Squares.toAlgebraic(move.to))
            }
        }

        val after = MoveGenerator.applyMove(state, move)
        val suffix = if (MoveGenerator.isInCheck(after)) {
            if (MoveGenerator.generateLegalMoves(after).isEmpty()) "#" else "+"
        } else ""

        return base + suffix
    }

    fun parseSan(state: BoardState, rawSan: String): ChessMove? {
        val cleaned = rawSan.trim()
            .replace("0-0-0", "O-O-O")
            .replace("0-0", "O-O")
            .trimEnd('+', '#', '!', '?')

        val legal = MoveGenerator.generateLegalMoves(state)
        for (move in legal) {
            val formatted = toSan(state, move).trimEnd('+', '#')
            if (formatted == cleaned) return move
        }
        // Fallback: allow UCI strings directly
        return legal.firstOrNull { it.toUci().equals(cleaned, ignoreCase = true) }
    }

    /** Formats a UCI PV line (`["e2e4", "e7e5", ...]`) into readable SAN moves. */
    fun formatPvLine(startState: BoardState, uciMoves: List<String>, maxPlies: Int = 8): List<String> {
        val result = mutableListOf<String>()
        var current = startState
        for (uci in uciMoves.take(maxPlies)) {
            val move = MoveGenerator.findMoveByUci(current, uci) ?: break
            result.add(toSan(current, move))
            current = MoveGenerator.applyMove(current, move)
        }
        return result
    }

    /**
     * Converts ASCII SAN (`Nf3+`, `Qd8#`, `e8=Q+`) into Figurine Algebraic Notation (`♘f3+`, `♕d8#`, `e8=♕+`).
     * Castling (`O-O`, `O-O-O`) and pawn moves remain clean and readable.
     */
    fun toFigurineSan(san: String, isWhiteMove: Boolean = true): String {
        if (san.isEmpty() || san.startsWith("O-O")) return san
        fun glyph(letter: Char): String = when (letter) {
            'K' -> if (isWhiteMove) "♔" else "♚"
            'Q' -> if (isWhiteMove) "♕" else "♛"
            'R' -> if (isWhiteMove) "♖" else "♜"
            'B' -> if (isWhiteMove) "♗" else "♝"
            'N' -> if (isWhiteMove) "♘" else "♞"
            else -> letter.toString()
        }

        val sb = StringBuilder(san.length + 2)
        val first = san[0]
        if (first in charArrayOf('K', 'Q', 'R', 'B', 'N')) {
            sb.append(glyph(first))
            var i = 1
            while (i < san.length) {
                val c = san[i]
                if (c == '=' && i + 1 < san.length && san[i + 1] in charArrayOf('Q', 'R', 'B', 'N')) {
                    sb.append('=').append(glyph(san[i + 1]))
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
        } else {
            var i = 0
            while (i < san.length) {
                val c = san[i]
                if (c == '=' && i + 1 < san.length && san[i + 1] in charArrayOf('Q', 'R', 'B', 'N')) {
                    sb.append('=').append(glyph(san[i + 1]))
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
        }
        return sb.toString()
    }
}
