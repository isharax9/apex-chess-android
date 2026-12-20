package com.apexchess.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.apexchess.app.BuildConfig
import com.apexchess.app.data.local.AwardUnlockEntity
import com.apexchess.app.data.local.BotProgressEntity
import com.apexchess.app.data.local.ChessDatabase
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.LessonProgressEntity
import com.apexchess.app.data.local.PlyAnalysisEntity
import com.apexchess.app.data.local.PuzzleProgressEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.data.preferences.ApexAiProfile
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.data.preferences.CoachVoicePreset
import com.apexchess.app.data.preferences.SettingsRepository
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.ui.audio.HapticIntensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupProfileDto(
    val displayName: String = "Player",
    val avatarInitials: String = "ME",
    val joinedEpochMs: Long = 0L,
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

@Serializable
data class BackupSettingsDto(
    val boardPalette: String = BoardPalette.EMERALD.name,
    val showCoordinates: Boolean = true,
    val showLegalMoves: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: String = HapticIntensity.PRO_CRISP.name,
    val autoQueen: Boolean = false,
    val showEvalBarInBotGames: Boolean = false,
    val useFigurineNotation: Boolean = true,
    val showMoveTrails: Boolean = true,
    val coachVoiceEnabled: Boolean = true,
    val announceMovesEnabled: Boolean = true,
    val coachVoiceEngine: String = "",
    val coachVoicePreset: String = CoachVoicePreset.NATURAL_PHONE.name,
    val coachVoiceName: String = "",
    val coachVoiceRate: Float = 1.0f,
    val coachVoicePitch: Float = 1.0f,
    val coachTeachLegalMoves: Boolean = true,
    val coachSuggestionArrows: Boolean = false,
    val coachThreatArrows: Boolean = true,
    val coachEvalBar: Boolean = true,
    val coachMoveFeedback: Boolean = true,
    val aiProfile: String = ApexAiProfile.BALANCED.name,
    val engineThreads: Int = ApexAiProfile.BALANCED.threads,
    val engineHashMb: Int = ApexAiProfile.BALANCED.hashMb,
    val reviewSpeed: String = ApexAiProfile.BALANCED.reviewSpeed.name
)

@Serializable
data class BackupBotProgressDto(
    val botId: String,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val bestCrownTier: Int = 0
)

@Serializable
data class BackupPuzzleProgressDto(
    val puzzleId: String,
    val solved: Boolean = false,
    val attempts: Int = 0,
    val solvedAtEpochMs: Long = 0L
)

@Serializable
data class BackupLessonProgressDto(
    val lessonId: String,
    val completed: Boolean = false,
    val completedSteps: Int = 0,
    val totalSteps: Int = 0,
    val completedAtEpochMs: Long = 0L
)

@Serializable
data class BackupAwardDto(
    val awardId: String,
    val unlockedAtEpochMs: Long = 0L
)

@Serializable
data class BackupPlyAnalysisDto(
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
    val bestMoveUci: String? = null,
    val bestMoveSan: String? = null,
    val refutationPvJoined: String = "",
    val coachHeadline: String = "",
    val coachExplanation: String = ""
)

@Serializable
data class BackupGameDto(
    val whiteName: String,
    val blackName: String,
    val whiteElo: Int,
    val blackElo: Int,
    val mode: String,
    val playerColor: String,
    val botId: String? = null,
    val result: String,
    val termination: String,
    val ecoCode: String? = null,
    val openingName: String? = null,
    val startFen: String,
    val uciMovesJoined: String,
    val pgn: String,
    val timeControlLabel: String,
    val createdAtEpochMs: Long,
    val isReviewed: Boolean = false,
    val whiteAccuracy: Double? = null,
    val blackAccuracy: Double? = null,
    val whiteEstimatedElo: Int? = null,
    val blackEstimatedElo: Int? = null,
    val plies: List<BackupPlyAnalysisDto> = emptyList()
)

@Serializable
data class ApexBackupSnapshot(
    val formatTag: String = "",
    val schemaVersion: Int = 0,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val profile: BackupProfileDto? = null,
    val settings: BackupSettingsDto? = null,
    val botProgress: List<BackupBotProgressDto> = emptyList(),
    val puzzleProgress: List<BackupPuzzleProgressDto> = emptyList(),
    val lessonProgress: List<BackupLessonProgressDto> = emptyList(),
    val awards: List<BackupAwardDto> = emptyList(),
    val games: List<BackupGameDto> = emptyList()
) {
    companion object {
        const val FORMAT_TAG = "APEX_CHESS_BACKUP"
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class RestoreSummary(
    val displayName: String,
    val gamesRestored: Int,
    val botRecordsRestored: Int,
    val awardsRestored: Int,
    val puzzlesRestored: Int,
    val lessonsRestored: Int
)

/**
 * Pure-Kotlin codec for JSON full backups and multi-game PGN archives.
 */
object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeSnapshot(snapshot: ApexBackupSnapshot): String = json.encodeToString(snapshot)

    fun decodeSnapshot(rawJson: String): Result<ApexBackupSnapshot> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.startsWith("{")) { "Selected file is not a valid Apex Chess JSON backup." }
        val parsed = json.decodeFromString<ApexBackupSnapshot>(trimmed)
        require(parsed.formatTag == ApexBackupSnapshot.FORMAT_TAG) {
            "Unrecognized backup format. Please choose a file exported from Apex Chess."
        }
        require(parsed.schemaVersion in 1..ApexBackupSnapshot.CURRENT_SCHEMA_VERSION) {
            "Backup version v${parsed.schemaVersion} is newer than this app version."
        }
        parsed
    }

    fun buildMultiGamePgn(games: List<GameEntity>): String {
        return games
            .map { it.pgn.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
    }
}

/**
 * One-tap offline Backup & Restore controller for Room SQLite + DataStore Preferences.
 */
class BackupManager(
    private val database: ChessDatabase,
    private val settingsRepository: SettingsRepository
) {

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val gameDao = database.gameDao()
        val botDao = database.botProgressDao()
        val progDao = database.progressionDao()

        val profile = progDao.getProfile()
        val settings = settingsRepository.settings.first()
        val bots = botDao.getAllProgressOnce()
        val puzzles = progDao.getAllPuzzleProgressOnce()
        val lessons = progDao.getAllLessonProgressOnce()
        val awards = progDao.getAllAwardsOnce()
        val games = gameDao.getAllGamesOnce()
        val allPliesByGame = gameDao.getAllPlyAnalysesOnce().groupBy { it.gameId }

        val snapshot = ApexBackupSnapshot(
            formatTag = ApexBackupSnapshot.FORMAT_TAG,
            schemaVersion = ApexBackupSnapshot.CURRENT_SCHEMA_VERSION,
            profile = profile?.toDto(),
            settings = settings.toDto(),
            botProgress = bots.map {
                BackupBotProgressDto(it.botId, it.wins, it.draws, it.losses, it.bestCrownTier)
            },
            puzzleProgress = puzzles.map {
                BackupPuzzleProgressDto(it.puzzleId, it.solved, it.attempts, it.solvedAtEpochMs)
            },
            lessonProgress = lessons.map {
                BackupLessonProgressDto(it.lessonId, it.completed, it.completedSteps, it.totalSteps, it.completedAtEpochMs)
            },
            awards = awards.map { BackupAwardDto(it.awardId, it.unlockedAtEpochMs) },
            games = games.map { g ->
                val plies = allPliesByGame[g.id].orEmpty().map { p ->
                    BackupPlyAnalysisDto(
                        plyIndex = p.plyIndex,
                        moverColor = p.moverColor,
                        uciMove = p.uciMove,
                        sanMove = p.sanMove,
                        fenBefore = p.fenBefore,
                        fenAfter = p.fenAfter,
                        isMate = p.isMate,
                        scoreWhiteValue = p.scoreWhiteValue,
                        wdlWhiteWin = p.wdlWhiteWin,
                        wdlWhiteDraw = p.wdlWhiteDraw,
                        wdlWhiteLoss = p.wdlWhiteLoss,
                        whiteEpAfter = p.whiteEpAfter,
                        epLoss = p.epLoss,
                        classification = p.classification,
                        bestMoveUci = p.bestMoveUci,
                        bestMoveSan = p.bestMoveSan,
                        refutationPvJoined = p.refutationPvJoined,
                        coachHeadline = p.coachHeadline,
                        coachExplanation = p.coachExplanation
                    )
                }
                BackupGameDto(
                    whiteName = g.whiteName,
                    blackName = g.blackName,
                    whiteElo = g.whiteElo,
                    blackElo = g.blackElo,
                    mode = g.mode,
                    playerColor = g.playerColor,
                    botId = g.botId,
                    result = g.result,
                    termination = g.termination,
                    ecoCode = g.ecoCode,
                    openingName = g.openingName,
                    startFen = g.startFen,
                    uciMovesJoined = g.uciMovesJoined,
                    pgn = g.pgn,
                    timeControlLabel = g.timeControlLabel,
                    createdAtEpochMs = g.createdAtEpochMs,
                    isReviewed = g.isReviewed,
                    whiteAccuracy = g.whiteAccuracy,
                    blackAccuracy = g.blackAccuracy,
                    whiteEstimatedElo = g.whiteEstimatedElo,
                    blackEstimatedElo = g.blackEstimatedElo,
                    plies = plies
                )
            }
        )
        BackupCodec.encodeSnapshot(snapshot)
    }

    suspend fun exportAllGamesPgn(): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        val games = database.gameDao().getAllGamesOnce()
        val pgn = BackupCodec.buildMultiGamePgn(games)
        if (pgn.isBlank()) {
            Result.failure(IllegalStateException("No saved games to export yet."))
        } else {
            Result.success(pgn to games.size)
        }
    }

    suspend fun restoreFullBackupJson(rawJson: String): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        val parsed = BackupCodec.decodeSnapshot(rawJson).getOrElse { return@withContext Result.failure(it) }

        runCatching {
            database.withTransaction {
                val gameDao = database.gameDao()
                val botDao = database.botProgressDao()
                val progDao = database.progressionDao()

                parsed.profile?.let { dto ->
                    progDao.upsertProfile(dto.toEntity())
                }

                botDao.deleteAll()
                for (b in parsed.botProgress) {
                    botDao.upsert(BotProgressEntity(b.botId, b.wins, b.draws, b.losses, b.bestCrownTier))
                }

                progDao.deleteAllPuzzles()
                for (p in parsed.puzzleProgress) {
                    progDao.upsertPuzzleProgress(PuzzleProgressEntity(p.puzzleId, p.solved, p.attempts, p.solvedAtEpochMs))
                }

                progDao.deleteAllLessons()
                for (l in parsed.lessonProgress) {
                    progDao.upsertLessonProgress(LessonProgressEntity(l.lessonId, l.completed, l.completedSteps, l.totalSteps, l.completedAtEpochMs))
                }

                progDao.deleteAllAwards()
                for (a in parsed.awards) {
                    progDao.unlockAward(AwardUnlockEntity(a.awardId, a.unlockedAtEpochMs))
                }

                gameDao.deleteAllGames()
                for (g in parsed.games) {
                    val newGameId = gameDao.insertGame(
                        GameEntity(
                            whiteName = g.whiteName,
                            blackName = g.blackName,
                            whiteElo = g.whiteElo,
                            blackElo = g.blackElo,
                            mode = g.mode,
                            playerColor = g.playerColor,
                            botId = g.botId,
                            result = g.result,
                            termination = g.termination,
                            ecoCode = g.ecoCode,
                            openingName = g.openingName,
                            startFen = g.startFen,
                            uciMovesJoined = g.uciMovesJoined,
                            pgn = g.pgn,
                            timeControlLabel = g.timeControlLabel,
                            createdAtEpochMs = g.createdAtEpochMs,
                            isReviewed = g.isReviewed,
                            whiteAccuracy = g.whiteAccuracy,
                            blackAccuracy = g.blackAccuracy,
                            whiteEstimatedElo = g.whiteEstimatedElo,
                            blackEstimatedElo = g.blackEstimatedElo
                        )
                    )
                    if (g.plies.isNotEmpty()) {
                        gameDao.insertPlyAnalyses(
                            g.plies.map { p ->
                                PlyAnalysisEntity(
                                    gameId = newGameId,
                                    plyIndex = p.plyIndex,
                                    moverColor = p.moverColor,
                                    uciMove = p.uciMove,
                                    sanMove = p.sanMove,
                                    fenBefore = p.fenBefore,
                                    fenAfter = p.fenAfter,
                                    isMate = p.isMate,
                                    scoreWhiteValue = p.scoreWhiteValue,
                                    wdlWhiteWin = p.wdlWhiteWin,
                                    wdlWhiteDraw = p.wdlWhiteDraw,
                                    wdlWhiteLoss = p.wdlWhiteLoss,
                                    whiteEpAfter = p.whiteEpAfter,
                                    epLoss = p.epLoss,
                                    classification = p.classification,
                                    bestMoveUci = p.bestMoveUci,
                                    bestMoveSan = p.bestMoveSan,
                                    refutationPvJoined = p.refutationPvJoined,
                                    coachHeadline = p.coachHeadline,
                                    coachExplanation = p.coachExplanation
                                )
                            }
                        )
                    }
                }
            }

            parsed.settings?.let { sDto ->
                settingsRepository.update { cur -> sDto.applyTo(cur) }
            }

            RestoreSummary(
                displayName = parsed.profile?.displayName ?: "Player",
                gamesRestored = parsed.games.size,
                botRecordsRestored = parsed.botProgress.size,
                awardsRestored = parsed.awards.size,
                puzzlesRestored = parsed.puzzleProgress.count { it.solved },
                lessonsRestored = parsed.lessonProgress.count { it.completed }
            )
        }
    }

    companion object {
        suspend fun writeTextToUri(context: Context, uri: Uri, text: String): Result<Unit> =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(text.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Could not open destination file for writing.")
                }
            }

        suspend fun readTextFromUri(context: Context, uri: Uri): Result<String> =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Could not open selected file.")
                }
            }
    }
}

