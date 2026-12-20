package com.apexchess.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY createdAtEpochMs DESC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games ORDER BY createdAtEpochMs ASC")
    suspend fun getAllGamesOnce(): List<GameEntity>

    @Query("SELECT * FROM ply_analyses ORDER BY gameId ASC, plyIndex ASC")
    suspend fun getAllPlyAnalysesOnce(): List<PlyAnalysisEntity>

    @Query("DELETE FROM games")
    suspend fun deleteAllGames()

    @Query("SELECT * FROM games ORDER BY createdAtEpochMs DESC LIMIT :limit")
    fun observeRecentGames(limit: Int = 5): Flow<List<GameEntity>>

    @Query("SELECT COUNT(*) FROM games")
    suspend fun countGames(): Int

    @Query("SELECT * FROM games WHERE id = :gameId")
    suspend fun getGameById(gameId: Long): GameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntity): Long

    @Query("DELETE FROM games WHERE id = :gameId")
    suspend fun deleteGame(gameId: Long)

    @Query(
        """
        UPDATE games SET
            isReviewed = 1,
            ecoCode = COALESCE(:ecoCode, ecoCode),
            openingName = COALESCE(:openingName, openingName),
            whiteAccuracy = :whiteAccuracy,
            blackAccuracy = :blackAccuracy,
            whiteEstimatedElo = :whiteEstimatedElo,
            blackEstimatedElo = :blackEstimatedElo
        WHERE id = :gameId
        """
    )
    suspend fun updateReviewSummary(
        gameId: Long,
        ecoCode: String?,
        openingName: String?,
        whiteAccuracy: Double,
        blackAccuracy: Double,
        whiteEstimatedElo: Int,
        blackEstimatedElo: Int
    )

    @Query("SELECT * FROM ply_analyses WHERE gameId = :gameId ORDER BY plyIndex ASC")
    suspend fun getPlyAnalyses(gameId: Long): List<PlyAnalysisEntity>

    @Query(
        """
        SELECT p.* FROM ply_analyses p
        INNER JOIN games g ON p.gameId = g.id
        WHERE p.classification IN ('MISTAKE', 'MISS', 'BLUNDER')
          AND p.bestMoveUci IS NOT NULL
          AND (g.playerColor = 'BOTH' OR g.playerColor = p.moverColor)
        ORDER BY p.id DESC
        LIMIT :limit
        """
    )
    suspend fun getPersonalMistakePlies(limit: Int = 40): List<PlyAnalysisEntity>

    @Query("DELETE FROM ply_analyses WHERE gameId = :gameId")
    suspend fun deletePlyAnalyses(gameId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlyAnalyses(plies: List<PlyAnalysisEntity>)

    @Transaction
    suspend fun saveFullReview(
        gameId: Long,
        ecoCode: String?,
        openingName: String?,
        whiteAccuracy: Double,
        blackAccuracy: Double,
        whiteEstimatedElo: Int,
        blackEstimatedElo: Int,
        plies: List<PlyAnalysisEntity>
    ) {
        deletePlyAnalyses(gameId)
        insertPlyAnalyses(plies)
        updateReviewSummary(
            gameId = gameId,
            ecoCode = ecoCode,
            openingName = openingName,
            whiteAccuracy = whiteAccuracy,
            blackAccuracy = blackAccuracy,
            whiteEstimatedElo = whiteEstimatedElo,
            blackEstimatedElo = blackEstimatedElo
        )
    }
}

@Dao
interface BotProgressDao {
    @Query("SELECT * FROM bot_progress")
    fun observeAllProgress(): Flow<List<BotProgressEntity>>

    @Query("SELECT * FROM bot_progress")
    suspend fun getAllProgressOnce(): List<BotProgressEntity>

    @Query("DELETE FROM bot_progress")
    suspend fun deleteAll()

    @Query("SELECT * FROM bot_progress WHERE botId = :botId")
    suspend fun getProgress(botId: String): BotProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: BotProgressEntity)
}

@Dao
interface ProgressionDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM puzzle_progress")
    fun observePuzzleProgress(): Flow<List<PuzzleProgressEntity>>

    @Query("SELECT * FROM puzzle_progress")
    suspend fun getAllPuzzleProgressOnce(): List<PuzzleProgressEntity>

    @Query("DELETE FROM puzzle_progress")
    suspend fun deleteAllPuzzles()

    @Query("SELECT * FROM puzzle_progress WHERE puzzleId = :puzzleId")
    suspend fun getPuzzleProgress(puzzleId: String): PuzzleProgressEntity?

    @Query("SELECT COUNT(*) FROM puzzle_progress WHERE solved = 1")
    suspend fun countSolvedPuzzles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPuzzleProgress(progress: PuzzleProgressEntity)

    @Query("SELECT * FROM lesson_progress")
    fun observeLessonProgress(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress")
    suspend fun getAllLessonProgressOnce(): List<LessonProgressEntity>

    @Query("DELETE FROM lesson_progress")
    suspend fun deleteAllLessons()

    @Query("SELECT COUNT(*) FROM lesson_progress WHERE completed = 1")
    suspend fun countCompletedLessons(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LessonProgressEntity)

    @Query("SELECT * FROM award_unlocks ORDER BY unlockedAtEpochMs DESC")
    fun observeAwards(): Flow<List<AwardUnlockEntity>>

    @Query("SELECT * FROM award_unlocks")
    suspend fun getAllAwardsOnce(): List<AwardUnlockEntity>

    @Query("DELETE FROM award_unlocks")
    suspend fun deleteAllAwards()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockAward(award: AwardUnlockEntity)
}

@Database(
    entities = [
        GameEntity::class,
        PlyAnalysisEntity::class,
        BotProgressEntity::class,
        UserProfileEntity::class,
        PuzzleProgressEntity::class,
        LessonProgressEntity::class,
        AwardUnlockEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ChessDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun botProgressDao(): BotProgressDao
    abstract fun progressionDao(): ProgressionDao

    companion object {
        @Volatile
        private var INSTANCE: ChessDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_profile` (
                        `id` INTEGER NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `avatarInitials` TEXT NOT NULL,
                        `joinedEpochMs` INTEGER NOT NULL,
                        `rapidElo` INTEGER NOT NULL,
                        `blitzElo` INTEGER NOT NULL,
                        `bulletElo` INTEGER NOT NULL,
                        `puzzleElo` INTEGER NOT NULL,
                        `rapidGames` INTEGER NOT NULL,
                        `blitzGames` INTEGER NOT NULL,
                        `bulletGames` INTEGER NOT NULL,
                        `currentStreakDays` INTEGER NOT NULL,
                        `longestStreakDays` INTEGER NOT NULL,
                        `lastActivityEpochDay` INTEGER NOT NULL,
                        `puzzlesSolvedCount` INTEGER NOT NULL,
                        `lessonsCompletedCount` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `puzzle_progress` (
                        `puzzleId` TEXT NOT NULL,
                        `solved` INTEGER NOT NULL,
                        `attempts` INTEGER NOT NULL,
                        `solvedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`puzzleId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lesson_progress` (
                        `lessonId` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `completedSteps` INTEGER NOT NULL,
                        `totalSteps` INTEGER NOT NULL,
                        `completedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`lessonId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `award_unlocks` (
                        `awardId` TEXT NOT NULL,
                        `unlockedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`awardId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ChessDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChessDatabase::class.java,
                    "apex_chess.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
