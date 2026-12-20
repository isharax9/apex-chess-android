package com.apexchess.app.ui.audio

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.GameOutcome
import com.apexchess.app.core.chess.GameTermination
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares

/**
 * Pure-Kotlin speech formatter that transforms chess moves, SAN notation, and coach prose
 * into natural spoken English tailored for neural mobile TTS engines (Samsung TTS, Google Speech, etc.).
 */
object ChessSpeechFormatter {

    fun pieceSpokenName(type: PieceType): String = when (type) {
        PieceType.PAWN -> "Pawn"
        PieceType.KNIGHT -> "Knight"
        PieceType.BISHOP -> "Bishop"
        PieceType.ROOK -> "Rook"
        PieceType.QUEEN -> "Queen"
        PieceType.KING -> "King"
    }

    /**
     * Formats an algebraic square ("f3") into crisp spoken form ("f 3") so neural TTS
     * never mispronounces coordinates like "a4", "b2", or "c4" as abbreviations or words.
     */
    fun spokenSquare(square: Int): String {
        val alg = Squares.toAlgebraic(square)
        return "${alg[0]} ${alg[1]}"
    }

    /**
     * Generates a natural spoken move callout for live matches, puzzles, and lessons.
     * Examples:
     * - "Knight to f 3"
     * - "Bishop takes c 6, check!"
     * - "Castles kingside"
     * - "Pawn promotes to Queen on e 8, checkmate! White wins."
     */
    fun formatMoveAnnouncement(
        boardBefore: BoardState,
        move: ChessMove,
        boardAfter: BoardState,
        outcome: GameOutcome
    ): String {
        val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
        val dest = spokenSquare(move.to)

        val core = when {
            move.isCastleKingside -> "Castles kingside"
            move.isCastleQueenside -> "Castles queenside"
            move.promotion != null -> {
                val promoName = pieceSpokenName(move.promotion)
                if (move.isCapture) {
                    "Pawn takes $dest and promotes to $promoName"
                } else {
                    "Pawn promotes to $promoName on $dest"
                }
            }
            move.isEnPassant -> "Pawn takes $dest, en passant"
            move.isCapture -> "${pieceSpokenName(movingPiece)} takes $dest"
            else -> "${pieceSpokenName(movingPiece)} to $dest"
        }

        return when {
            outcome.termination == GameTermination.CHECKMATE -> {
                val winnerName = if (outcome.winner == PieceColor.WHITE) "White" else "Black"
                "$core, checkmate! $winnerName wins."
            }
            outcome.termination == GameTermination.STALEMATE -> "$core, stalemate. Game drawn."
            outcome.isOver && outcome.winner == null -> "$core. Game drawn."
            MoveGenerator.isInCheck(boardAfter) -> "$core, check!"
            else -> core
        }
    }

    private val castleLongRegex = Regex("""\b0-0-0\b|\bO-O-O\b""")
    private val castleShortRegex = Regex("""\b0-0\b|\bO-O\b""")
    private val sanMoveRegex = Regex("""\b([KQRBN])([a-h]?[1-8]?)(x?)([a-h])([1-8])([+#]?)(?=\s|[.,!?;:]|$)""")
    private val pawnCaptureRegex = Regex("""\b([a-h])x([a-h])([1-8])(?:=([QRBN]))?([+#]?)(?=\s|[.,!?;:]|$)""")
    private val pawnPushPromoRegex = Regex("""\b([a-h])([18])=([QRBN])([+#]?)(?=\s|[.,!?;:]|$)""")

    /**
     * Converts coach explanations containing figurines or SAN notation into smooth natural speech.
     */
    fun sanitizeCoachText(text: String): String {
        var clean = text
            .replace("♔", "King ")
            .replace("♕", "Queen ")
            .replace("♖", "Rook ")
            .replace("♗", "Bishop ")
            .replace("♘", "Knight ")
            .replace("♙", "Pawn ")
            .replace("—", ", ")
            .replace("·", ", ")

        clean = castleLongRegex.replace(clean, "castles queenside")
        clean = castleShortRegex.replace(clean, "castles kingside")

        clean = pawnCaptureRegex.replace(clean) { m ->
            val file = m.groupValues[1]
            val toFile = m.groupValues[2]
            val toRank = m.groupValues[3]
            val promo = m.groupValues[4]
            val suffix = suffixSpeech(m.groupValues[5])
            val promoStr = if (promo.isNotEmpty()) " promoting to ${letterToPiece(promo)}" else ""
            "$file takes $toFile $toRank$promoStr$suffix"
        }

        clean = pawnPushPromoRegex.replace(clean) { m ->
            val toFile = m.groupValues[1]
            val toRank = m.groupValues[2]
            val promo = letterToPiece(m.groupValues[3])
            val suffix = suffixSpeech(m.groupValues[4])
            "$toFile $toRank promotes to $promo$suffix"
        }

        clean = sanMoveRegex.replace(clean) { m ->
            val piece = letterToPiece(m.groupValues[1])
            val action = if (m.groupValues[3] == "x") "takes" else "to"
            val toFile = m.groupValues[4]
            val toRank = m.groupValues[5]
            val suffix = suffixSpeech(m.groupValues[6])
            "$piece $action $toFile $toRank$suffix"
        }

        return clean
            .replace("#", " checkmate")
            .replace("+", " check")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun letterToPiece(letter: String): String = when (letter.uppercase()) {
        "K" -> "King"
        "Q" -> "Queen"
        "R" -> "Rook"
        "B" -> "Bishop"
        "N" -> "Knight"
        else -> "Pawn"
    }

    private fun suffixSpeech(symbol: String): String = when (symbol) {
        "#" -> ", checkmate"
        "+" -> ", check"
        else -> ""
    }
}
