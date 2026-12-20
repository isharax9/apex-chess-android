package com.apexchess.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.domain.lessons.LessonCatalog
import com.apexchess.app.domain.puzzles.ChessPuzzle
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
import com.apexchess.app.ui.screens.settings.SettingsScreen
import com.apexchess.app.ui.theme.ApexChessTheme
import com.apexchess.app.ui.theme.ApexColors
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF302E2B.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF262421.toInt())
        )
        val app = application as ApexChessApplication
        setContent {
            ApexChessTheme {
                ApexChessRoot(app = app)
            }
        }
    }
}

private enum class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    PUZZLES("puzzles", "Puzzles", Icons.Rounded.Extension),
    LEARN("learn", "Learn", Icons.Rounded.School),
    REVIEW("review_hub", "Review", Icons.Rounded.AutoGraph),
    MORE("more", "More", Icons.Rounded.Menu)
}

@Composable
private fun ApexChessRoot(app: ApexChessApplication) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val engineState by app.stockfishService.state.collectAsStateWithLifecycle()
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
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
    LaunchedEffect(allGames.size) {
        val plies = app.gameRepository.getPersonalMistakePlies(40)
        personalPuzzles = app.puzzleEngine.buildPersonalPuzzles(plies)
    }

    val engineVersion = remember(engineState) { app.stockfishService.engineVersion() }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = BottomTab.entries.any { it.route == currentRoute }
    val isEdgeToEdgeBoardRoute = currentRoute?.startsWith("play/") == true ||
        currentRoute?.startsWith("puzzle_solve/") == true ||
        currentRoute?.startsWith("lesson_play/") == true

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

    fun openGameReview(gameId: Long) {
        navController.navigate("review_detail/$gameId")
    }

    fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        scope.launch {
            app.settingsRepository.update(transform)
            val updated = transform(settings)
            app.stockfishService.configureResources(
                threads = updated.engineThreads,
                hashMb = updated.engineHashMb
            )
        }
    }

    Scaffold(
        containerColor = ApexColors.Background,
        contentWindowInsets = if (isEdgeToEdgeBoardRoute) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = ApexColors.Surface,
                    contentColor = ApexColors.TextPrimary
                ) {
                    for (tab in BottomTab.entries) {
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ApexColors.EmeraldPrimary,
                                selectedTextColor = ApexColors.EmeraldPrimary,
                                unselectedIconColor = ApexColors.TextMuted,
                                unselectedTextColor = ApexColors.TextMuted,
                                indicatorColor = ApexColors.EmeraldPrimary.copy(alpha = 0.16f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(navController = navController, startDestination = BottomTab.HOME.route) {
                // TAB 1: HOME HUB
                composable(BottomTab.HOME.route) {
                    HomeScreen(
                        profile = profile,
                        engineState = engineState,
                        dailyPuzzle = dailyPuzzle,
                        recentGames = recentGames,
                        onOpenProfile = { navController.navigate("profile") },
                        onOpenDailyPuzzle = {
                            if (dailyPuzzle != null) {
                                navController.navigate("puzzle_solve/DAILY/${dailyPuzzle.id}")
                            } else {
                                navigateTopLevel(BottomTab.PUZZLES.route)
                            }
                        },
                        onOpenPuzzles = { navigateTopLevel(BottomTab.PUZZLES.route) },
                        onOpenBots = { navController.navigate("bots") },
                        onStartQuickCoach = {
                            launchMatch(PlayMode.COACH, "bot_nadia", PieceColor.WHITE, TimeControl.UNLIMITED)
                        },
                        onStartQuickRematch = { botId ->
                            launchMatch(PlayMode.BOT, botId, PieceColor.WHITE, TimeControl.RAPID_10_0)
                        },
                        onStartPassAndPlay = {
                            launchMatch(PlayMode.OTB, "bot_nadia", PieceColor.WHITE, TimeControl.RAPID_10_0)
                        },
                        onOpenAnalysis = { navController.navigate("analysis") },
                        onOpenReviewHub = { navigateTopLevel(BottomTab.REVIEW.route) },
                        onReviewGame = ::openGameReview
                    )
                }

                // TAB 2: PUZZLES MAP
                composable(BottomTab.PUZZLES.route) {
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
                composable(BottomTab.LEARN.route) {
                    LearnPathScreen(
                        completedLessonIds = completedLessonIds,
                        onStartLesson = { lessonId ->
                            navController.navigate("lesson_play/$lessonId")
                        }
                    )
                }

                // TAB 4: GAME HISTORY & REVIEW HUB
                composable(BottomTab.REVIEW.route) {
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
                composable(BottomTab.MORE.route) {
                    MoreScreen(
                        profile = profile,
                        unlockedAwardsCount = unlockedAwardIds.size,
                        onOpenProfile = { navController.navigate("profile") },
                        onOpenBots = { navController.navigate("bots") },
                        onStartCoach = {
                            launchMatch(PlayMode.COACH, "bot_nadia", PieceColor.WHITE, TimeControl.UNLIMITED)
                        },
                        onOpenAnalysis = { navController.navigate("analysis") },
                        onStartPassAndPlay = {
                            launchMatch(PlayMode.OTB, "bot_nadia", PieceColor.WHITE, TimeControl.RAPID_10_0)
                        },
                        onOpenSettings = { navController.navigate("settings") }
                    )
                }

                // SECONDARY ROUTES (Preserving 100% of existing features)
                composable("bots") {
                    BotSelectionScreen(
                        botProgressMap = botProgressMap,
                        onStartMatch = { botId, mode, color, tc ->
                            launchMatch(mode, botId, color, tc)
                        }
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

                composable("profile") {
                    ProfileScreen(
                        profile = profile,
                        unlockedAwardIds = unlockedAwardIds,
                        recentGames = recentGames,
                        onUpdateDisplayName = { newName ->
                            scope.launch { app.progressionRepository.updateDisplayName(newName) }
                        },
                        onReviewGame = ::openGameReview,
                        onViewAllGames = { navigateTopLevel(BottomTab.REVIEW.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        settings = settings,
                        engineVersion = engineVersion,
                        onUpdateSettings = ::updateAppSettings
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
                        onMove = playVm::onPlayerMove,
                        onHint = playVm::requestHint,
                        onTakeBack = playVm::takeBackMove,
                        onStepBack = playVm::stepBack,
                        onStepForward = playVm::stepForward,
                        onShowFollowUp = playVm::showRefutationFollowUp,
                        onJumpToPly = playVm::jumpToPly,
                        onFlip = playVm::toggleFlip,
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
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
