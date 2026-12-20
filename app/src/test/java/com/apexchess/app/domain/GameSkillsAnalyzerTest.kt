package com.apexchess.app.domain

import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.domain.review.GameReviewReport
import com.apexchess.app.domain.review.GameSkillsAnalyzer
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.PlyReview
import com.apexchess.app.domain.review.SkillCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSkillsAnalyzerTest {

    private fun ply(
        idx: Int,
        mover: PieceColor,
        san: String,
        classification: MoveClassification
    ): PlyReview = PlyReview(
        plyIndex = idx,
        moverColor = mover,
        uciMove = "e2e4",
        sanMove = san,
        fenBefore = BoardState.START_FEN,
        fenAfter = BoardState.START_FEN,
        scoreAfterForWhite = EngineScore(false, 100),
        wdlAfterForWhite = WdlScore(600, 300, 100),
        whiteEpAfter = 0.75,
        epLoss = 0.0,
        classification = classification,
        bestMoveUci = "e2e4",
        bestMoveSan = san,
        refutationPvUci = emptyList(),
        coachHeadline = "$san is ${classification.label}",
        coachExplanation = "Strong move."
    )

    @Test
    fun detectsCapturesOpeningCastlingAndCheckmateSkillsWithProgressiveCounts() {
        val plies = listOf(
            ply(1, PieceColor.WHITE, "e4", MoveClassification.BOOK),
            ply(2, PieceColor.BLACK, "e5", MoveClassification.BOOK),
            ply(3, PieceColor.WHITE, "exd5", MoveClassification.BEST),
            ply(4, PieceColor.BLACK, "Qh4", MoveClassification.BLUNDER),
            ply(5, PieceColor.WHITE, "Nxh4", MoveClassification.GREAT),
            ply(6, PieceColor.BLACK, "Nf6", MoveClassification.GOOD),
            ply(7, PieceColor.WHITE, "O-O", MoveClassification.EXCELLENT),
            ply(8, PieceColor.BLACK, "d6", MoveClassification.MISTAKE),
            ply(9, PieceColor.WHITE, "Qg7#", MoveClassification.BEST)
        )
        val report = GameReviewReport(
            startFen = BoardState.START_FEN,
            plies = plies,
            whiteAccuracy = 96.5,
            blackAccuracy = 64.0,
            whiteEstimatedElo = 1800,
            blackEstimatedElo = 850,
            whiteCounts = mapOf(MoveClassification.BEST to 2, MoveClassification.BOOK to 1, MoveClassification.GREAT to 1, MoveClassification.EXCELLENT to 1),
            blackCounts = mapOf(MoveClassification.BOOK to 1, MoveClassification.BLUNDER to 1, MoveClassification.GOOD to 1, MoveClassification.MISTAKE to 1),
            openingEco = "C20",
            openingName = "King's Pawn Game"
        )

        val summary = GameSkillsAnalyzer.analyze(report, PieceColor.WHITE)

        // White earned: 1 Opening (ply 1), 2 Captures (ply 3 & ply 5), 1 King Safety (ply 7), 1 Checkmate (ply 9) = 5 skills!
        assertEquals(5, summary.totalSkillsEarned)
        assertEquals(SkillCategory.OPENING, summary.plySkillTag[1]?.category)
        assertEquals(SkillCategory.CAPTURES, summary.plySkillTag[3]?.category)
        assertEquals(1, summary.plySkillTag[3]?.earnedSoFar)
        assertEquals(2, summary.plySkillTag[3]?.totalInCategory)
        assertEquals(SkillCategory.CAPTURES, summary.plySkillTag[5]?.category)
        assertEquals(2, summary.plySkillTag[5]?.earnedSoFar)
        assertEquals(SkillCategory.KING_SAFETY, summary.plySkillTag[7]?.category)
        assertEquals(SkillCategory.CHECKMATE, summary.plySkillTag[9]?.category)
        assertTrue(summary.categories.any { it.category == SkillCategory.CAPTURES && it.count == 2 })
    }
}
