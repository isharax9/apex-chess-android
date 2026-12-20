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
