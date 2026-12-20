package com.apexchess.app.domain.review

import com.apexchess.app.core.chess.PieceColor

enum class SkillCategory(val title: String, val description: String, val accentHex: Long) {
    CAPTURES("Captures", "Spotted strong tactical captures and free pieces", 0xFF81B64C),
    TACTICS("Tactics", "Found forcing checks, forks, or sharp tactical blows", 0xFF1BADA6),
    OPENING("Opening", "Played principled opening theory and development", 0xFFD5A47D),
    KING_SAFETY("King Safety", "Secured your king via timely castling", 0xFF5C8BB0),
    CHECKMATE("Checkmate", "Delivered a clean, clinical checkmate finish", 0xFFF0A500)
}

data class SkillCategoryCount(
    val category: SkillCategory,
    val count: Int
)

data class PlySkillMilestone(
    val category: SkillCategory,
    val earnedSoFar: Int,
    val totalInCategory: Int
)

data class GameSkillsSummary(
    val totalSkillsEarned: Int,
    val categories: List<SkillCategoryCount>,
    val plySkillTag: Map<Int, PlySkillMilestone> // key = 1-based plyIndex
)

/**
 * Pure-Kotlin post-game skill analyzer powering the "Skills +N ★" summary row
 * and the animated per-move Skill Progress Meter ("Captures  2/5") in Guided Game Review.
 */
object GameSkillsAnalyzer {

    private val strongClasses = setOf(
        MoveClassification.BOOK,
        MoveClassification.BRILLIANT,
        MoveClassification.GREAT,
        MoveClassification.BEST,
        MoveClassification.EXCELLENT
    )

    fun analyze(report: GameReviewReport, focusColor: PieceColor): GameSkillsSummary {
        val rawMatches = mutableListOf<Pair<Int, SkillCategory>>()

        for (ply in report.plies) {
            if (ply.moverColor != focusColor) continue
            if (ply.classification !in strongClasses) continue

            val san = ply.sanMove
            val category = when {
                san.endsWith("#") -> SkillCategory.CHECKMATE
                san.contains('x') -> SkillCategory.CAPTURES
                san.startsWith("O-O") -> SkillCategory.KING_SAFETY
                ply.classification == MoveClassification.BOOK -> SkillCategory.OPENING
                ply.classification == MoveClassification.BRILLIANT ||
                    ply.classification == MoveClassification.GREAT ||
                    san.endsWith("+") -> SkillCategory.TACTICS
                else -> null
            }
            if (category != null) {
                rawMatches.add(ply.plyIndex to category)
            }
        }

        val totalsByCat = rawMatches.groupingBy { it.second }.eachCount()
        val runningByCat = mutableMapOf<SkillCategory, Int>()
        val plyTags = mutableMapOf<Int, PlySkillMilestone>()

        for ((plyIdx, cat) in rawMatches) {
            val nextCount = (runningByCat[cat] ?: 0) + 1
            runningByCat[cat] = nextCount
            plyTags[plyIdx] = PlySkillMilestone(
                category = cat,
                earnedSoFar = nextCount,
                totalInCategory = totalsByCat[cat] ?: nextCount
            )
        }

        val orderedCategories = totalsByCat.entries
            .sortedByDescending { it.value }
            .map { SkillCategoryCount(it.key, it.value) }

        return GameSkillsSummary(
            totalSkillsEarned = rawMatches.size,
            categories = orderedCategories,
            plySkillTag = plyTags
        )
    }
}
