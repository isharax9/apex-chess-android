package com.apexchess.app.domain.progression

import com.apexchess.app.data.local.UserProfileEntity
import java.time.LocalDate
import kotlin.math.pow
import kotlin.math.roundToInt

enum class RatingCategory(val label: String) {
    BULLET("Bullet"),
    BLITZ("Blitz"),
    RAPID("Rapid"),
    PUZZLES("Puzzles")
}

data class PuzzleRankTier(
    val name: String,
    val division: Int, // 4 (entry) down to 1 (top of tier)
    val minElo: Int,
    val maxElo: Int,
    val accentHex: Long
) {
    val label: String get() = if (division > 0) "$name $division" else name

    fun progressFraction(currentElo: Int): Float {
        if (maxElo <= minElo) return 1f
        return ((currentElo - minElo).toFloat() / (maxElo - minElo)).coerceIn(0f, 1f)
    }
}

data class AwardDefinition(
    val id: String,
    val title: String,
    val description: String,
    val badgeGlyph: String,
    val accentHex: Long
)

object AwardCatalog {
    val allAwards: List<AwardDefinition> = listOf(
        AwardDefinition("first_victory", "First Victory", "Win your first chess match", "♔", 0xFF81B64C),
        AwardDefinition("checkmate_artist", "Checkmate Artist", "Win a match by checkmate", "#", 0xFFCA3431),
        AwardDefinition("games_10", "Club Regular", "Complete 10 games", "10", 0xFF5C8BB0),
        AwardDefinition("games_25", "Dedicated Player", "Complete 25 games", "25", 0xFF60A5FA),
        AwardDefinition("first_puzzle", "First Tactic", "Solve your first tactical puzzle", "★", 0xFFF0A500),
        AwardDefinition("puzzles_10", "Tactician", "Solve 10 tactical puzzles", "10★", 0xFFF59E0B),
        AwardDefinition("puzzles_50", "Puzzle Master", "Solve 50 tactical puzzles", "50★", 0xFF1BADA6),
        AwardDefinition("daily_solver", "Daily Habit", "Solve the Daily Puzzle", "☀", 0xFFEAB308),
        AwardDefinition("streak_3", "3-Day Flame", "Reach a 3-day activity streak", "3d", 0xFFF97316),
        AwardDefinition("streak_7", "7-Day Warrior", "Reach a 7-day activity streak", "7d", 0xFFEF4444),
        AwardDefinition("first_lesson", "Eager Student", "Complete your first guided lesson", "📘", 0xFF38BDF8),
        AwardDefinition("all_lessons", "Apex Graduate", "Complete all 12 guided lessons", "🎓", 0xFFA855F7),
        AwardDefinition("accuracy_90", "Precision 90+", "Finish a reviewed game with 90%+ accuracy", "90%", 0xFF1BADA6),
        AwardDefinition("beat_1500", "Club Slayer", "Defeat a 1500+ Elo Stockfish bot", "15+", 0xFFD97706),
        AwardDefinition("beat_2000", "Master Challenger", "Defeat a 2000+ Elo Stockfish bot", "20+", 0xFFC026D3)
    )
}

/**
 * Pure-Kotlin local Elo calculator, Puzzle rank tier resolver, Daily Streak tracker,
 * and Award evaluator — 100% deterministic & unit-testable.
 */
object ProgressionEngine {

    /**
     * Standard Elo rating update: R' = R + K * (score - expected).
     * score = 1.0 (win), 0.5 (draw), 0.0 (loss).
     */
    fun calculateNewElo(
        currentElo: Int,
        opponentElo: Int,
        score: Double,
        gamesPlayedInCategory: Int
    ): Int {
        val k = if (gamesPlayedInCategory < 20) 32.0 else 24.0
        val expected = 1.0 / (1.0 + 10.0.pow((opponentElo - currentElo) / 400.0))
        val delta = (k * (score - expected)).roundToInt()
        return (currentElo + delta).coerceIn(100, 3400)
    }

    /**
     * Updates daily streak given [todayEpochDay].
     * - Same day as last activity -> keeps current streak (at least 1).
     * - Next consecutive day -> increments current streak.
     * - Gap > 1 day or first activity -> sets streak to 1.
     */
    fun updateDailyStreak(
        profile: UserProfileEntity,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): UserProfileEntity {
        val newStreak = when {
            profile.lastActivityEpochDay == todayEpochDay -> profile.currentStreakDays.coerceAtLeast(1)
            profile.lastActivityEpochDay == todayEpochDay - 1L -> profile.currentStreakDays + 1
            else -> 1
        }
        return profile.copy(
            currentStreakDays = newStreak,
            longestStreakDays = maxOf(profile.longestStreakDays, newStreak),
            lastActivityEpochDay = todayEpochDay
        )
    }

    /**
     * Maps Puzzle Elo into 6 visual rank bands (Wood 4 -> Master).
     */
    fun puzzleRankFor(elo: Int): PuzzleRankTier = when {
        elo < 650 -> {
            val div = when {
                elo < 460 -> 4
                elo < 525 -> 3
                elo < 590 -> 2
                else -> 1
            }
            PuzzleRankTier("Wood", div, 100, 650, 0xFFA88865)
        }
        elo < 950 -> {
            val div = when {
                elo < 725 -> 4
                elo < 800 -> 3
                elo < 875 -> 2
                else -> 1
            }
            PuzzleRankTier("Stone", div, 650, 950, 0xFF94A3B8)
        }
        elo < 1250 -> {
            val div = when {
                elo < 1025 -> 4
                elo < 1100 -> 3
                elo < 1175 -> 2
                else -> 1
            }
            PuzzleRankTier("Bronze", div, 950, 1250, 0xFFCD7F32)
        }
        elo < 1550 -> {
            val div = when {
                elo < 1325 -> 4
                elo < 1400 -> 3
                elo < 1475 -> 2
                else -> 1
            }
            PuzzleRankTier("Silver", div, 1250, 1550, 0xFFCBD5E1)
        }
        elo < 1900 -> {
            val div = when {
                elo < 1640 -> 4
                elo < 1725 -> 3
                elo < 1810 -> 2
                else -> 1
            }
            PuzzleRankTier("Gold", div, 1550, 1900, 0xFFF0A500)
        }
        else -> PuzzleRankTier("Master", 0, 1900, 2600, 0xFF1BADA6)
    }

    fun initialsFromName(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "ME"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
}
