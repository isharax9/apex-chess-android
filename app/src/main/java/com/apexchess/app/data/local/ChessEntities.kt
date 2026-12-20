package com.apexchess.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val whiteName: String,
    val blackName: String,
    val whiteElo: Int,
    val blackElo: Int,
    val mode: String, // BOT, COACH, OTB, IMPORTED
    val playerColor: String, // WHITE, BLACK, BOTH
    val botId: String? = null,
    val result: String, // 1-0, 0-1, 1/2-1/2, *
    val termination: String,
    val ecoCode: String? = null,
    val openingName: String? = null,
    val startFen: String,
    val uciMovesJoined: String, // space-separated UCI moves
    val pgn: String,
    val timeControlLabel: String,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val isReviewed: Boolean = false,
    val whiteAccuracy: Double? = null,
    val blackAccuracy: Double? = null,
    val whiteEstimatedElo: Int? = null,
    val blackEstimatedElo: Int? = null
)

@Entity(
    tableName = "ply_analyses",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("gameId")]
)
data class PlyAnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: Long,
    val plyIndex: Int,
    val moverColor: String,
    val uciMove: String,
    val sanMove: String,
    val fenBefore: String,
    val fenAfter: String,
    val isMate: Boolean,
    val scoreWhiteValue: Int,
    val wdlWhiteWin: Int,
    val wdlWhiteDraw: Int,
    val wdlWhiteLoss: Int,
    val whiteEpAfter: Double,
    val epLoss: Double,
    val classification: String,
    val bestMoveUci: String?,
    val bestMoveSan: String?,
    val refutationPvJoined: String,
    val coachHeadline: String,
    val coachExplanation: String
)

@Entity(tableName = "bot_progress")
data class BotProgressEntity(
    @PrimaryKey val botId: String,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val bestCrownTier: Int = 0 // 0 = none, 1 = won with coach/hints, 2 = clean win, 3 = clean win no eval bar
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Player",
    val avatarInitials: String = "ME",
    val joinedEpochMs: Long = System.currentTimeMillis(),
    val rapidElo: Int = 800,
    val blitzElo: Int = 800,
    val bulletElo: Int = 800,
    val puzzleElo: Int = 400,
    val rapidGames: Int = 0,
    val blitzGames: Int = 0,
    val bulletGames: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val lastActivityEpochDay: Long = 0L,
    val puzzlesSolvedCount: Int = 0,
    val lessonsCompletedCount: Int = 0
)

@Entity(tableName = "puzzle_progress")
data class PuzzleProgressEntity(
    @PrimaryKey val puzzleId: String,
    val solved: Boolean = false,
    val attempts: Int = 0,
    val solvedAtEpochMs: Long = 0L
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean = false,
    val completedSteps: Int = 0,
    val totalSteps: Int = 0,
    val completedAtEpochMs: Long = 0L
)

@Entity(tableName = "award_unlocks")
data class AwardUnlockEntity(
    @PrimaryKey val awardId: String,
    val unlockedAtEpochMs: Long = System.currentTimeMillis()
)
