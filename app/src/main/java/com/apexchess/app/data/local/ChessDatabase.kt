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
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY createdAtEpochMs DESC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games ORDER BY createdAtEpochMs DESC LIMIT :limit")
    fun observeRecentGames(limit: Int = 5): Flow<List<GameEntity>>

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

    @Query("SELECT * FROM bot_progress WHERE botId = :botId")
    suspend fun getProgress(botId: String): BotProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: BotProgressEntity)
}

@Database(
    entities = [GameEntity::class, PlyAnalysisEntity::class, BotProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ChessDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun botProgressDao(): BotProgressDao

    companion object {
        @Volatile
        private var INSTANCE: ChessDatabase? = null

        fun getInstance(context: Context): ChessDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChessDatabase::class.java,
                    "apex_chess.db"
                ).build().also { INSTANCE = it }
            }
    }
}
