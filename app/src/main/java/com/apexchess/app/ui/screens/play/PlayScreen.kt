package com.apexchess.app.ui.screens.play

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.domain.coach.HintLevel
import com.apexchess.app.ui.audio.CoachVoiceOption
import com.apexchess.app.ui.audio.TtsEngineOption
import com.apexchess.app.ui.components.ApexBrandMark
import com.apexchess.app.ui.components.BotPortraitAvatar
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.CoachActionBar
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.CoachSettingsBottomSheet
import com.apexchess.app.ui.components.CompactMoveStrip
import com.apexchess.app.ui.components.GameActionBar
import com.apexchess.app.ui.components.GameOptionsBottomSheet
import com.apexchess.app.ui.components.GameOverModal
import com.apexchess.app.ui.components.HorizontalEvalBar
import com.apexchess.app.ui.components.NewGameBottomSheet
import com.apexchess.app.ui.components.PlayerStrip
import com.apexchess.app.ui.components.UserAvatarView
import com.apexchess.app.ui.components.VerticalEvalBar
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

/**
 * Matte-dark, thumb-zone anchored main chess screen.
 * Keeps the chessboard as the brightest, edge-to-edge focal element with zero clutter during play,
 * placing all secondary controls inside Modal Bottom Sheets.
 */
