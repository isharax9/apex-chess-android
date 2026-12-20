package com.apexchess.app.core.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies exact FIDE legal move generation against well-known Perft reference counts
 * (matching Stockfish's built-in perft).
 */
class PerftTest {

    @Test
    fun perft_initialPosition_depths1To4() {
        val start = BoardState.initial()
        assertEquals(20L, MoveGenerator.perft(start, 1))
        assertEquals(400L, MoveGenerator.perft(start, 2))
        assertEquals(8902L, MoveGenerator.perft(start, 3))
        assertEquals(197281L, MoveGenerator.perft(start, 4))
    }

    @Test
    fun perft_kiwipete_castlingEnPassantPins() {
        val state = FenCodec.parse("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")
        assertEquals(48L, MoveGenerator.perft(state, 1))
        assertEquals(2039L, MoveGenerator.perft(state, 2))
        assertEquals(97862L, MoveGenerator.perft(state, 3))
    }

    @Test
    fun perft_enPassantHorizontalPinPosition3() {
        val state = FenCodec.parse("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")
        assertEquals(14L, MoveGenerator.perft(state, 1))
        assertEquals(191L, MoveGenerator.perft(state, 2))
        assertEquals(2812L, MoveGenerator.perft(state, 3))
        assertEquals(43238L, MoveGenerator.perft(state, 4))
    }

    @Test
    fun perft_promotionsAndChecksPosition5() {
        val state = FenCodec.parse("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8")
        assertEquals(44L, MoveGenerator.perft(state, 1))
        assertEquals(1486L, MoveGenerator.perft(state, 2))
        assertEquals(62379L, MoveGenerator.perft(state, 3))
    }

    @Test
    fun gameOutcome_detectsCheckmateStalemateAndInsufficientMaterial() {
        // Fool's mate
        var s = BoardState.initial()
        for (uci in listOf("f2f3", "e7e5", "g2g4", "d8h4")) {
            val m = MoveGenerator.findMoveByUci(s, uci)!!
            s = MoveGenerator.applyMove(s, m)
        }
        val mate = MoveGenerator.evaluateOutcome(s)
        assertEquals(GameTermination.CHECKMATE, mate.termination)
        assertEquals(PieceColor.BLACK, mate.winner)

        // Stalemate
        val staleState = FenCodec.parse("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        val stale = MoveGenerator.evaluateOutcome(staleState)
        assertEquals(GameTermination.STALEMATE, stale.termination)
        assertEquals(null, stale.winner)

        // Insufficient material (K+B vs K+B same color)
        val insuff = FenCodec.parse("8/8/3k4/2b5/8/4B3/3K4/8 w - - 0 1")
        assertTrue(MoveGenerator.isInsufficientMaterial(insuff.squares))

        // Sufficient material (K+R vs K)
        val suff = FenCodec.parse("8/8/3k4/8/8/4R3/3K4/8 w - - 0 1")
        assertFalse(MoveGenerator.isInsufficientMaterial(suff.squares))
    }

    @Test
    fun staticExchangeEval_identifiesWinningAndSacrificialCaptures() {
        // White knight on f3 takes undefended black pawn on e5 -> +1
        val freePawn = FenCodec.parse("rnbqkbnr/pppp1ppp/8/4p3/8/5N2/PPPPPPPP/RNBQKB1R w KQkq - 0 1")
        val nxe5 = MoveGenerator.findMoveByUci(freePawn, "f3e5")!!
        assertEquals(1, MoveGenerator.staticExchangeEval(freePawn, nxe5))

        // White queen takes pawn defended by black pawn -> +1 - 9 = -8 (sacrifice/blunder)
        val badQueen = FenCodec.parse("rnbqkbnr/ppp2ppp/3p4/4p3/4Q3/8/PPPPPPPP/RNB1KBNR w KQkq - 0 1")
        val qxe5 = MoveGenerator.findMoveByUci(badQueen, "e4e5")!!
        assertEquals(-8, MoveGenerator.staticExchangeEval(badQueen, qxe5))
    }
}
