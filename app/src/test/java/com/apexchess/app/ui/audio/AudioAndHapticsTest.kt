package com.apexchess.app.ui.audio

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.GameOutcome
import com.apexchess.app.core.chess.GameTermination
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioAndHapticsTest {

    @Test
    fun everyChessPieceHasUniquePickupAndMoveHapticSignatures() {
        val pickupIds = PieceType.entries.map { PieceHapticCatalog.pickupSignature(it).id }.toSet()
        val moveIds = PieceType.entries.map { PieceHapticCatalog.moveSignature(it).id }.toSet()

        assertEquals(PieceType.entries.size, pickupIds.size)
        assertEquals(PieceType.entries.size, moveIds.size)

        // Verify Knight has distinctive 3-beat L-gallop and King has deepest thud
        val knightMove = PieceHapticCatalog.moveSignature(PieceType.KNIGHT)
        assertEquals(3, knightMove.primitives.size)
        val kingMove = PieceHapticCatalog.moveSignature(PieceType.KING)
        assertEquals(HapticPrimitiveKind.THUD, kingMove.primitives.first().primitive)
        assertTrue(kingMove.primitives.first().scale >= 0.90f)
    }

    @Test
    fun allHapticSignaturesRespectFlagshipLraBufferLimits() {
        val allSigs = buildList {
            PieceType.entries.forEach { pt ->
                add(PieceHapticCatalog.pickupSignature(pt))
                add(PieceHapticCatalog.moveSignature(pt, distanceSquares = 1))
                add(PieceHapticCatalog.moveSignature(pt, distanceSquares = 5))
                add(PieceHapticCatalog.captureSignature(pt, PieceType.QUEEN))
            }
            add(PieceHapticCatalog.moveSignature(PieceType.PAWN, distanceSquares = 2, isDoublePawnPush = true))
            add(PieceHapticCatalog.captureSignature(PieceType.PAWN, PieceType.PAWN, isEnPassant = true))
            add(PieceHapticCatalog.castleSignature(isQueenside = false))
            add(PieceHapticCatalog.castleSignature(isQueenside = true))
            add(PieceHapticCatalog.promotionSignature())
            add(PieceHapticCatalog.checkSignature())
            add(PieceHapticCatalog.checkmateVictorySignature())
            add(PieceHapticCatalog.defeatSignature())
            add(PieceHapticCatalog.drawSignature())
            add(PieceHapticCatalog.illegalMoveSignature())
            add(PieceHapticCatalog.dragHoverSignature(isCaptureTarget = true, isLegalTarget = true))
            add(PieceHapticCatalog.dragHoverSignature(isCaptureTarget = false, isLegalTarget = true))
        }

        for (sig in allSigs) {
            assertTrue("${sig.id} primitives non-empty", sig.primitives.isNotEmpty())
            assertTrue("${sig.id} fits 10-step LRA composition buffer", sig.primitives.size <= 10)
            assertTrue("${sig.id} has waveform fallback", sig.waveformFallback.isNotEmpty())
            for (step in sig.primitives) {
                assertTrue("${sig.id} scale in (0..1]", step.scale in 0.05f..1.0f)
                assertTrue("${sig.id} delay in [0..900]", step.delayMs in 0..900)
            }
        }
    }

    @Test
    fun captureAndCastleSignaturesAdaptToPieceWeightAndSide() {
        val pawnTakesPawn = PieceHapticCatalog.captureSignature(PieceType.PAWN, PieceType.PAWN)
        val queenTakesRook = PieceHapticCatalog.captureSignature(PieceType.QUEEN, PieceType.ROOK)
        assertTrue(queenTakesRook.primitives.last().scale > pawnTakesPawn.primitives.last().scale)

        val shortCastle = PieceHapticCatalog.castleSignature(isQueenside = false)
        val longCastle = PieceHapticCatalog.castleSignature(isQueenside = true)
        assertNotEquals(shortCastle.id, longCastle.id)
        assertTrue(longCastle.primitives[1].delayMs > shortCastle.primitives[1].delayMs)
    }

    @Test
    fun speechFormatterAnnouncesMovesChecksCastlesAndCheckmateNaturally() {
        val start = BoardState.initial()
        val nf3 = MoveGenerator.findMoveByUci(start, "g1f3")!!
        val afterNf3 = MoveGenerator.applyMove(start, nf3)
        assertEquals(
            "Knight to f 3",
            ChessSpeechFormatter.formatMoveAnnouncement(start, nf3, afterNf3, GameOutcome(GameTermination.IN_PROGRESS))
        )

        // Kingside castle
        val castlePos = FenCodec.parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val oo = MoveGenerator.findMoveByUci(castlePos, "e1g1")!!
        val afterOo = MoveGenerator.applyMove(castlePos, oo)
        assertEquals(
            "Castles kingside",
            ChessSpeechFormatter.formatMoveAnnouncement(castlePos, oo, afterOo, GameOutcome(GameTermination.IN_PROGRESS))
        )

        // Fool's mate checkmate announcement
        val preMate = FenCodec.parse("rnbqkbnr/pppp1ppp/8/4p3/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq - 0 2")
        val qh4 = MoveGenerator.findMoveByUci(preMate, "d8h4")!!
        val afterMate = MoveGenerator.applyMove(preMate, qh4)
        val mateOutcome = MoveGenerator.evaluateOutcome(afterMate)
        assertEquals(GameTermination.CHECKMATE, mateOutcome.termination)
        assertEquals(PieceColor.BLACK, mateOutcome.winner)
        assertEquals(
            "Queen to h 4, checkmate! Black wins.",
            ChessSpeechFormatter.formatMoveAnnouncement(preMate, qh4, afterMate, mateOutcome)
        )
    }

    @Test
    fun speechFormatterSanitizesCoachNotationSmoothly() {
        val raw = "Play ♘f3 or O-O instead of Bxc6+ to avoid losing tempo!"
        val clean = ChessSpeechFormatter.sanitizeCoachText(raw)
        assertTrue("Contains Knight: $clean", clean.contains("Knight"))
        assertTrue("Expands castle: $clean", clean.contains("castles kingside"))
        assertTrue("Expands capture + check: $clean", clean.contains("Bishop takes c 6, check"))
    }

    @Test
    fun resolveMoveSignatureSelectsCheckmateAndCheckPriority() {
        val move = ChessMove(from = Squares.fromAlgebraic("e2"), to = Squares.fromAlgebraic("e4"))
        val mateSig = PieceHapticCatalog.resolveMoveSignature(
            pieceType = PieceType.QUEEN,
            move = move,
            isCheck = true,
            isGameOver = true,
            isVictory = true
        )
        assertEquals("checkmate_victory", mateSig.id)

        val checkSig = PieceHapticCatalog.resolveMoveSignature(
            pieceType = PieceType.BISHOP,
            move = move,
            isCheck = true,
            isGameOver = false
        )
        assertEquals("check", checkSig.id)
    }
}