@Composable
fun PlayScreen(
    uiState: PlayUiState,
    settings: AppSettings,
    userAvatarPath: String = "",
    userInitials: String = "ME",
    availableEngines: List<TtsEngineOption> = emptyList(),
    activeEngineLabel: String = "Phone Built-in TTS",
    availableVoices: List<CoachVoiceOption> = emptyList(),
    onTestVoice: (enginePackage: String, voiceName: String, rate: Float, pitch: Float) -> Unit = { _, _, _, _ -> },
    onMove: (ChessMove) -> Unit,
    onHint: () -> Unit,
    onTakeBack: () -> Unit,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onShowFollowUp: () -> Unit,
    onJumpToPly: (Int) -> Unit,
    onFlip: () -> Unit,
    onAbort: () -> Unit = {},
    onResign: () -> Unit,
    onDraw: () -> Unit,
    onRematch: () -> Unit,
    onStartNewMatch: (PlayMode, String, PieceColor, TimeControl) -> Unit,
    onRefreshEvalBar: () -> Unit,
    onExportPgn: () -> String,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismissGameOverModal: () -> Unit,
    onReviewGame: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceSpeaker = remember(context) {
        (context.applicationContext as? ApexChessApplication)?.coachVoiceSpeaker
    }

    // Immediately stop any active TTS speech the moment the player leaves this match screen
    DisposableEffect(Unit) {
        onDispose { voiceSpeaker?.stop() }
    }

    var showOptionsSheet by remember { mutableStateOf(false) }
    var showCoachSettingsSheet by remember { mutableStateOf(false) }
    var showNewGameSheet by remember { mutableStateOf(false) }
    var expandedCoachMessage by remember { mutableStateOf<String?>(null) }

    val isCoachMode = uiState.mode == PlayMode.COACH
    val showVerticalEvalBar = !isCoachMode && settings.showEvalBarInBotGames
    val showHorizontalCoachEval = isCoachMode && settings.coachEvalBar
    val topColor = if (uiState.flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
    ) {
        // 1. Minimalist Slim Top Header (44dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ApexColors.TextSecondary
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                if (isCoachMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ApexBrandMark(modifier = Modifier.size(18.dp))
                        Text(
                            text = uiState.opening?.name ?: "Apex Coach",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = uiState.opening?.name ?: when (uiState.mode) {
                            PlayMode.BOT -> "Play vs ${uiState.bot.name}"
                            PlayMode.COACH -> "Coach Session"
                            PlayMode.OTB -> "Pass & Play"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!uiState.isViewingLive) {
                    Text(
                        text = "Inspecting move ${uiState.viewingPly}/${uiState.moves.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.GoldAccent
                    )
                }
            }

            if (isCoachMode) {
                IconButton(onClick = { showCoachSettingsSheet = true }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Coach Settings",
                        tint = ApexColors.TextSecondary
                    )
                }
            } else if (showVerticalEvalBar) {
                val formatted = uiState.currentEvalScore.formatDisplay(
                    isWhiteToMove = uiState.liveBoard.sideToMove == PieceColor.WHITE
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ApexColors.Surface,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = formatted,
                        style = ApexTextStyles.TabularMove,
                        color = ApexColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(44.dp))
            }
        }

        // 1.5. Horizontal Evaluation Bar in Coach Mode (directly beneath top bar)
        if (showHorizontalCoachEval) {
            HorizontalEvalBar(
                score = uiState.currentEvalScore,
                wdl = uiState.currentWdl,
                isWhiteToMove = uiState.liveBoard.sideToMove == PieceColor.WHITE,
                flipped = uiState.flipped,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
            )
        }

        // 2. Fixed-Height Contextual Header Slot (locks chessboard Y-position with 0px vertical jitter!)
        val headerSlotHeight = if (isCoachMode) 152.dp else 66.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerSlotHeight),
            contentAlignment = if (isCoachMode) Alignment.BottomCenter else Alignment.Center
        ) {
            if (uiState.outcome.isOver) {
                CompactGameOverBanner(
                    uiState = uiState,
                    onReviewGame = onReviewGame,
                    onRematch = onRematch
                )
            } else if (isCoachMode) {
                CoachDualBubbleHeader(
                    uiState = uiState,
                    onTakeBack = onTakeBack,
                    onShowFollowUp = onShowFollowUp,
                    onExpandMessage = { full -> expandedCoachMessage = full }
                )
            } else if (uiState.activeHint != null) {
                val hintScroll = rememberScrollState()
                LaunchedEffect(uiState.activeHint.message) { hintScroll.scrollTo(0) }
                Surface(
                    color = Color(0xFF1F2B36),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp, max = 62.dp)
                        .padding(horizontal = 10.dp)
                        .border(1.2.dp, ApexColors.SkyGreat.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .clickable { expandedCoachMessage = uiState.activeHint.message },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = "Hint",
                            tint = ApexColors.SkyGreat,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(hintScroll)
                        ) {
                            Text(
                                text = uiState.activeHint.message,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 14.5.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (uiState.mode == PlayMode.BOT && !uiState.botQuip.isNullOrBlank()) {
                Surface(
                    color = ApexColors.Surface.copy(alpha = 0.80f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Text(
                        text = "${uiState.bot.name}: ${uiState.botQuip}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        color = ApexColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // 3. Centered Board Assembly (BoxWithConstraints prevents overflow on any aspect ratio)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val evalBarWidth = if (showVerticalEvalBar) 20.dp else 0.dp
            val chromeHeight = if (isCoachMode) 48.dp + 34.dp + 8.dp else 48.dp + 48.dp + 34.dp + 10.dp
            val maxBoardForHeight = (maxHeight - chromeHeight).coerceAtLeast(220.dp)
            val maxBoardForWidth = (maxWidth - evalBarWidth).coerceAtLeast(220.dp)
            val boardSide = min(maxBoardForWidth, maxBoardForHeight)

            // Combine live Suggestion Arrows, Threat Arrows, and Hint/Follow-up Arrows
            val effectiveArrows = remember(
                isCoachMode,
                settings.coachSuggestionArrows,
                settings.coachThreatArrows,
                uiState.suggestionArrow,
                uiState.threatArrows,
                uiState.arrows,
                uiState.isViewingLive
            ) {
                if (!uiState.isViewingLive) emptyList()
                else if (!isCoachMode) uiState.arrows
                else buildList {
                    if (settings.coachThreatArrows) addAll(uiState.threatArrows)
                    if (settings.coachSuggestionArrows) uiState.suggestionArrow?.let { add(it) }
                    addAll(uiState.arrows)
                }.distinctBy { Triple(it.from, it.to, it.style) }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (!isCoachMode) {
                    val topActive = !uiState.outcome.isOver && uiState.liveBoard.sideToMove == topColor
                    PlayerStrip(
                        name = playerNameForColor(uiState, topColor),
                        avatarInitials = avatarInitialsForColor(uiState, topColor),
                        avatarAccent = avatarAccentForColor(uiState, topColor),
                        eloBadge = eloBadgeForColor(uiState, topColor),
                        pieceColor = topColor,
                        capturedFromOpponent = uiState.displayedBoard.missingPiecesOf(topColor.opposite),
                        materialAdvantage = materialAdvantageFor(uiState.displayedBoard.materialDiffForWhite(), topColor),
                        clockMs = if (uiState.timeControl != TimeControl.UNLIMITED) {
                            if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs
                        } else null,
                        isActiveTurn = topActive,
                        isThinking = uiState.isBotThinking && uiState.liveBoard.sideToMove == topColor,
                        avatarContent = if (uiState.mode != PlayMode.OTB) {
                            {
                                val ring = if (topActive) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.25f)
                                if (topColor == uiState.playerColor) {
                                    UserAvatarView(userAvatarPath, userInitials, size = 36.dp, cornerRadius = 9.dp, borderColor = ring)
                                } else {
                                    BotPortraitAvatar(uiState.bot.id, size = 36.dp, cornerRadius = 9.dp, borderColor = ring)
                                }
                            }
                        } else null
                    )
                }

                // Edge-to-Edge Chessboard + Flush Toggleable Eval Bar
                Row(
                    modifier = Modifier
                        .width(boardSide + evalBarWidth)
                        .height(boardSide),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showVerticalEvalBar) {
                        VerticalEvalBar(
                            score = uiState.currentEvalScore,
                            wdl = uiState.currentWdl,
                            isWhiteToMove = uiState.liveBoard.sideToMove == PieceColor.WHITE,
                            flipped = uiState.flipped,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                    ChessBoardCanvas(
                        board = uiState.displayedBoard,
                        flipped = uiState.flipped,
                        interactive = uiState.isViewingLive && uiState.isPlayersTurn && !uiState.isBotThinking,
                        palette = settings.boardPalette,
                        showCoordinates = settings.showCoordinates,
                        showLegalMoves = if (isCoachMode) settings.coachTeachLegalMoves else settings.showLegalMoves,
                        autoQueen = settings.autoQueen,
                        hapticsEnabled = settings.hapticsEnabled,
                        hapticIntensity = settings.hapticIntensity,
                        showMoveTrails = settings.showMoveTrails,
                        cornerRadius = 0.dp,
                        lastMoveFrom = uiState.lastMoveShown?.from,
                        lastMoveTo = uiState.lastMoveShown?.to,
                        hintSquare = uiState.activeHint?.highlightSquare,
                        arrows = effectiveArrows,
                        badge = if (!isCoachMode || settings.coachMoveFeedback) uiState.squareBadge else null,
                        kingOutcomeOverlay = if (uiState.isViewingLive && uiState.outcome.isOver) uiState.outcome else null,
                        allowedMoverColor = if (uiState.mode == PlayMode.OTB) null else uiState.playerColor,
                        onMoveSelected = onMove,
                        modifier = Modifier.size(boardSide)
                    )
                }

                // Bottom Player Strip (User)
                val bottomActive = !uiState.outcome.isOver && uiState.liveBoard.sideToMove == bottomColor
                PlayerStrip(
                    name = playerNameForColor(uiState, bottomColor),
                    avatarInitials = avatarInitialsForColor(uiState, bottomColor),
                    avatarAccent = avatarAccentForColor(uiState, bottomColor),
                    eloBadge = eloBadgeForColor(uiState, bottomColor),
                    pieceColor = bottomColor,
                    capturedFromOpponent = uiState.displayedBoard.missingPiecesOf(bottomColor.opposite),
                    materialAdvantage = materialAdvantageFor(uiState.displayedBoard.materialDiffForWhite(), bottomColor),
                    clockMs = if (uiState.timeControl != TimeControl.UNLIMITED) {
                        if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs
                    } else null,
                    isActiveTurn = bottomActive,
                    isThinking = uiState.isBotThinking && uiState.liveBoard.sideToMove == bottomColor,
                    avatarContent = if (uiState.mode != PlayMode.OTB) {
                        {
                            val ring = if (bottomActive) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.25f)
                            if (bottomColor == uiState.playerColor) {
                                UserAvatarView(userAvatarPath, userInitials, size = 36.dp, cornerRadius = 9.dp, borderColor = ring)
                            } else {
                                BotPortraitAvatar(uiState.bot.id, size = 36.dp, cornerRadius = 9.dp, borderColor = ring)
                            }
                        }
                    } else null
                )

                // Compact Single-Row Horizontal SAN Move Strip
                CompactMoveStrip(
                    sanMoves = uiState.sanMoves,
                    selectedPly = uiState.viewingPly,
                    openingLabel = if (uiState.mode != PlayMode.OTB && !uiState.botQuip.isNullOrBlank()) {
                        "${uiState.bot.name}: ${uiState.botQuip}"
                    } else null,
                    useFigurineNotation = settings.useFigurineNotation,
                    onSelectPly = onJumpToPly
                )
            }
        }

        // 4. Fixed Matte-Dark Thumb-Zone Bottom Action Bar (#262421)
        val hintLabel = if (uiState.mode == PlayMode.COACH) {
            when (uiState.nextHintLevel) {
                HintLevel.IDEA -> "Hint"
                HintLevel.PIECE -> "Piece"
                HintLevel.EXACT_MOVE -> "Best"
            }
        } else "Hint"

        if (isCoachMode) {
            CoachActionBar(
                isGameOver = uiState.outcome.isOver,
                canReview = uiState.savedGameId != null,
                canAbort = uiState.moves.size < 2,
                canHint = uiState.isViewingLive && uiState.isPlayersTurn && !uiState.isBotThinking,
                canUndo = uiState.moves.isNotEmpty() && !uiState.isBotThinking,
                canStepBack = uiState.viewingPly > 0,
                canStepForward = uiState.viewingPly < uiState.moves.size,
                hintLabel = hintLabel,
                onOptions = { showOptionsSheet = true },
                onAbortOrResign = {
                    if (uiState.moves.size < 2) onAbort() else onResign()
                },
                onHint = onHint,
                onUndo = onTakeBack,
                onStepBack = onStepBack,
                onStepForward = onStepForward,
                onNewGame = { showNewGameSheet = true },
                onGameReview = { uiState.savedGameId?.let(onReviewGame) }
            )
        } else {
            GameActionBar(
                isGameOver = uiState.outcome.isOver,
                canReview = uiState.savedGameId != null,
                canHint = uiState.isViewingLive && uiState.isPlayersTurn && !uiState.isBotThinking,
                canStepBack = uiState.viewingPly > 0,
                canStepForward = uiState.viewingPly < uiState.moves.size,
                hintLabel = hintLabel,
                backLabel = "Back",
                onOptions = { showOptionsSheet = true },
                onHint = onHint,
                onBack = onStepBack,
                onForward = onStepForward,
                onNewGame = { showNewGameSheet = true },
                onGameReview = { uiState.savedGameId?.let(onReviewGame) }
            )
        }
    }

    // 6-Toggle Live Coach Settings Sheet with Coach Voice customization
    if (showCoachSettingsSheet) {
        CoachSettingsBottomSheet(
            settings = settings,
            availableEngines = availableEngines,
            activeEngineLabel = activeEngineLabel,
            availableVoices = availableVoices,
            onTestVoice = onTestVoice,
            onSave = onUpdateSettings,
            onDismiss = { showCoachSettingsSheet = false }
        )
    }

    // Game Over Popup Modal with instant Stockfish Quick-Review summary
    if (uiState.outcome.isOver && uiState.showGameOverModal) {
        val headline = when {
            uiState.outcome.winner == null -> "Game Drawn"
            uiState.mode == PlayMode.OTB -> if (uiState.outcome.winner == PieceColor.WHITE) "White Wins!" else "Black Wins!"
            uiState.outcome.winner == uiState.playerColor -> "You Beat ${uiState.bot.name}!"
            else -> "${uiState.bot.name} Won"
        }
        val subtitle = "by " + uiState.outcome.termination.name.lowercase()
            .replace('_', ' ')
            .replaceFirstChar { it.uppercase() }

        GameOverModal(
            headline = headline,
            subtitle = subtitle,
            eloDeltaLabel = uiState.eloDeltaLabel,
            quickReview = uiState.quickReview,
            canOpenReview = uiState.savedGameId != null,
            onSharePgn = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Apex Chess PGN", onExportPgn()))
                Toast.makeText(context, "PGN copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onDismiss = onDismissGameOverModal,
            onOpenGameReview = {
                onDismissGameOverModal()
                uiState.savedGameId?.let(onReviewGame)
            },
            onNewGame = {
                onDismissGameOverModal()
                showNewGameSheet = true
            },
            onRematch = {
                onDismissGameOverModal()
                onRematch()
            }
        )
    }

    // Secondary Controls Modal Bottom Sheet
    if (showOptionsSheet) {
        GameOptionsBottomSheet(
            settings = settings,
            isGameOver = uiState.outcome.isOver,
            canTakeBack = uiState.moves.isNotEmpty(),
            showEvalBar = showVerticalEvalBar || showHorizontalCoachEval,
            onDismiss = { showOptionsSheet = false },
            onFlipBoard = onFlip,
            onTakeBack = onTakeBack,
            onOfferDraw = onDraw,
            onResign = onResign,
            onCopyPgn = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Apex Chess PGN", onExportPgn()))
                Toast.makeText(context, "PGN copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onToggleEvalBar = { enabled ->
                onUpdateSettings { it.copy(showEvalBarInBotGames = enabled) }
                if (enabled) onRefreshEvalBar()
            },
            onUpdateSettings = onUpdateSettings
        )
    }

    // New Game / Elo Switcher Modal Bottom Sheet
    if (showNewGameSheet) {
        NewGameBottomSheet(
            currentMode = uiState.mode,
            currentBotId = uiState.bot.id,
            currentTimeControl = uiState.timeControl,
            onDismiss = { showNewGameSheet = false },
            onStartMatch = onStartNewMatch
        )
    }

    // Full Coach Advice / Hint Dialog (tap any lengthy Coach bubble or Hint card to read full text)
    val fullMsg = expandedCoachMessage
    if (!fullMsg.isNullOrBlank()) {
        Dialog(onDismissRequest = { expandedCoachMessage = null }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF252320),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.SkyGreat.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CoachAvatarIllustration(size = 42.dp)
                        Text(
                            text = "Coach Advice",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = fullMsg,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = ApexColors.TextPrimary
                    )
                    Button(
                        onClick = { expandedCoachMessage = null },
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Got It", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachDualBubbleHeader(
    uiState: PlayUiState,
    onTakeBack: () -> Unit,
    onShowFollowUp: () -> Unit,
    onExpandMessage: (String) -> Unit
) {
    val feedback = uiState.coachFeedback
    val hint = uiState.activeHint
    val topBubbleText = when {
        hint != null -> hint.message
        feedback != null -> feedback.explanation
        else -> "Hello there. Play any move at all, this game is just for practice."
    }
    val bottomBubbleText = uiState.coachReplyComment

    val hasBottomBubble = !bottomBubbleText.isNullOrBlank()
    val hasErrorActions = feedback != null && feedback.classification.isKeyError
    val topScroll = rememberScrollState()
    val bottomScroll = rememberScrollState()

    LaunchedEffect(topBubbleText) { topScroll.scrollTo(0) }
    LaunchedEffect(bottomBubbleText) { bottomScroll.scrollTo(0) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CoachAvatarIllustration(size = 56.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.Bottom)
        ) {
            AnimatedContent(
                targetState = topBubbleText,
                transitionSpec = {
                    (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 5 })
                        .togetherWith(fadeOut(tween(120)))
                },
                modifier = Modifier.weight(1f, fill = false),
                label = "coachTopBubble"
            ) { text ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF5F4F0),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onExpandMessage(text) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val maxTextHeight = when {
                            hasBottomBubble && hasErrorActions -> 46.dp
                            hasBottomBubble -> 66.dp
                            hasErrorActions -> 82.dp
                            else -> 118.dp
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxTextHeight)
                                .verticalScroll(topScroll)
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFF22201D),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (hasErrorActions) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (feedback!!.refutationPvUci.isNotEmpty()) {
                                    TextButton(onClick = onShowFollowUp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp), modifier = Modifier.height(24.dp)) {
                                        Text("Show Follow-Up", style = MaterialTheme.typography.labelSmall, color = ApexColors.CrimsonBlunder, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(onClick = onTakeBack, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp), modifier = Modifier.height(24.dp)) {
                                    Text("Retry Move", style = MaterialTheme.typography.labelSmall, color = ApexColors.EmeraldDeep, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (hasBottomBubble) {
                AnimatedContent(
                    targetState = bottomBubbleText!!,
                    transitionSpec = {
                        (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 })
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "coachBottomBubble"
                ) { reply ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onExpandMessage(reply) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 42.dp)
                                .verticalScroll(bottomScroll)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = reply,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                color = Color(0xFF1F1D1A),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCoachBanner(
    uiState: PlayUiState,
    onTakeBack: () -> Unit,
    onShowFollowUp: () -> Unit
) {
    val feedback = uiState.coachFeedback
    val hint = uiState.activeHint
    val accent = when {
        hint != null -> ApexColors.SkyGreat
        feedback != null -> Color(feedback.classification.colorHex)
        else -> ApexColors.GoldAccent
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ApexColors.Surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.22f)) {
                Text(
                    text = feedback?.classification?.symbol ?: "C",
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        uiState.isCoachEvaluating -> "Coach evaluating..."
                        hint != null -> "Hint · ${hint.level.name.replace('_', ' ')}"
                        feedback != null -> feedback.headline
                        else -> "Coach Ready"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = ApexColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        hint != null -> hint.message
                        feedback != null -> feedback.explanation
                        else -> "Play a move for live tactical feedback or tap Hint."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (feedback?.canRetry == true) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onTakeBack, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, "Retry Move", tint = ApexColors.GoldAccent, modifier = Modifier.size(18.dp))
                    }
                    if (feedback.refutationPvUci.isNotEmpty()) {
                        IconButton(onClick = onShowFollowUp, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.PlayArrow, "Follow-Up", tint = ApexColors.CrimsonBlunder, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactGameOverBanner(
    uiState: PlayUiState,
    onReviewGame: (Long) -> Unit,
    onRematch: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ApexColors.Surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .border(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val winnerText = when (uiState.outcome.winner) {
                    PieceColor.WHITE -> "White Wins (${uiState.outcome.pgnResult})"
                    PieceColor.BLACK -> "Black Wins (${uiState.outcome.pgnResult})"
                    null -> "Draw (${uiState.outcome.pgnResult})"
                }
                Text(winnerText, style = MaterialTheme.typography.labelLarge, color = ApexColors.TextPrimary)
                Text(
                    text = uiState.outcome.termination.name.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary
                )
            }
            if (uiState.savedGameId != null) {
                Button(
                    onClick = { onReviewGame(uiState.savedGameId) },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoGraph, null, tint = Color(0xFF1A240E), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Review", color = Color(0xFF1A240E), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                }
            }
            OutlinedButton(
                onClick = onRematch,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Rematch", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun playerNameForColor(state: PlayUiState, color: PieceColor): String = when {
    state.mode == PlayMode.OTB -> if (color == PieceColor.WHITE) "White" else "Black"
    state.playerColor == color -> "You"
    else -> state.bot.name
}

private fun avatarInitialsForColor(state: PlayUiState, color: PieceColor): String = when {
    state.mode == PlayMode.OTB -> if (color == PieceColor.WHITE) "W" else "B"
    state.playerColor == color -> "ME"
    else -> state.bot.avatarInitials
}

private fun avatarAccentForColor(state: PlayUiState, color: PieceColor): Color = when {
    state.mode == PlayMode.OTB -> if (color == PieceColor.WHITE) ApexColors.EvalBarWhite else ApexColors.TextSecondary
    state.playerColor == color -> ApexColors.EmeraldPrimary
    else -> Color(state.bot.accentHex)
}

private fun eloBadgeForColor(state: PlayUiState, color: PieceColor): String? = when {
    state.mode == PlayMode.OTB -> null
    state.playerColor == color -> null
    else -> if (state.bot.elo >= 3400) "3400+ MAX" else "${state.bot.elo}"
}

private fun materialAdvantageFor(whiteDiff: Int, color: PieceColor): Int =
    if (color == PieceColor.WHITE) whiteDiff else -whiteDiff
