package com.apexchess.app

import android.app.Application
import com.apexchess.app.core.chess.OpeningBook
import com.apexchess.app.core.engine.StockfishService
import com.apexchess.app.data.GameRepository
import com.apexchess.app.data.local.ChessDatabase
import com.apexchess.app.data.preferences.SettingsRepository
import com.apexchess.app.domain.bots.BotMoveSelector
import com.apexchess.app.domain.coach.CoachEngine
import com.apexchess.app.domain.review.GameReviewPipeline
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
    lateinit var stockfishService: StockfishService
        private set
    lateinit var openingBook: OpeningBook
        private set
    lateinit var database: ChessDatabase
        private set
    lateinit var gameRepository: GameRepository
        private set
    lateinit var botMoveSelector: BotMoveSelector
        private set
    lateinit var coachEngine: CoachEngine
        private set
    lateinit var reviewPipeline: GameReviewPipeline
        private set
    lateinit var soundPlayer: SoundEffectsPlayer
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        stockfishService = StockfishService(this)
        openingBook = runCatching { OpeningBook.loadFromAssets(this) }
            .getOrElse { OpeningBook(emptyList()) }
        database = ChessDatabase.getInstance(this)
        gameRepository = GameRepository(database.gameDao(), database.botProgressDao())
        botMoveSelector = BotMoveSelector()
        coachEngine = CoachEngine(openingBook)
        reviewPipeline = GameReviewPipeline(stockfishService, openingBook, coachEngine)
        soundPlayer = SoundEffectsPlayer(this)

        // Warm up Stockfish NNUE extraction & initialization immediately in background
        appScope.launch {
            val prefs = settingsRepository.settings.first()
            stockfishService.initialize(
                threads = prefs.engineThreads,
                hashMb = prefs.engineHashMb
            )
        }
    }

    override fun onTerminate() {
        stockfishService.shutdown()
        super.onTerminate()
    }
}
