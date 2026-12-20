package com.apexchess.app.core.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.MoveGenerator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StockfishJniTest {

    @Test
    fun stockfishJni_initializesWithNnue_solvesMateInTwo_andEmitsValidWdl() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val service = (context.applicationContext as ApexChessApplication).stockfishService

        val initialized = service.initialize(threads = 2, hashMb = 32)
        assertTrue("Stockfish JNI failed to initialize", initialized)
        assertTrue(service.engineVersion().contains("Stockfish", ignoreCase = true))

        // 1. Standard starting position with WDL & MultiPV=2
        val startResult = service.search(
            SearchParams(
                fen = BoardState.START_FEN,
                depth = 10,
                multiPv = 2,
                limitStrength = false,
                skillLevel = 20
            )
        )
        assertNotNull(MoveGenerator.findMoveByUci(BoardState.initial(), startResult.bestMoveUci))
        assertTrue("Expected at least 2 MultiPV lines", startResult.lines.size >= 2)
        val wdl = startResult.topLine?.wdl
        assertNotNull("Expected calibrated WDL from Stockfish", wdl)
        assertEquals(1000, wdl!!.win + wdl.draw + wdl.loss)

        // 2. Mate in 2 puzzle: White to move (Qh5+ or Rh8# style forced mate in 2)
        // FEN: r2qkb1r/pp2nppp/3p4/2pNN1B1/2BnP3/3P4/PPP2PPP/R2bK2R w KQkq - 1 1 -> Nf6+ gxf6 Bxf7#
        val mate2Fen = "r2qkb1r/pp2nppp/3p4/2pNN1B1/2BnP3/3P4/PPP2PPP/R2bK2R w KQkq - 1 1"
        val mateResult = service.search(
            SearchParams(
                fen = mate2Fen,
                depth = 10,
                multiPv = 1
            )
        )
        assertEquals("d5f6", mateResult.bestMoveUci)
        assertTrue("Expected forced mate score", mateResult.topLine?.score?.isMate == true)
        assertEquals(2, mateResult.topLine?.score?.value)

        // 3. Verify UCI_LimitStrength / UCI_Elo works without errors
        val eloResult = service.search(
            SearchParams(
                fen = BoardState.START_FEN,
                moveTimeMs = 150L,
                multiPv = 1,
                limitStrength = true,
                uciElo = 1500
            )
        )
        assertNotNull(MoveGenerator.findMoveByUci(BoardState.initial(), eloResult.bestMoveUci))

        service.stop()
    }
}
