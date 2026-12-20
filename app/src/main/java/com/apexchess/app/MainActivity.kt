package com.apexchess.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.data.BackupManager
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.data.preferences.ProfilePhotoManager
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.lessons.LessonCatalog
import com.apexchess.app.domain.progression.RatingCategory
import com.apexchess.app.domain.puzzles.ChessPuzzle
import com.apexchess.app.ui.components.CoachSessionSetupSheet
import com.apexchess.app.ui.components.LiquidGlassBottomNavBar
import com.apexchess.app.ui.components.LiquidNavTab
import com.apexchess.app.ui.screens.analysis.AnalysisScreen
import com.apexchess.app.ui.screens.analysis.AnalysisViewModel
import com.apexchess.app.ui.screens.bots.BotSelectionScreen
import com.apexchess.app.ui.screens.home.HomeScreen
import com.apexchess.app.ui.screens.learn.LearnPathScreen
import com.apexchess.app.ui.screens.learn.LessonPlayScreen
import com.apexchess.app.ui.screens.more.MoreScreen
import com.apexchess.app.ui.screens.play.PlayMode
import com.apexchess.app.ui.screens.play.PlayScreen
import com.apexchess.app.ui.screens.play.PlayViewModel
import com.apexchess.app.ui.screens.play.TimeControl
import com.apexchess.app.ui.screens.profile.ProfileScreen
import com.apexchess.app.ui.screens.puzzles.PuzzleSolveScreen
import com.apexchess.app.ui.screens.puzzles.PuzzlesPathScreen
import com.apexchess.app.ui.screens.review.GameReviewScreen
import com.apexchess.app.ui.screens.review.GameReviewViewModel
import com.apexchess.app.ui.screens.review.ReviewHubScreen
import com.apexchess.app.ui.screens.settings.BoardAppearanceScreen
import com.apexchess.app.ui.screens.settings.SettingsScreen
import com.apexchess.app.ui.theme.ApexChessTheme
import com.apexchess.app.ui.theme.ApexColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        val app = application as ApexChessApplication
        setContent {
            ApexChessTheme {
                ApexChessRoot(app = app)
            }
        }
    }

    override fun onPause() {
        (application as? ApexChessApplication)?.coachVoiceSpeaker?.stop()
        super.onPause()
    }

    override fun onStop() {
        (application as? ApexChessApplication)?.coachVoiceSpeaker?.stop()
        super.onStop()
    }
}

