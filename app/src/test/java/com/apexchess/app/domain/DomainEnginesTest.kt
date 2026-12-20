package com.apexchess.app.domain

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.engine.EngineLine
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.bots.BotMoveSelector
import com.apexchess.app.domain.coach.TacticalDetector
import com.apexchess.app.domain.coach.TacticalMotif
import com.apexchess.app.domain.review.AccuracyCalculator
import com.apexchess.app.domain.review.ClassificationInput
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.MoveClassifier
import com.apexchess.app.domain.review.WinProbability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DomainEnginesTest {

    @Test
    fun winProbability_usesWdlWhenPresentAndLogisticFallback() {
        val equalWdl = WdlScore(200, 600, 200)
        assertEquals(0.5, WinProbability.expectedPointsForMover(EngineScore.EQUAL, equalWdl), 1e-6)

        val winningWdl = WdlScore(850, 120, 30)
        assertEquals(0.91, WinProbability.expectedPointsForMover(EngineScore(false, 250), winningWdl), 1e-6)

        assertEquals(1.0, WinProbability.expectedPointsForMover(EngineScore(true, 3), null), 1e-6)
        assertEquals(0.0, WinProbability.expectedPointsForMover(EngineScore(true, -2), null), 1e-6)
        assertTrue(WinProbability.expectedPointsFromCentipawns(300) > 0.7)
    }

    @Test
    fun moveClassifier_detectsGreatBlunderMissAndBrilliant() {
        val start = BoardState.initial()
        val e4 = MoveGenerator.findMoveByUci(start, "e2e4")!!

        // Great only-move (second best drops by 0.25)
        val great = MoveClassifier.classify(
            ClassificationInput(
                boardBefore = start,
                playedMove = e4,
                bestMoveUci = "e2e4",
                scoreBefore = EngineScore(false, 180),
                scoreAfterForMover = EngineScore(false, 180),
                epBefore = 0.72,
                epAfter = 0.72,
                epSecondBest = 0.45
            )
        )
        assertEquals(MoveClassification.GREAT, great)

        // Blunder: drops EP by 0.35
        val blunder = MoveClassifier.classify(
            ClassificationInput(
                boardBefore = start,
                playedMove = e4,
                bestMoveUci = "d2d4",
                scoreBefore = EngineScore(false, 80),
                scoreAfterForMover = EngineScore(false, -250),
                epBefore = 0.60,
                epAfter = 0.25
            )
        )
        assertEquals(MoveClassification.BLUNDER, blunder)

        // Miss: opponent just blundered (0.20 loss) and player failed to capitalize
        val miss = MoveClassifier.classify(
            ClassificationInput(
                boardBefore = start,
                playedMove = e4,
                bestMoveUci = "d2d4",
                scoreBefore = EngineScore(false, 350),
                scoreAfterForMover = EngineScore(false, 40),
                epBefore = 0.85,
                epAfter = 0.55,
                previousOpponentEpLoss = 0.22
            )
        )
        assertEquals(MoveClassification.MISS, miss)

        // Brilliant sacrifice: White Queen takes defended pawn on e5 (SEE = -8) while engine confirms it's best!
        val sacPos = FenCodec.parse("rnbqkbnr/ppp2ppp/3p4/4p3/4Q3/8/PPPPPPPP/RNB1KBNR w KQkq - 0 1")
        val qxe5 = MoveGenerator.findMoveByUci(sacPos, "e4e5")!!
        val brilliant = MoveClassifier.classify(
            ClassificationInput(
                boardBefore = sacPos,
                playedMove = qxe5,
                bestMoveUci = "e4e5",
                scoreBefore = EngineScore(false, 150),
                scoreAfterForMover = EngineScore(false, 155),
                epBefore = 0.68,
                epAfter = 0.69
            )
        )
        assertEquals(MoveClassification.BRILLIANT, brilliant)
    }

    @Test
    fun accuracyCalculator_isMonotonicAndStable() {
        val perfect = AccuracyCalculator.moveAccuracy(0.0)
        val tinySlip = AccuracyCalculator.moveAccuracy(0.03)
        val blunder = AccuracyCalculator.moveAccuracy(0.30)

        assertEquals(100.0, perfect, 1e-4)
        assertTrue(tinySlip in 80.0..95.0)
        assertTrue(blunder < 35.0)

        val gameAcc = AccuracyCalculator.gameAccuracy(
            moveEpLosses = listOf(0.0, 0.01, 0.02, 0.0, 0.01),
            epValuesBefore = listOf(0.50, 0.52, 0.55, 0.54, 0.60)
        )
        assertTrue("Expected high accuracy, got $gameAcc", gameAcc > 92.0)
    }

    @Test
    fun tacticalDetector_detectsRoyalForkAndPin() {
        // White knight jumps to c7 forking Black king on e8 and rook on a8
        val forkBoard = FenCodec.parse("r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1")
        val nc7 = MoveGenerator.findMoveByUci(forkBoard, "b5c7")!!
        val forkMotifs = TacticalDetector.analyzeMove(forkBoard, nc7)
        assertTrue(forkMotifs.any { it.motif == TacticalMotif.FORK })

        // White bishop moves to b5 pinning Black knight on c6 against Black king on e8
        val pinBoard = FenCodec.parse("4k3/8/2n5/8/8/8/8/4KB2 w - - 0 1")
        val bb5 = MoveGenerator.findMoveByUci(pinBoard, "f1b5")!!
        val pinMotifs = TacticalDetector.analyzeMove(pinBoard, bb5)
        assertTrue(pinMotifs.any { it.motif == TacticalMotif.PIN })
    }

    @Test
    fun botMoveSelector_lowEloProducesVarietyWhileHighEloPrefersTopMove() {
        val board = BoardState.initial()
        val e4 = MoveGenerator.findMoveByUci(board, "e2e4")!!
        val d4 = MoveGenerator.findMoveByUci(board, "d2d4")!!
        val a3 = MoveGenerator.findMoveByUci(board, "a2a3")!!
        val h4 = MoveGenerator.findMoveByUci(board, "h2h4")!!

        val candidates = listOf(
            e4 to EngineLine(4, 4, 1, EngineScore(false, 40), null, 100, 1000, 10, listOf("e2e4")),
            d4 to EngineLine(4, 4, 2, EngineScore(false, 35), null, 100, 1000, 10, listOf("d2d4")),
            a3 to EngineLine(4, 4, 3, EngineScore(false, -40), null, 100, 1000, 10, listOf("a2a3")),
            h4 to EngineLine(4, 4, 4, EngineScore(false, -140), null, 100, 1000, 10, listOf("h2h4"))
        )

        val noviceBot = BotCatalog.findById("bot_pip") // 250 Elo
        val casualBot = BotCatalog.findById("bot_diego") // 1280 Elo
        val selector = BotMoveSelector(Random(42))

        val novicePicks = List(100) { selector.sampleFromCandidates(noviceBot, board, candidates) }
        val casualPicks = List(100) { selector.sampleFromCandidates(casualBot, board, candidates) }

        val noviceSuboptimal = novicePicks.count { it == a3 || it == h4 }
        val casualTop = casualPicks.count { it == e4 || it == d4 }

        assertTrue("Novice should pick suboptimal moves often, got $noviceSuboptimal", noviceSuboptimal >= 15)
        assertTrue("Casual 1280 should favor top moves, got $casualTop", casualTop >= 80)
    }

    @Test
    fun coachEngine_detectsOpponentThreatsAndGeneratesReplyComment() {
        val coach = com.apexchess.app.domain.coach.CoachEngine(com.apexchess.app.core.chess.OpeningBook(emptyList()))
        // Black bishop on f5 attacks undefended White knight on c2
        val board = FenCodec.parse("4k3/8/8/5b2/8/8/2N5/4K3 w - - 0 1")
        val threats = coach.detectOpponentThreats(board, com.apexchess.app.core.chess.PieceColor.WHITE)
        assertTrue("Expected red threat arrow from f5 to c2", threats.any {
            it.from == com.apexchess.app.core.chess.Squares.fromAlgebraic("f5") &&
                it.to == com.apexchess.app.core.chess.Squares.fromAlgebraic("c2")
        })

        // Castling commentary
        val castleBoard = FenCodec.parse("r3k2r/8/8/8/8/8/8/4K3 b kq - 0 1")
        val castleMove = MoveGenerator.findMoveByUci(castleBoard, "e8g8")!!
        val afterCastle = MoveGenerator.applyMove(castleBoard, castleMove)
        val comment = coach.generateCoachReplyComment(castleBoard, castleMove, afterCastle)
        assertTrue(comment.contains("safe", ignoreCase = true))
    }
}
