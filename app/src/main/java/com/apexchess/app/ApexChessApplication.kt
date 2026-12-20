package com.apexchess.app

import android.app.Application
import com.apexchess.app.core.chess.OpeningBook
import com.apexchess.app.core.engine.StockfishService
import com.apexchess.app.data.BackupManager
import com.apexchess.app.data.GameRepository
import com.apexchess.app.data.ProgressionRepository
import com.apexchess.app.data.local.ChessDatabase
import com.apexchess.app.data.preferences.ActiveGameRepository
import com.apexchess.app.data.preferences.ActiveGameSnapshot
import com.apexchess.app.data.preferences.SettingsRepository
import com.apexchess.app.domain.bots.BotMoveSelector
import com.apexchess.app.domain.coach.CoachEngine
import com.apexchess.app.domain.puzzles.PuzzleEngine
import com.apexchess.app.domain.review.GameReviewPipeline
import com.apexchess.app.ui.audio.CoachVoiceSpeaker
import com.apexchess.app.ui.audio.SoundEffectsPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ApexChessApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var activeGameRepository: ActiveGameRepository
        private set
    lateinit var stockfishService: StockfishService
        private set
    lateinit var openingBook: OpeningBook
        private set
    lateinit var puzzleEngine: PuzzleEngine
        private set
    lateinit var database: ChessDatabase
        private set
    lateinit var gameRepository: GameRepository
        private set
    lateinit var progressionRepository: ProgressionRepository
        private set
    lateinit var botMoveSelector: BotMoveSelector
        private set
    lateinit var coachEngine: CoachEngine
        private set
    lateinit var reviewPipeline: GameReviewPipeline
        private set
    lateinit var soundPlayer: SoundEffectsPlayer
        private set
    lateinit var coachVoiceSpeaker: CoachVoiceSpeaker
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        activeGameRepository = ActiveGameRepository(this)
        stockfishService = StockfishService(this)
        openingBook = runCatching { OpeningBook.loadFromAssets(this) }
            .getOrElse { OpeningBook(emptyList()) }
        puzzleEngine = runCatching { PuzzleEngine.loadFromAssets(this) }
            .getOrElse { PuzzleEngine(emptyList()) }
        database = ChessDatabase.getInstance(this)
        gameRepository = GameRepository(database.gameDao(), database.botProgressDao())
        progressionRepository = ProgressionRepository(database.progressionDao(), database.gameDao())
        botMoveSelector = BotMoveSelector()
        coachEngine = CoachEngine(openingBook)
        reviewPipeline = GameReviewPipeline(stockfishService, openingBook, coachEngine)
        soundPlayer = SoundEffectsPlayer(this)
        coachVoiceSpeaker = CoachVoiceSpeaker(this)
        backupManager = BackupManager(database, settingsRepository)

        // Ensure default local profile exists & warm up Stockfish NNUE extraction in background
        appScope.launch {
            progressionRepository.getOrCreateProfile()
            val prefs = settingsRepository.settings.first()
            coachVoiceSpeaker.applyConfig(
                enginePackage = prefs.coachVoiceEngine,
                voiceName = prefs.coachVoiceName,
                rate = prefs.coachVoiceRate,
                pitch = prefs.coachVoicePitch
            )
            stockfishService.initialize(
                threads = prefs.engineThreads,
                hashMb = prefs.engineHashMb
            )
        }
    }

    fun saveActiveGameAsync(snapshot: ActiveGameSnapshot) {
        appScope.launch { activeGameRepository.save(snapshot) }
    }

    fun clearActiveGameAsync() {
        appScope.launch { activeGameRepository.clear() }
    }

    override fun onTerminate() {
        coachVoiceSpeaker.shutdown()
        stockfishService.shutdown()
        super.onTerminate()
    }
}
