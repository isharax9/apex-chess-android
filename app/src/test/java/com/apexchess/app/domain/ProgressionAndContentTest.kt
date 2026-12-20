package com.apexchess.app.domain

import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.GameTermination
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.lessons.LessonCatalog
import com.apexchess.app.domain.progression.AwardCatalog
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.puzzles.PuzzleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProgressionAndContentTest {

    @Test
    fun progressionEngine_eloStreakAndRanksWorkCorrectly() {
        // Beating equal opponent raises Elo by K/2 = 16 (first 20 games -> K=32)
        val afterWin = ProgressionEngine.calculateNewElo(800, 800, 1.0, gamesPlayedInCategory = 0)
        assertEquals(816, afterWin)

        val afterLoss = ProgressionEngine.calculateNewElo(800, 800, 0.0, gamesPlayedInCategory = 0)
        assertEquals(784, afterLoss)

        // Streak progression
        val day1 = ProgressionEngine.updateDailyStreak(UserProfileEntity(), todayEpochDay = 100L)
        assertEquals(1, day1.currentStreakDays)
        val sameDay = ProgressionEngine.updateDailyStreak(day1, todayEpochDay = 100L)
        assertEquals(1, sameDay.currentStreakDays)
        val day2 = ProgressionEngine.updateDailyStreak(sameDay, todayEpochDay = 101L)
        assertEquals(2, day2.currentStreakDays)
        val skipped = ProgressionEngine.updateDailyStreak(day2, todayEpochDay = 105L)
        assertEquals(1, skipped.currentStreakDays)
        assertEquals(2, skipped.longestStreakDays)

        // Puzzle rank tiers
        assertEquals("Wood 4", ProgressionEngine.puzzleRankFor(400).label)
        assertEquals("Stone 4", ProgressionEngine.puzzleRankFor(700).label)
        assertEquals("Gold 4", ProgressionEngine.puzzleRankFor(1600).label)
        assertEquals("Master", ProgressionEngine.puzzleRankFor(2050).label)

        assertEquals(15, AwardCatalog.allAwards.size)
    }

    @Test
    fun puzzleBank_all120PlusPuzzlesAreStrictlyLegalAndCheckmatesVerify() {
        val tsvFile = File("src/main/assets/puzzles/puzzles.tsv")
        assertTrue("Expected puzzles.tsv at ${tsvFile.absolutePath}", tsvFile.exists())

        val engine = tsvFile.bufferedReader().useLines { PuzzleEngine.fromTsvLines(it) }
        assertTrue("Expected >= 120 puzzles, got ${engine.curatedPuzzles.size}", engine.curatedPuzzles.size >= 120)

        val errors = mutableListOf<String>()
        for (puzzle in engine.curatedPuzzles) {
            var board = FenCodec.parse(puzzle.fen)
            if (MoveGenerator.isInCheck(board, board.sideToMove.opposite)) {
                errors.add("${puzzle.id} (${puzzle.title}): opponent already in check")
                continue
            }
            var failed = false
            for ((idx, uci) in puzzle.solutionUci.withIndex()) {
                val move = MoveGenerator.findMoveByUci(board, uci)
                if (move == null) {
                    errors.add("${puzzle.id} (${puzzle.title}): illegal move '$uci' at step $idx FEN=${board.toFen()}")
                    failed = true
                    break
                }
                board = MoveGenerator.applyMove(board, move)
            }
            if (!failed && puzzle.theme.startsWith("Mate in")) {
                val outcome = MoveGenerator.evaluateOutcome(board)
                if (outcome.termination != GameTermination.CHECKMATE) {
                    errors.add("${puzzle.id} (${puzzle.title}): expected CHECKMATE, got ${outcome.termination} FEN=${board.toFen()}")
                }
            }
        }
        assertTrue("Puzzle validation errors (${errors.size}):\n${errors.joinToString("\n")}", errors.isEmpty())

        // Daily puzzle deterministic lookup
        val dailyA = engine.dailyPuzzle(epochDay = 20000L)
        val dailyB = engine.dailyPuzzle(epochDay = 20000L)
        assertNotNull(dailyA)
        assertEquals(dailyA!!.id, dailyB!!.id)
    }

    @Test
    fun lessonCatalog_all13LessonsAndAcceptedMovesAreStrictlyLegal() {
        assertEquals(13, LessonCatalog.allLessons.size)
        assertTrue(LessonCatalog.allLessons.any { it.id == LessonCatalog.EVAL_BAR_LESSON_ID })
        for (lesson in LessonCatalog.allLessons) {
            assertTrue("Lesson ${lesson.id} must have >= 1 step", lesson.steps.isNotEmpty())
            for ((idx, step) in lesson.steps.withIndex()) {
                val board = FenCodec.parse(step.fen)
                assertTrue("Lesson ${lesson.id} step $idx has no accepted moves", step.acceptedMovesUci.isNotEmpty())
                for (uci in step.acceptedMovesUci) {
                    val move = MoveGenerator.findMoveByUci(board, uci)
                    assertNotNull("Illegal lesson move '$uci' in ${lesson.id} step $idx", move)
                }
            }
        }
    }

    @Test
    fun figurineSan_formatsPiecesAndPromotionsCleanly() {
        assertEquals("♘f3+", SanFormatter.toFigurineSan("Nf3+", isWhiteMove = true))
        assertEquals("♛d8#", SanFormatter.toFigurineSan("Qd8#", isWhiteMove = false))
        assertEquals("e8=♕+", SanFormatter.toFigurineSan("e8=Q+", isWhiteMove = true))
        assertEquals("O-O", SanFormatter.toFigurineSan("O-O", isWhiteMove = true))
        assertEquals("exd5", SanFormatter.toFigurineSan("exd5", isWhiteMove = true))
    }
}