@Composable
private fun ApexChessRoot(app: ApexChessApplication) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val engineState by app.stockfishService.state.collectAsStateWithLifecycle()
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val activeGame by app.activeGameRepository.activeGame.collectAsStateWithLifecycle(initialValue = null)
    val profile by app.progressionRepository.observeProfile().collectAsStateWithLifecycle(initialValue = UserProfileEntity())
    val allGames by app.gameRepository.observeAllGames().collectAsStateWithLifecycle(initialValue = emptyList())
    val recentGames by app.gameRepository.observeRecentGames(6).collectAsStateWithLifecycle(initialValue = emptyList())
    val botProgressList by app.gameRepository.observeBotProgress().collectAsStateWithLifecycle(initialValue = emptyList())
    val puzzleProgressList by app.progressionRepository.observePuzzleProgress().collectAsStateWithLifecycle(initialValue = emptyList())
    val lessonProgressList by app.progressionRepository.observeLessonProgress().collectAsStateWithLifecycle(initialValue = emptyList())
    val awardsList by app.progressionRepository.observeAwards().collectAsStateWithLifecycle(initialValue = emptyList())

    val botProgressMap = remember(botProgressList) { botProgressList.associateBy { it.botId } }
    val solvedPuzzleIds = remember(puzzleProgressList) { puzzleProgressList.filter { it.solved }.map { it.puzzleId }.toSet() }
    val completedLessonIds = remember(lessonProgressList) { lessonProgressList.filter { it.completed }.map { it.lessonId }.toSet() }
    val unlockedAwardIds = remember(awardsList) { awardsList.map { it.awardId }.toSet() }

    val dailyPuzzle = remember { app.puzzleEngine.dailyPuzzle() }
    var personalPuzzles by remember { mutableStateOf<List<ChessPuzzle>>(emptyList()) }
    var showHomeCoachSetupSheet by remember { mutableStateOf(false) }

    // Backfill ratings from existing game history + refresh personal mistake puzzles
    LaunchedEffect(allGames.size) {
        app.progressionRepository.syncRatingsFromHistoryIfNeeded(allGames)
        val plies = app.gameRepository.getPersonalMistakePlies(40)
        personalPuzzles = app.puzzleEngine.buildPersonalPuzzles(plies)
    }

    // Keep Inbuilt Phone TTS voice settings in sync whenever saved preferences load or change
    LaunchedEffect(settings.coachVoiceEngine, settings.coachVoiceName, settings.coachVoiceRate, settings.coachVoicePitch) {
        app.coachVoiceSpeaker.applyConfig(
            enginePackage = settings.coachVoiceEngine,
            voiceName = settings.coachVoiceName,
            rate = settings.coachVoiceRate,
            pitch = settings.coachVoicePitch
        )
    }

    val engineVersion = remember(engineState) { app.stockfishService.engineVersion() }
    val availableEngines by app.coachVoiceSpeaker.availableEngines.collectAsStateWithLifecycle()
    val activeEngineLabel by app.coachVoiceSpeaker.activeEngineLabel.collectAsStateWithLifecycle()
    val availableVoices by app.coachVoiceSpeaker.availableVoices.collectAsStateWithLifecycle()
    val hapticHardwareProfile = remember { app.soundPlayer.haptics.hardwareProfile }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = LiquidNavTab.entries.any { it.route == currentRoute }

    // Immediately silence any active TTS utterance whenever the user navigates back or switches screens
    LaunchedEffect(currentRoute) {
        app.coachVoiceSpeaker.stop()
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchMatch(mode: PlayMode, botId: String, color: PieceColor, tc: TimeControl) {
        navController.navigate("play/${mode.name}/$botId/${color.name}/${tc.name}")
    }

    fun launchRatedCategory(category: RatingCategory) {
        when (category) {
            RatingCategory.PUZZLES -> {
                val next = app.puzzleEngine.curatedPuzzles.firstOrNull { it.id !in solvedPuzzleIds }
                    ?: app.puzzleEngine.curatedPuzzles.firstOrNull()
                if (next != null) {
                    navController.navigate("puzzle_solve/CURATED/${next.id}")
                } else {
                    navigateTopLevel(LiquidNavTab.PUZZLES.route)
                }
            }
            RatingCategory.RAPID -> {
                val targetBot = BotCatalog.allBots.minByOrNull { abs(it.elo - profile.rapidElo) }
                    ?: BotCatalog.findById("bot_nadia")
                launchMatch(PlayMode.BOT, targetBot.id, PieceColor.WHITE, TimeControl.RAPID_10_0)
            }
            RatingCategory.BLITZ -> {
                val targetBot = BotCatalog.allBots.minByOrNull { abs(it.elo - profile.blitzElo) }
                    ?: BotCatalog.findById("bot_nadia")
                launchMatch(PlayMode.BOT, targetBot.id, PieceColor.WHITE, TimeControl.BLITZ_3_2)
            }
            RatingCategory.BULLET -> {
                val targetBot = BotCatalog.allBots.minByOrNull { abs(it.elo - profile.bulletElo) }
                    ?: BotCatalog.findById("bot_nadia")
                launchMatch(PlayMode.BOT, targetBot.id, PieceColor.WHITE, TimeControl.BULLET_2_1)
            }
        }
    }

    fun openGameReview(gameId: Long) {
        navController.navigate("review_detail/$gameId")
    }

    fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        scope.launch {
            app.settingsRepository.update(transform)
            val updated = transform(settings)
            app.coachVoiceSpeaker.applyConfig(
                enginePackage = updated.coachVoiceEngine,
                voiceName = updated.coachVoiceName,
                rate = updated.coachVoiceRate,
                pitch = updated.coachVoicePitch
            )
            if (!updated.coachVoiceEnabled && !updated.announceMovesEnabled) {
                app.coachVoiceSpeaker.stop()
            }
            app.stockfishService.configureResources(
                threads = updated.engineThreads,
                hashMb = updated.engineHashMb
            )
        }
    }

    // Full-bleed root container so screens flow underneath the translucent Apple Liquid Glass dock
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
    ) {
        val topRoutes = remember { LiquidNavTab.entries.map { it.route }.toSet() }
        NavHost(
            navController = navController,
            startDestination = LiquidNavTab.HOME.route,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (targetState.destination.route in topRoutes && initialState.destination.route in topRoutes) {
                    fadeIn(animationSpec = tween(170, easing = FastOutSlowInEasing))
                } else {
                    slideInHorizontally(
                        initialOffsetX = { (it * 0.14f).toInt() },
                        animationSpec = tween(230, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
                }
            },
            exitTransition = {
                if (targetState.destination.route in topRoutes && initialState.destination.route in topRoutes) {
                    fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
                } else {
                    slideOutHorizontally(
                        targetOffsetX = { -(it * 0.08f).toInt() },
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(170, easing = FastOutSlowInEasing))
                }
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -(it * 0.10f).toInt() },
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { (it * 0.14f).toInt() },
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(170, easing = FastOutSlowInEasing))
            }
        ) {
            // TAB 1: HOME HUB
            composable(LiquidNavTab.HOME.route) {
                HomeScreen(
                    profile = profile,
                    avatarPath = settings.userAvatarPath,
                    engineState = engineState,
                    activeGame = activeGame,
                    dailyPuzzle = dailyPuzzle,
                    allGames = allGames,
                    recentGames = recentGames,
                    onResumeActiveGame = { navController.navigate("play_resume") },
                    onDiscardActiveGame = { app.clearActiveGameAsync() },
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenDailyPuzzle = {
                        if (dailyPuzzle != null) {
                            navController.navigate("puzzle_solve/DAILY/${dailyPuzzle.id}")
                        } else {
                            navigateTopLevel(LiquidNavTab.PUZZLES.route)
                        }
                    },
                    onOpenPuzzles = { navigateTopLevel(LiquidNavTab.PUZZLES.route) },
                    onOpenBots = { navController.navigate("bots") },
                    onStartQuickCoach = { showHomeCoachSetupSheet = true },
                    onStartQuickRematch = { botId ->
                        launchMatch(PlayMode.BOT, botId, PieceColor.WHITE, TimeControl.RAPID_10_0)
                    },
                    onPlayRatingCategory = ::launchRatedCategory,
                    onStartPassAndPlay = {
                        launchMatch(PlayMode.OTB, "bot_nadia", PieceColor.WHITE, TimeControl.RAPID_10_0)
                    },
                    onOpenAnalysis = { navController.navigate("analysis") },
                    onOpenReviewHub = { navigateTopLevel(LiquidNavTab.REVIEW.route) },
                    onReviewGame = ::openGameReview
                )
            }

            // TAB 2: PUZZLES MAP
            composable(LiquidNavTab.PUZZLES.route) {
                PuzzlesPathScreen(
                    profile = profile,
                    curatedPuzzles = app.puzzleEngine.curatedPuzzles,
                    dailyPuzzle = dailyPuzzle,
                    personalPuzzles = personalPuzzles,
                    solvedIds = solvedPuzzleIds,
                    onLaunchPuzzle = { mode, puzzleId ->
                        navController.navigate("puzzle_solve/$mode/$puzzleId")
                    }
                )
            }

            // TAB 3: LEARN PATH
            composable(LiquidNavTab.LEARN.route) {
                LearnPathScreen(
                    completedLessonIds = completedLessonIds,
                    onStartLesson = { lessonId ->
                        navController.navigate("lesson_play/$lessonId")
                    }
                )
            }

            // TAB 4: GAME HISTORY & REVIEW HUB
            composable(LiquidNavTab.REVIEW.route) {
                val reviewVm: GameReviewViewModel = viewModel(factory = GameReviewViewModel.Factory(app))
                ReviewHubScreen(
                    games = allGames,
                    onReviewGame = ::openGameReview,
                    onDeleteGame = { id -> scope.launch { app.gameRepository.deleteGame(id) } },
                    onImportPgn = { pgn, onError ->
                        scope.launch {
                            reviewVm.importPgnAndSave(pgn)
                                .onSuccess { newId -> openGameReview(newId) }
                                .onFailure { err -> onError(err.message ?: "Failed to parse PGN") }
                        }
                    }
                )
            }

            // TAB 5: MORE MENU
            composable(LiquidNavTab.MORE.route) {
                MoreScreen(
                    profile = profile,
                    avatarPath = settings.userAvatarPath,
                    unlockedAwardsCount = unlockedAwardIds.size,
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenBots = { navController.navigate("bots") },
                    onStartCoach = { showHomeCoachSetupSheet = true },
                    onOpenAnalysis = { navController.navigate("analysis") },
                    onStartPassAndPlay = {
                        launchMatch(PlayMode.OTB, "bot_nadia", PieceColor.WHITE, TimeControl.RAPID_10_0)
                    },
                    onOpenBoardAppearance = { navController.navigate("board_appearance") },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            // SECONDARY ROUTES (Preserving 100% of existing features)
            composable("bots") {
                BotSelectionScreen(
                    botProgressMap = botProgressMap,
                    onStartMatch = { botId, mode, color, tc ->
                        launchMatch(mode, botId, color, tc)
                    },
                    onApplyCoachGuidance = { style ->
                        updateAppSettings { style.applyTo(it) }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("analysis") {
                val analysisVm: AnalysisViewModel = viewModel(factory = AnalysisViewModel.Factory(app))
                val uiState by analysisVm.uiState.collectAsStateWithLifecycle()

                DisposableEffect(Unit) {
                    analysisVm.restartAnalysis()
                    onDispose { analysisVm.pauseEngine() }
                }

                AnalysisScreen(
                    uiState = uiState,
                    settings = settings,
                    onMove = analysisVm::onMove,
                    onPlayPvMove = analysisVm::playPvMove,
                    onJumpToPly = analysisVm::jumpToPly,
                    onToggleEngine = analysisVm::toggleEngine,
                    onSetMultiPv = analysisVm::setMultiPv,
                    onToggleFlip = analysisVm::toggleFlip,
                    onToggleArrows = analysisVm::toggleArrows,
                    onReset = analysisVm::resetBoard,
                    onLoadFen = analysisVm::loadFen,
                    onLoadPgn = analysisVm::loadPgn,
                    onExportPgn = analysisVm::exportPgn
                )
            }

            composable(
                route = "analysis_game/{gameId}/{ply}",
                arguments = listOf(
                    navArgument("gameId") { type = NavType.LongType },
                    navArgument("ply") { type = NavType.IntType }
                )
            ) { entry ->
                val gameId = entry.arguments?.getLong("gameId") ?: return@composable
                val initialPly = entry.arguments?.getInt("ply") ?: 0
                val analysisVm: AnalysisViewModel = viewModel(factory = AnalysisViewModel.Factory(app))
                val uiState by analysisVm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(gameId, initialPly) {
                    analysisVm.loadSavedGame(gameId, initialPly)
                }

                DisposableEffect(Unit) {
                    onDispose { analysisVm.pauseEngine() }
                }

                AnalysisScreen(
                    uiState = uiState,
                    settings = settings,
                    onMove = analysisVm::onMove,
                    onPlayPvMove = analysisVm::playPvMove,
                    onJumpToPly = analysisVm::jumpToPly,
                    onToggleEngine = analysisVm::toggleEngine,
                    onSetMultiPv = analysisVm::setMultiPv,
                    onToggleFlip = analysisVm::toggleFlip,
                    onToggleArrows = analysisVm::toggleArrows,
                    onReset = analysisVm::resetBoard,
                    onLoadFen = analysisVm::loadFen,
                    onLoadPgn = analysisVm::loadPgn,
                    onExportPgn = analysisVm::exportPgn
                )
            }

            composable("profile") {
                ProfileScreen(
                    profile = profile,
                    avatarPath = settings.userAvatarPath,
                    unlockedAwardIds = unlockedAwardIds,
                    allGames = allGames,
                    recentGames = recentGames,
                    onUpdateDisplayName = { newName ->
                        scope.launch { app.progressionRepository.updateDisplayName(newName) }
                    },
                    onAvatarSelected = { uri ->
                        scope.launch {
                            val savedPath = withContext(Dispatchers.IO) {
                                ProfilePhotoManager.saveCroppedAvatar(app, uri)
                            }
                            if (savedPath != null) {
                                val oldPath = settings.userAvatarPath
                                app.settingsRepository.update { it.copy(userAvatarPath = savedPath) }
                                if (oldPath.isNotBlank() && oldPath != savedPath) {
                                    withContext(Dispatchers.IO) { ProfilePhotoManager.deleteAvatar(oldPath) }
                                }
                            }
                        }
                    },
                    onRemoveAvatar = {
                        scope.launch {
                            val oldPath = settings.userAvatarPath
                            app.settingsRepository.update { it.copy(userAvatarPath = "") }
                            withContext(Dispatchers.IO) { ProfilePhotoManager.deleteAvatar(oldPath) }
                        }
                    },
                    onPlayRatingCategory = ::launchRatedCategory,
                    onReviewGame = ::openGameReview,
                    onViewAllGames = { navigateTopLevel(LiquidNavTab.REVIEW.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("board_appearance") {
                BoardAppearanceScreen(
                    settings = settings,
                    onUpdateSettings = ::updateAppSettings,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    engineVersion = engineVersion,
                    availableEngines = availableEngines,
                    activeEngineLabel = activeEngineLabel,
                    availableVoices = availableVoices,
                    hapticHardwareProfile = hapticHardwareProfile,
                    onTestVoice = { enginePkg, voiceName, rate, pitch ->
                        app.coachVoiceSpeaker.testVoice(enginePkg, voiceName, rate, pitch)
                    },
                    onPreviewPieceHaptic = { pieceType ->
                        app.soundPlayer.previewPieceSignature(
                            pieceType = pieceType,
                            soundEnabled = settings.soundEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            hapticIntensity = settings.hapticIntensity
                        )
                    },
                    onPreviewEventHaptic = { sig, snd ->
                        app.soundPlayer.previewEventSignature(
                            signature = sig,
                            sound = snd,
                            soundEnabled = settings.soundEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            hapticIntensity = settings.hapticIntensity
                        )
                    },
                    onBackupJsonToUri = { uri, onStatus ->
                        scope.launch {
                            val json = runCatching { app.backupManager.exportFullBackupJson() }
                                .getOrElse { err ->
                                    onStatus("Backup failed: ${err.message ?: "unknown error"}")
                                    return@launch
                                }
                            BackupManager.writeTextToUri(app, uri, json)
                                .onSuccess { onStatus("Full backup saved (${allGames.size} games, ratings & settings).") }
                                .onFailure { err -> onStatus("Backup failed: ${err.message ?: "could not write file"}") }
                        }
                    },
                    onRestoreJsonFromUri = { uri, onStatus ->
                        scope.launch {
                            val raw = BackupManager.readTextFromUri(app, uri)
                                .getOrElse { err ->
                                    onStatus("Restore failed: ${err.message ?: "could not read file"}")
                                    return@launch
                                }
                            app.backupManager.restoreFullBackupJson(raw)
                                .onSuccess { sum ->
                                    onStatus(
                                        "Restored ${sum.displayName}: ${sum.gamesRestored} games, " +
                                            "${sum.botRecordsRestored} bots, ${sum.awardsRestored} awards!"
                                    )
                                }
                                .onFailure { err ->
                                    onStatus("Restore failed: ${err.message ?: "invalid backup file"}")
                                }
                        }
                    },
                    onExportPgnToUri = { uri, onStatus ->
                        scope.launch {
                            app.backupManager.exportAllGamesPgn()
                                .onSuccess { (pgn, count) ->
                                    BackupManager.writeTextToUri(app, uri, pgn)
                                        .onSuccess { onStatus("Exported $count game${if (count == 1) "" else "s"} as PGN!") }
                                        .onFailure { err -> onStatus("PGN export failed: ${err.message ?: "write error"}") }
                                }
                                .onFailure { err ->
                                    onStatus(err.message ?: "No saved games to export yet.")
                                }
                        }
                    },
                    onOpenBoardAppearance = { navController.navigate("board_appearance") },
                    onUpdateSettings = ::updateAppSettings,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "puzzle_solve/{mode}/{puzzleId}",
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType },
                    navArgument("puzzleId") { type = NavType.StringType }
                )
            ) { entry ->
                val mode = entry.arguments?.getString("mode") ?: "CURATED"
                val puzzleId = entry.arguments?.getString("puzzleId") ?: ""
                val queue = if (mode == "PERSONAL") personalPuzzles else app.puzzleEngine.curatedPuzzles
                val target = when (mode) {
                    "DAILY" -> dailyPuzzle ?: queue.first()
                    "PERSONAL" -> personalPuzzles.firstOrNull { it.id == puzzleId } ?: queue.first()
                    else -> app.puzzleEngine.curatedPuzzles.firstOrNull { it.id == puzzleId } ?: queue.first()
                }
                PuzzleSolveScreen(
                    app = app,
                    initialPuzzle = target,
                    puzzleQueue = queue,
                    settings = settings,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "lesson_play/{lessonId}",
                arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
            ) { entry ->
                val lessonId = entry.arguments?.getString("lessonId") ?: ""
                val lesson = remember(lessonId) { LessonCatalog.findById(lessonId) }
                LessonPlayScreen(
                    app = app,
                    lesson = lesson,
                    settings = settings,
                    onCompleted = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("play_resume") {
                val playVm: PlayViewModel = viewModel(factory = PlayViewModel.Factory(app))
                val uiState by playVm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    val saved = app.activeGameRepository.getSnapshot()
                    if (saved != null) {
                        playVm.resumeSavedGame(saved)
                    } else {
                        playVm.startNewMatch(PlayMode.BOT, "bot_nadia", PieceColor.WHITE, TimeControl.RAPID_10_0)
                    }
                }

                PlayScreen(
                    uiState = uiState,
                    settings = settings,
                    userAvatarPath = settings.userAvatarPath,
                    userInitials = profile.avatarInitials,
                    availableEngines = availableEngines,
                    activeEngineLabel = activeEngineLabel,
                    availableVoices = availableVoices,
                    onTestVoice = { enginePkg, voiceName, rate, pitch ->
                        app.coachVoiceSpeaker.testVoice(enginePkg, voiceName, rate, pitch)
                    },
                    onMove = playVm::onPlayerMove,
                    onHint = playVm::requestHint,
                    onTakeBack = playVm::takeBackMove,
                    onStepBack = playVm::stepBack,
                    onStepForward = playVm::stepForward,
                    onShowFollowUp = playVm::showRefutationFollowUp,
                    onJumpToPly = playVm::jumpToPly,
                    onFlip = playVm::toggleFlip,
                    onAbort = {
                        playVm.abortMatch()
                        navController.popBackStack()
                    },
                    onResign = playVm::resign,
                    onDraw = playVm::declareDraw,
                    onRematch = { playVm.startNewMatch(uiState.mode, uiState.bot.id, uiState.playerColor, uiState.timeControl) },
                    onStartNewMatch = { newMode, newBot, newColor, newTc ->
                        playVm.startNewMatch(newMode, newBot, newColor, newTc)
                    },
                    onRefreshEvalBar = playVm::refreshEvalBar,
                    onExportPgn = playVm::exportCurrentPgn,
                    onUpdateSettings = ::updateAppSettings,
                    onDismissGameOverModal = playVm::dismissGameOverModal,
                    onReviewGame = ::openGameReview,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "play/{mode}/{botId}/{color}/{tc}",
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType },
                    navArgument("botId") { type = NavType.StringType },
                    navArgument("color") { type = NavType.StringType },
                    navArgument("tc") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val mode = PlayMode.valueOf(backStackEntry.arguments?.getString("mode") ?: "BOT")
                val botId = backStackEntry.arguments?.getString("botId") ?: "bot_nadia"
                val color = PieceColor.valueOf(backStackEntry.arguments?.getString("color") ?: "WHITE")
                val tc = TimeControl.valueOf(backStackEntry.arguments?.getString("tc") ?: "UNLIMITED")

                val playVm: PlayViewModel = viewModel(factory = PlayViewModel.Factory(app))
                val uiState by playVm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(mode, botId, color, tc) {
                    playVm.startNewMatch(mode, botId, color, tc)
                }

                PlayScreen(
                    uiState = uiState,
                    settings = settings,
                    userAvatarPath = settings.userAvatarPath,
                    userInitials = profile.avatarInitials,
                    availableEngines = availableEngines,
                    activeEngineLabel = activeEngineLabel,
                    availableVoices = availableVoices,
                    onTestVoice = { enginePkg, voiceName, rate, pitch ->
                        app.coachVoiceSpeaker.testVoice(enginePkg, voiceName, rate, pitch)
                    },
                    onMove = playVm::onPlayerMove,
                    onHint = playVm::requestHint,
                    onTakeBack = playVm::takeBackMove,
                    onStepBack = playVm::stepBack,
                    onStepForward = playVm::stepForward,
                    onShowFollowUp = playVm::showRefutationFollowUp,
                    onJumpToPly = playVm::jumpToPly,
                    onFlip = playVm::toggleFlip,
                    onAbort = {
                        playVm.abortMatch()
                        navController.popBackStack()
                    },
                    onResign = playVm::resign,
                    onDraw = playVm::declareDraw,
                    onRematch = { playVm.startNewMatch(uiState.mode, uiState.bot.id, uiState.playerColor, uiState.timeControl) },
                    onStartNewMatch = { newMode, newBot, newColor, newTc ->
                        playVm.startNewMatch(newMode, newBot, newColor, newTc)
                    },
                    onRefreshEvalBar = playVm::refreshEvalBar,
                    onExportPgn = playVm::exportCurrentPgn,
                    onUpdateSettings = ::updateAppSettings,
                    onDismissGameOverModal = playVm::dismissGameOverModal,
                    onReviewGame = ::openGameReview,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "review_detail/{gameId}",
                arguments = listOf(navArgument("gameId") { type = NavType.LongType })
            ) { backStackEntry ->
                val gameId = backStackEntry.arguments?.getLong("gameId") ?: return@composable
                val reviewVm: GameReviewViewModel = viewModel(factory = GameReviewViewModel.Factory(app))
                val uiState by reviewVm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(gameId) {
                    reviewVm.loadGame(gameId)
                }

                GameReviewScreen(
                    uiState = uiState,
                    settings = settings,
                    userAvatarPath = settings.userAvatarPath,
                    userInitials = profile.avatarInitials,
                    onSelectPly = reviewVm::selectPly,
                    onNextKeyMoment = reviewVm::jumpToNextKeyMoment,
                    onToggleAutoPlay = reviewVm::toggleAutoPlay,
                    onPreviewBestLine = reviewVm::previewBestContinuation,
                    onRunReview = reviewVm::runStockfishReview,
                    onStartRetryDrill = reviewVm::startRetryMistakesDrill,
                    onExitRetryDrill = reviewVm::exitRetryDrill,
                    onSubmitDrillMove = reviewVm::submitDrillMove,
                    onRevealDrillSolution = reviewVm::revealDrillSolution,
                    onNextDrill = reviewVm::nextDrillPuzzle,
                    onFlip = reviewVm::toggleFlip,
                    onOpenAnalysis = { id, ply -> navController.navigate("analysis_game/$id/$ply") },
                    onNewGame = { navController.navigate("bots") },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Translucent Apple / macOS Liquid Glass Bottom Dock overlaid cleanly over scrollable screens
        if (showBottomBar) {
            LiquidGlassBottomNavBar(
                currentRoute = currentRoute,
                onSelectTab = { tab -> navigateTopLevel(tab.route) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (showHomeCoachSetupSheet) {
            CoachSessionSetupSheet(
                initialBotId = "bot_nadia",
                onDismiss = { showHomeCoachSetupSheet = false },
                onStartCoachSession = { botId, color, tc, guidanceStyle ->
                    updateAppSettings { guidanceStyle.applyTo(it) }
                    launchMatch(PlayMode.COACH, botId, color, tc)
                }
            )
        }
    }
}
