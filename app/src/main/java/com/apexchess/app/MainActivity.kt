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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.ui.screens.analysis.AnalysisScreen
import com.apexchess.app.ui.screens.analysis.AnalysisViewModel
import com.apexchess.app.ui.screens.bots.BotSelectionScreen
import com.apexchess.app.ui.screens.home.HomeScreen
import com.apexchess.app.ui.screens.play.PlayMode
import com.apexchess.app.ui.screens.play.PlayScreen
import com.apexchess.app.ui.screens.play.PlayViewModel
import com.apexchess.app.ui.screens.play.TimeControl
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
        // Edge-to-edge matte-dark status (#302E2B) and navigation (#262421) bar styling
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
    BOTS("bots", "Bots", Icons.Rounded.SmartToy),
    REVIEW("review_hub", "Review", Icons.Rounded.AutoGraph),
    ANALYSIS("analysis", "Analyze", Icons.Rounded.Psychology),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
private fun ApexChessRoot(app: ApexChessApplication) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val engineState by app.stockfishService.state.collectAsStateWithLifecycle()
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val allGames by app.gameRepository.observeAllGames().collectAsStateWithLifecycle(initialValue = emptyList())
    val recentGames by app.gameRepository.observeRecentGames(5).collectAsStateWithLifecycle(initialValue = emptyList())
    val botProgressList by app.gameRepository.observeBotProgress().collectAsStateWithLifecycle(initialValue = emptyList())
    val botProgressMap = remember(botProgressList) { botProgressList.associateBy { it.botId } }
    val engineVersion = remember(engineState) { app.stockfishService.engineVersion() }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = BottomTab.entries.any { it.route == currentRoute }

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

    val isFullScreenPlay = currentRoute?.startsWith("play/") == true

    Scaffold(
        containerColor = ApexColors.Background,
        contentWindowInsets = if (isFullScreenPlay) WindowInsets(0, 0, 0, 0) else ScaffoldDefaultsInsets(),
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
                composable(BottomTab.HOME.route) {
                    HomeScreen(
                        engineState = engineState,
                        engineVersion = engineVersion,
                        recentGames = recentGames,
                        onOpenBots = { navigateTopLevel(BottomTab.BOTS.route) },
                        onStartQuickCoach = {
                            launchMatch(PlayMode.COACH, "bot_nadia", PieceColor.WHITE, TimeControl.UNLIMITED)
                        },
                        onOpenReviewHub = { navigateTopLevel(BottomTab.REVIEW.route) },
                        onOpenAnalysis = { navigateTopLevel(BottomTab.ANALYSIS.route) },
                        onStartPassAndPlay = {
                            launchMatch(PlayMode.OTB, "bot_nadia", PieceColor.WHITE, TimeControl.RAPID_10_0)
                        },
                        onReviewGame = ::openGameReview
                    )
                }

                composable(BottomTab.BOTS.route) {
                    BotSelectionScreen(
                        botProgressMap = botProgressMap,
                        onStartMatch = { botId, mode, color, tc ->
                            launchMatch(mode, botId, color, tc)
                        }
                    )
                }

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

                composable(BottomTab.ANALYSIS.route) {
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

                composable(BottomTab.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        engineVersion = engineVersion,
                        onUpdateSettings = ::updateAppSettings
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

@Composable
private fun ScaffoldDefaultsInsets(): WindowInsets =
    androidx.compose.material3.ScaffoldDefaults.contentWindowInsets