private fun UserProfileEntity.toDto() = BackupProfileDto(
    displayName = displayName,
    avatarInitials = avatarInitials,
    joinedEpochMs = joinedEpochMs,
    rapidElo = rapidElo,
    blitzElo = blitzElo,
    bulletElo = bulletElo,
    puzzleElo = puzzleElo,
    rapidGames = rapidGames,
    blitzGames = blitzGames,
    bulletGames = bulletGames,
    currentStreakDays = currentStreakDays,
    longestStreakDays = longestStreakDays,
    lastActivityEpochDay = lastActivityEpochDay,
    puzzlesSolvedCount = puzzlesSolvedCount,
    lessonsCompletedCount = lessonsCompletedCount
)

private fun BackupProfileDto.toEntity() = UserProfileEntity(
    id = 1,
    displayName = displayName,
    avatarInitials = avatarInitials,
    joinedEpochMs = if (joinedEpochMs > 0L) joinedEpochMs else System.currentTimeMillis(),
    rapidElo = rapidElo,
    blitzElo = blitzElo,
    bulletElo = bulletElo,
    puzzleElo = puzzleElo,
    rapidGames = rapidGames,
    blitzGames = blitzGames,
    bulletGames = bulletGames,
    currentStreakDays = currentStreakDays,
    longestStreakDays = longestStreakDays,
    lastActivityEpochDay = lastActivityEpochDay,
    puzzlesSolvedCount = puzzlesSolvedCount,
    lessonsCompletedCount = lessonsCompletedCount
)

