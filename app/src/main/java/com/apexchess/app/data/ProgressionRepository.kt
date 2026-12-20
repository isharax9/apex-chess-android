package com.apexchess.app.data

import com.apexchess.app.data.local.AwardUnlockEntity
import com.apexchess.app.data.local.GameDao
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.LessonProgressEntity
import com.apexchess.app.data.local.ProgressionDao
import com.apexchess.app.data.local.PuzzleProgressEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.progression.RatingCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

class ProgressionRepository(
    private val progressionDao: ProgressionDao,
    private val gameDao: GameDao
) {
    fun observeProfile(): Flow<UserProfileEntity> =
        progressionDao.observeProfile().map { it ?: UserProfileEntity() }

    fun observePuzzleProgress(): Flow<List<PuzzleProgressEntity>> =
        progressionDao.observePuzzleProgress()

    fun observeLessonProgress(): Flow<List<LessonProgressEntity>> =
        progressionDao.observeLessonProgress()

    fun observeAwards(): Flow<List<AwardUnlockEntity>> =
        progressionDao.observeAwards()

    suspend fun getOrCreateProfile(): UserProfileEntity {
        return progressionDao.getProfile() ?: UserProfileEntity().also {
            progressionDao.upsertProfile(it)
        }
    }

    /**
     * Backfills local Rapid / Blitz / Bullet ratings, game counts, streak, and game awards
     * from existing saved Room games when upgrading from v1 or starting with unindexed history.
     */
    suspend fun syncRatingsFromHistoryIfNeeded(games: List<GameEntity>) {
        if (games.isEmpty()) return
        var profile = getOrCreateProfile()
        if (profile.rapidGames > 0 || profile.blitzGames > 0 || profile.bulletGames > 0) return

        val ratedGames = games
            .filter { it.mode == "BOT" || it.mode == "COACH" }
            .sortedBy { it.createdAtEpochMs }
        if (ratedGames.isEmpty()) return

        for (game in ratedGames) {
            val playerIsBlack = game.playerColor == "BLACK"
            val opponentElo = if (playerIsBlack) game.whiteElo else game.blackElo
            val playerWon = (game.result == "1-0" && !playerIsBlack) || (game.result == "0-1" && playerIsBlack)
            val isDraw = game.result == "1/2-1/2"
            if (game.result == "*") continue

            val score = when {
                playerWon -> 1.0
                isDraw -> 0.5
                else -> 0.0
            }
            val category = categoryForTimeControlLabel(game.timeControlLabel)
            profile = when (category) {
                RatingCategory.BULLET -> {
                    val next = ProgressionEngine.calculateNewElo(profile.bulletElo, opponentElo, score, profile.bulletGames)
                    profile.copy(bulletElo = next, bulletGames = profile.bulletGames + 1)
                }
                RatingCategory.BLITZ -> {
                    val next = ProgressionEngine.calculateNewElo(profile.blitzElo, opponentElo, score, profile.blitzGames)
                    profile.copy(blitzElo = next, blitzGames = profile.blitzGames + 1)
                }
                RatingCategory.RAPID, RatingCategory.PUZZLES -> {
                    val next = ProgressionEngine.calculateNewElo(profile.rapidElo, opponentElo, score, profile.rapidGames)
                    profile.copy(rapidElo = next, rapidGames = profile.rapidGames + 1)
                }
            }

            val gameEpochDay = Instant.ofEpochMilli(game.createdAtEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toEpochDay()
            profile = ProgressionEngine.updateDailyStreak(profile, todayEpochDay = gameEpochDay)

            if (playerWon) {
                progressionDao.unlockAward(AwardUnlockEntity("first_victory"))
                if (game.termination == "CHECKMATE") progressionDao.unlockAward(AwardUnlockEntity("checkmate_artist"))
                if (opponentElo >= 1500) progressionDao.unlockAward(AwardUnlockEntity("beat_1500"))
                if (opponentElo >= 2000) progressionDao.unlockAward(AwardUnlockEntity("beat_2000"))
            }
            val acc = if (playerIsBlack) game.blackAccuracy else game.whiteAccuracy
            if (acc != null && acc >= 90.0) {
                progressionDao.unlockAward(AwardUnlockEntity("accuracy_90"))
            }
        }

        if (games.size >= 10) progressionDao.unlockAward(AwardUnlockEntity("games_10"))
        if (games.size >= 25) progressionDao.unlockAward(AwardUnlockEntity("games_25"))
        evaluateStreakAwards(profile)
        progressionDao.upsertProfile(profile)
    }

    companion object {
        fun categoryForTimeControlLabel(label: String): RatingCategory = when {
            label.contains("1 min", ignoreCase = true) || label.contains("2 | 1", ignoreCase = true) -> RatingCategory.BULLET
            label.contains("3 | 2", ignoreCase = true) || label.contains("5 min", ignoreCase = true) -> RatingCategory.BLITZ
            else -> RatingCategory.RAPID
        }
    }

    suspend fun updateDisplayName(newName: String) {
        val clean = newName.trim().ifBlank { "Player" }.take(24)
        val profile = getOrCreateProfile()
        progressionDao.upsertProfile(
            profile.copy(
                displayName = clean,
                avatarInitials = ProgressionEngine.initialsFromName(clean)
            )
        )
    }

    /**
     * Records a completed game against a bot (or OTB), updating local Rapid/Blitz/Bullet Elo,
     * daily streak, and unlocking applicable local Awards.
     * Returns the Elo delta for UI display (0 for OTB).
     */
    suspend fun recordGameCompleted(
        category: RatingCategory?,
        opponentElo: Int?,
        playerWon: Boolean,
        isDraw: Boolean,
        wasCheckmate: Boolean
    ): Int {
        var profile = ProgressionEngine.updateDailyStreak(getOrCreateProfile())
        var eloDelta = 0

        if (category != null && opponentElo != null) {
            val score = when {
                playerWon -> 1.0
                isDraw -> 0.5
                else -> 0.0
            }
            profile = when (category) {
                RatingCategory.BULLET -> {
                    val next = ProgressionEngine.calculateNewElo(profile.bulletElo, opponentElo, score, profile.bulletGames)
                    eloDelta = next - profile.bulletElo
                    profile.copy(bulletElo = next, bulletGames = profile.bulletGames + 1)
                }
                RatingCategory.BLITZ -> {
                    val next = ProgressionEngine.calculateNewElo(profile.blitzElo, opponentElo, score, profile.blitzGames)
                    eloDelta = next - profile.blitzElo
                    profile.copy(blitzElo = next, blitzGames = profile.blitzGames + 1)
                }
                RatingCategory.RAPID -> {
                    val next = ProgressionEngine.calculateNewElo(profile.rapidElo, opponentElo, score, profile.rapidGames)
                    eloDelta = next - profile.rapidElo
                    profile.copy(rapidElo = next, rapidGames = profile.rapidGames + 1)
                }
                RatingCategory.PUZZLES -> profile
            }
        }

        progressionDao.upsertProfile(profile)

        // Evaluate game-based Awards
        val totalGames = gameDao.countGames()
        if (playerWon) {
            progressionDao.unlockAward(AwardUnlockEntity("first_victory"))
            if (wasCheckmate) progressionDao.unlockAward(AwardUnlockEntity("checkmate_artist"))
            if (opponentElo != null && opponentElo >= 1500) {
                progressionDao.unlockAward(AwardUnlockEntity("beat_1500"))
            }
            if (opponentElo != null && opponentElo >= 2000) {
                progressionDao.unlockAward(AwardUnlockEntity("beat_2000"))
            }
        }
        if (totalGames >= 10) progressionDao.unlockAward(AwardUnlockEntity("games_10"))
        if (totalGames >= 25) progressionDao.unlockAward(AwardUnlockEntity("games_25"))
        evaluateStreakAwards(profile)

        return eloDelta
    }

    suspend fun recordReviewAccuracy(playerAccuracy: Double) {
        if (playerAccuracy >= 90.0) {
            progressionDao.unlockAward(AwardUnlockEntity("accuracy_90"))
        }
    }

    /**
     * Records a puzzle attempt/solve, updating Puzzle Elo, daily streak, and puzzle Awards.
     * Returns the Puzzle Elo delta.
     */
    suspend fun recordPuzzleResult(
        puzzleId: String,
        puzzleRating: Int,
        solvedCleanly: Boolean,
        isDailyPuzzle: Boolean = false
    ): Int {
        val existing = progressionDao.getPuzzleProgress(puzzleId)
        val alreadySolved = existing?.solved == true

        progressionDao.upsertPuzzleProgress(
            PuzzleProgressEntity(
                puzzleId = puzzleId,
                solved = alreadySolved || solvedCleanly,
                attempts = (existing?.attempts ?: 0) + 1,
                solvedAtEpochMs = if (solvedCleanly) System.currentTimeMillis() else (existing?.solvedAtEpochMs ?: 0L)
            )
        )

        var profile = ProgressionEngine.updateDailyStreak(getOrCreateProfile())
        val solvedTotal = progressionDao.countSolvedPuzzles()

        // Adjust Puzzle Elo only on first attempt or unsolved puzzles so replaying doesn't farm Elo
        var eloDelta = 0
        if (!alreadySolved) {
            val score = if (solvedCleanly) 1.0 else 0.0
            val nextElo = ProgressionEngine.calculateNewElo(
                currentElo = profile.puzzleElo,
                opponentElo = puzzleRating,
                score = score,
                gamesPlayedInCategory = solvedTotal
            )
            eloDelta = nextElo - profile.puzzleElo
            profile = profile.copy(puzzleElo = nextElo, puzzlesSolvedCount = solvedTotal)
        } else {
            profile = profile.copy(puzzlesSolvedCount = solvedTotal)
        }

        progressionDao.upsertProfile(profile)

        if (solvedCleanly) {
            progressionDao.unlockAward(AwardUnlockEntity("first_puzzle"))
            if (isDailyPuzzle) progressionDao.unlockAward(AwardUnlockEntity("daily_solver"))
            if (solvedTotal >= 10) progressionDao.unlockAward(AwardUnlockEntity("puzzles_10"))
            if (solvedTotal >= 50) progressionDao.unlockAward(AwardUnlockEntity("puzzles_50"))
        }
        evaluateStreakAwards(profile)

        return eloDelta
    }

    suspend fun recordLessonCompleted(lessonId: String, totalSteps: Int, totalCatalogLessons: Int) {
        progressionDao.upsertLessonProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                completed = true,
                completedSteps = totalSteps,
                totalSteps = totalSteps,
                completedAtEpochMs = System.currentTimeMillis()
            )
        )
        var profile = ProgressionEngine.updateDailyStreak(getOrCreateProfile())
        val completedCount = progressionDao.countCompletedLessons()
        profile = profile.copy(lessonsCompletedCount = completedCount)
        progressionDao.upsertProfile(profile)

        progressionDao.unlockAward(AwardUnlockEntity("first_lesson"))
        if (completedCount >= totalCatalogLessons) {
            progressionDao.unlockAward(AwardUnlockEntity("all_lessons"))
        }
        evaluateStreakAwards(profile)
    }

    private suspend fun evaluateStreakAwards(profile: UserProfileEntity) {
        if (profile.currentStreakDays >= 3) progressionDao.unlockAward(AwardUnlockEntity("streak_3"))
        if (profile.currentStreakDays >= 7) progressionDao.unlockAward(AwardUnlockEntity("streak_7"))
    }
}
