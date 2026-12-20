package com.apexchess.app.core.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FenPgnSanTest {

    @Test
    fun fenRoundTrip_preservesAllFields() {
        val fens = listOf(
            BoardState.START_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2",
            "8/8/8/4k3/4P3/8/4K3/8 b - e3 0 42"
        )
        for (fen in fens) {
            val parsed = FenCodec.parse(fen)
            assertEquals(fen, parsed.toFen())
        }
    }

    @Test
    fun pgnParseAndExport_operaGameRoundTrip() {
        val operaGame = """
            [Event "Paris Opera"]
            [White "Paul Morphy"]
            [Black "Duke Karl / Count Isouard"]
            [Result "1-0"]

            1. e4 e5 2. Nf3 d6 3. d4 Bg4 {Pinning the knight} 4. dxe5 Bxf3 5. Qxf3 dxe5
            6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7
            12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0
        """.trimIndent()

        val parsed = PgnCodec.parse(operaGame)
        assertEquals("Paul Morphy", parsed.headers["White"])
        assertEquals("1-0", parsed.result)
        assertEquals(33, parsed.moves.size)
        assertEquals("Rd8#", parsed.sanMoves.last())

        // Verify checkmate at end of game
        var state = FenCodec.parse(parsed.startFen)
        for (m in parsed.moves) state = MoveGenerator.applyMove(state, m)
        val outcome = MoveGenerator.evaluateOutcome(state)
        assertEquals(GameTermination.CHECKMATE, outcome.termination)
        assertEquals(PieceColor.WHITE, outcome.winner)

        // Export and re-parse
        val exported = PgnCodec.export(
            moves = parsed.moves,
            whiteName = "Paul Morphy",
            blackName = "Allies",
            result = "1-0"
        )
        val reparsed = PgnCodec.parse(exported)
        assertEquals(parsed.sanMoves, reparsed.sanMoves)
    }

    @Test
    fun openingBook_identifiesRuyLopezAndSicilianNajdorf() {
        val lines = sequenceOf(
            "eco\tname\tuci",
            "C60\tRuy Lopez\te2e4 e7e5 g1f3 b8c6 f1b5",
            "B90\tSicilian Defense: Najdorf Variation\te2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6"
        )
        val book = OpeningBook.fromTsvLines(lines)

        val ruy = book.identifyOpening(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6"))
        assertNotNull(ruy)
        assertEquals("C60", ruy!!.eco)
        assertEquals("Ruy Lopez", ruy.name)

        assertTrue(book.isInBook(listOf("e2e4", "c7c5", "g1f3")))
        assertEquals(listOf("e7e5", "c7c5").sorted(), book.bookContinuations(listOf("e2e4")).sorted())
    }
}