private fun AppSettings.toDto() = BackupSettingsDto(
    boardPalette = boardPalette.name,
    showCoordinates = showCoordinates,
    showLegalMoves = showLegalMoves,
    soundEnabled = soundEnabled,
    hapticsEnabled = hapticsEnabled,
    hapticIntensity = hapticIntensity.name,
    autoQueen = autoQueen,
    showEvalBarInBotGames = showEvalBarInBotGames,
    useFigurineNotation = useFigurineNotation,
    showMoveTrails = showMoveTrails,
    coachVoiceEnabled = coachVoiceEnabled,
    announceMovesEnabled = announceMovesEnabled,
    coachVoiceEngine = coachVoiceEngine,
    coachVoicePreset = coachVoicePreset.name,
    coachVoiceName = coachVoiceName,
    coachVoiceRate = coachVoiceRate,
    coachVoicePitch = coachVoicePitch,
    coachTeachLegalMoves = coachTeachLegalMoves,
    coachSuggestionArrows = coachSuggestionArrows,
    coachThreatArrows = coachThreatArrows,
    coachEvalBar = coachEvalBar,
    coachMoveFeedback = coachMoveFeedback,
    aiProfile = aiProfile.name,
    engineThreads = engineThreads,
    engineHashMb = engineHashMb,
    reviewSpeed = reviewSpeed.name
)

