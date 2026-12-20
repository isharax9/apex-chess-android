package com.apexchess.app.core.chess

enum class PieceColor {
    WHITE, BLACK;

    val opposite: PieceColor
        get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val fenChar: Char, val sanLetter: String, val materialValue: Int) {
    PAWN('p', "", 1),
    KNIGHT('n', "N", 3),
    BISHOP('b', "B", 3),
    ROOK('r', "R", 5),
    QUEEN('q', "Q", 9),
    KING('k', "K", 0);

    companion object {
        val PROMOTIONS = listOf(QUEEN, ROOK, BISHOP, KNIGHT)

        fun fromUciChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'q' -> QUEEN
            'r' -> ROOK
            'b' -> BISHOP
            'n' -> KNIGHT
            'p' -> PAWN
            'k' -> KING
            else -> null
        }
    }
}

data class Piece(
    val type: PieceType,
    val color: PieceColor
) {
    fun toFenChar(): Char =
        if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar

    val ordinalIndex: Int
        get() = (if (color == PieceColor.WHITE) 0 else 6) + type.ordinal

    companion object {
        fun fromFenChar(c: Char): Piece? {
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = PieceType.fromUciChar(c) ?: return null
            return Piece(type, color)
        }
    }
}

object Squares {
    fun of(file: Int, rank: Int): Int = (rank shl 3) or file
    fun fileOf(square: Int): Int = square and 7
    fun rankOf(square: Int): Int = square ushr 3
    fun isLightSquare(square: Int): Boolean = ((fileOf(square) + rankOf(square)) and 1) == 1

    fun toAlgebraic(square: Int): String {
        val file = ('a'.code + fileOf(square)).toChar()
        val rank = ('1'.code + rankOf(square)).toChar()
        return "$file$rank"
    }

    fun fromAlgebraic(str: String): Int {
        require(str.length == 2) { "Invalid square: $str" }
        val file = str[0].lowercaseChar() - 'a'
        val rank = str[1] - '1'
        require(file in 0..7 && rank in 0..7) { "Square out of bounds: $str" }
        return of(file, rank)
    }

    const val A1 = 0; const val B1 = 1; const val C1 = 2; const val D1 = 3
    const val E1 = 4; const val F1 = 5; const val G1 = 6; const val H1 = 7
    const val A8 = 56; const val B8 = 57; const val C8 = 58; const val D8 = 59
    const val E8 = 60; const val F8 = 61; const val G8 = 62; const val H8 = 63
}

data class CastlingRights(
    val whiteKingside: Boolean = true,
    val whiteQueenside: Boolean = true,
    val blackKingside: Boolean = true,
    val blackQueenside: Boolean = true
) {
    val mask: Int
        get() = (if (whiteKingside) 1 else 0) or
            (if (whiteQueenside) 2 else 0) or
            (if (blackKingside) 4 else 0) or
            (if (blackQueenside) 8 else 0)

    fun toFen(): String = buildString {
        if (whiteKingside) append('K')
        if (whiteQueenside) append('Q')
        if (blackKingside) append('k')
        if (blackQueenside) append('q')
        if (isEmpty()) append('-')
    }

    companion object {
        val ALL = CastlingRights(true, true, true, true)
        val NONE = CastlingRights(false, false, false, false)

        fun fromFen(str: String): CastlingRights = CastlingRights(
            whiteKingside = 'K' in str,
            whiteQueenside = 'Q' in str,
            blackKingside = 'k' in str,
            blackQueenside = 'q' in str
        )
    }
}

data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val capturedPiece: Piece? = null
) {
    val isCapture: Boolean get() = capturedPiece != null || isEnPassant
    val isCastle: Boolean get() = isCastleKingside || isCastleQueenside

    fun toUci(): String = buildString(5) {
        append(Squares.toAlgebraic(from))
        append(Squares.toAlgebraic(to))
        if (promotion != null) append(promotion.fenChar)
    }
}

enum class GameTermination {
    IN_PROGRESS,
    CHECKMATE,
    STALEMATE,
    DRAW_FIFTY_MOVE,
    DRAW_THREEFOLD,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_AGREED,
    RESIGNED,
    TIMEOUT
}

data class GameOutcome(
    val termination: GameTermination,
    val winner: PieceColor? = null
) {
    val isOver: Boolean get() = termination != GameTermination.IN_PROGRESS

    val pgnResult: String
        get() = when {
            !isOver -> "*"
            winner == PieceColor.WHITE -> "1-0"
            winner == PieceColor.BLACK -> "0-1"
            else -> "1/2-1/2"
        }
}