private fun BackupSettingsDto.applyTo(current: AppSettings): AppSettings = current.copy(
    boardPalette = BoardPalette.entries.firstOrNull { it.name == boardPalette } ?: current.boardPalette,
    showCoordinates = showCoordinates,
    showLegalMoves = showLegalMoves,
    soundEnabled = soundEnabled,
    hapticsEnabled = hapticsEnabled,
    hapticIntensity = HapticIntensity.fromNameOrDefault(hapticIntensity),
    autoQueen = autoQueen,
    showEvalBarInBotGames = showEvalBarInBotGames,
    useFigurineNotation = useFigurineNotation,
    showMoveTrails = showMoveTrails,
    coachVoiceEnabled = coachVoiceEnabled,
    announceMovesEnabled = announceMovesEnabled,
    coachVoiceEngine = coachVoiceEngine,
    coachVoicePreset = CoachVoicePreset.fromNameOrDefault(coachVoicePreset),
    coachVoiceName = coachVoiceName,
    coachVoiceRate = coachVoiceRate.coerceIn(0.70f, 1.40f),
    coachVoicePitch = coachVoicePitch.coerceIn(0.70f, 1.35f),
    coachTeachLegalMoves = coachTeachLegalMoves,
    coachSuggestionArrows = coachSuggestionArrows,
    coachThreatArrows = coachThreatArrows,
    coachEvalBar = coachEvalBar,
    coachMoveFeedback = coachMoveFeedback,
    aiProfile = ApexAiProfile.fromNameOrDefault(aiProfile),
    engineThreads = engineThreads.coerceIn(1, 8),
    engineHashMb = engineHashMb.coerceIn(16, 256),
    reviewSpeed = ReviewSpeed.entries.firstOrNull { it.name == reviewSpeed } ?: current.reviewSpeed
)
