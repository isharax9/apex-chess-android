package com.apexchess.app.ui.screens.review

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.domain.review.GameReviewReport
import com.apexchess.app.domain.review.GameSkillsSummary
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.ui.components.AdvantageEvalGraph
import com.apexchess.app.ui.components.ApexBrandMark
import com.apexchess.app.ui.components.BotPortraitAvatar
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.CompactMoveStrip
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.components.TactileSecondaryButton
import com.apexchess.app.ui.components.UserAvatarView
import com.apexchess.app.ui.components.VerticalEvalBar
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

private enum class ReviewStage { SUMMARY, WALKTHROUGH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameReviewScreen(
    uiState: GameReviewUiState,
    settings: AppSettings,
    userAvatarPath: String = "",
    userInitials: String = "ME",
    onSelectPly: (Int) -> Unit,
    onNextKeyMoment: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onPreviewBestLine: () -> Unit,
    onRunReview: (ReviewSpeed) -> Unit,
    onStartRetryDrill: () -> Unit,
    onExitRetryDrill: () -> Unit,
    onSubmitDrillMove: (ChessMove) -> Unit,
    onRevealDrillSolution: () -> Unit,
    onNextDrill: () -> Unit,
    onFlip: () -> Unit,
    onOpenAnalysis: (gameId: Long, ply: Int) -> Unit = { _, _ -> },
    onNewGame: () -> Unit = {},
    onBack: () -> Unit
) {
    var stage by remember(uiState.game?.id) { mutableStateOf(ReviewStage.SUMMARY) }
    var showExpandedExplain by remember(uiState.selectedPlyIndex) { mutableStateOf(false) }
    var showSkillsSheet by remember { mutableStateOf(false) }

    val report = uiState.report
    val skills = uiState.skillsSummary
    val gameId = uiState.game?.id

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF282623), Color(0xFF1F1D1B))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Unified Top Header Bar: Back | Game Review | 🔍 Analysis Jump | Flip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    when {
                        uiState.retryDrill.active -> onExitRetryDrill()
                        stage == ReviewStage.WALKTHROUGH -> stage = ReviewStage.SUMMARY
                        else -> onBack()
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }

            Text(
                text = if (uiState.retryDrill.active) "Retry Mistakes" else "Game Review",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (gameId != null && report != null) {
                    IconButton(onClick = { onOpenAnalysis(gameId, uiState.selectedPlyIndex) }) {
                        Icon(Icons.Rounded.Search, "Open in Analysis", tint = Color.White)
                    }
                }
                IconButton(onClick = onFlip) {
                    Icon(Icons.Rounded.SwapVert, "Flip Board", tint = ApexColors.TextSecondary)
                }
            }
        }

        // Analyzing Progress State
        if (uiState.isAnalyzing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    accentGlow = ApexColors.EmeraldPrimary
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CoachAvatarIllustration(size = 64.dp)
                        Text("Apex AI is reviewing your game...", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { uiState.progress.fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = ApexColors.EmeraldPrimary,
                            trackColor = ApexColors.SurfaceBright
                        )
                        Text(
                            text = "Move ${uiState.progress.completedPlies} / ${uiState.progress.totalPlies} · ${uiState.progress.currentMoveSan}",
                            style = ApexTextStyles.TabularMove,
                            color = ApexColors.TextSecondary
                        )
                    }
                }
            }
            return@Column
        }

        if (report == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Tactile3DButton(onClick = { onRunReview(uiState.selectedSpeed) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Run Apex AI Game Review", color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
            return@Column
        }

        // Retry Mistakes Interactive Drill Mode (100% preserved!)
        if (uiState.retryDrill.active) {
            RetryMistakesView(
                uiState = uiState,
                settings = settings,
                onSubmitDrillMove = onSubmitDrillMove,
                onRevealDrillSolution = onRevealDrillSolution,
                onNextDrill = onNextDrill,
                onExitRetryDrill = onExitRetryDrill
            )
            return@Column
        }

        // Animated Transition between Stage 1 (Summary Report) and Stage 2 (Guided Walkthrough)
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (targetState == ReviewStage.WALKTHROUGH) it / 4 else -it / 4 } +
                    fadeIn(tween(180)))
                    .togetherWith(fadeOut(tween(140)))
            },
            modifier = Modifier.weight(1f),
            label = "reviewStage"
        ) { currentStage ->
            when (currentStage) {
                ReviewStage.SUMMARY -> {
                    SummaryReportStage(
                        uiState = uiState,
                        report = report,
                        skills = skills,
                        userAvatarPath = userAvatarPath,
                        userInitials = userInitials,
                        onSelectPlyJumpToWalkthrough = { ply ->
                            onSelectPly(ply)
                            stage = ReviewStage.WALKTHROUGH
                        },
                        onStartWalkthrough = {
                            if (uiState.selectedPlyIndex <= 0 && report.plies.isNotEmpty()) {
                                onSelectPly(1)
                            }
                            stage = ReviewStage.WALKTHROUGH
                        },
                        onStartRetryDrill = onStartRetryDrill,
                        onOpenSkillsSheet = { showSkillsSheet = true }
                    )
                }

                ReviewStage.WALKTHROUGH -> {
                    GuidedWalkthroughStage(
                        uiState = uiState,
                        report = report,
                        skills = skills,
                        settings = settings,
                        showExpandedExplain = showExpandedExplain,
                        onToggleExplain = { showExpandedExplain = !showExpandedExplain },
                        onSelectPly = onSelectPly,
                        onPreviewBestLine = onPreviewBestLine,
                        onOpenSkillsSheet = { showSkillsSheet = true },
                        onNewGame = onNewGame
                    )
                }
            }
        }
    }

    if (showSkillsSheet && skills != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSkillsSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF23211E),
            contentColor = ApexColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Star, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(24.dp))
                    Text(
                        text = "Skills Earned (+${skills.totalSkillsEarned})",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                if (skills.categories.isEmpty()) {
                    Text("Complete strong tactical moves, captures, and castling to earn Skills in Game Review!", color = ApexColors.TextSecondary)
                } else {
                    for (cat in skills.categories) {
                        val accent = Color(cat.category.accentHex)
                        DepthCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp, accentGlow = accent) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.category.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(cat.category.description, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "+${cat.count}",
                                        style = ApexTextStyles.TabularStat,
                                        color = accent,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Tactile3DButton(onClick = { showSkillsSheet = false }, modifier = Modifier.fillMaxWidth(), height = 46.dp) {
                    Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * STAGE 1: Post-Game Summary Report (Coach bubble, Advantage Graph, Player Accuracy tiles,
 * Skills +N ★, Move Classification Table, and 3D green Start Review CTA).
 */
@Composable
private fun SummaryReportStage(
    uiState: GameReviewUiState,
    report: GameReviewReport,
    skills: GameSkillsSummary?,
    userAvatarPath: String,
    userInitials: String,
    onSelectPlyJumpToWalkthrough: (Int) -> Unit,
    onStartWalkthrough: () -> Unit,
    onStartRetryDrill: () -> Unit,
    onOpenSkillsSheet: () -> Unit
) {
    val whiteName = uiState.game?.whiteName ?: "White"
    val blackName = uiState.game?.blackName ?: "Black"
    val playerIsBlack = uiState.game?.playerColor == "BLACK"
    val gameBotId = uiState.game?.botId
    val isCoachGame = uiState.game?.mode == "COACH"
    val playerAcc = if (uiState.focusColor == PieceColor.WHITE) report.whiteAccuracy else report.blackAccuracy
    val summaryQuote = when {
        playerAcc >= 92.0 -> "Outstanding precision! You controlled the key moments and converted cleanly."
        playerAcc >= 80.0 -> "Good job grabbing an advantage and playing accurate chess throughout."
        playerAcc >= 65.0 -> "A competitive battle with sharp moments—let's step through the turning points."
        else -> "Great learning game! Walking through your mistakes will sharpen your tactical eye."
    }

    val errorCount = report.plies.count { it.moverColor == uiState.focusColor && it.classification.isKeyError }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Coach Summary Bubble
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoachAvatarIllustration(size = 56.dp)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF5F4F0),
                    shadowElevation = 4.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = summaryQuote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF22201D),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Interactive Advantage Timeline Graph
            AdvantageEvalGraph(
                whiteEpSeries = report.plies.map { it.whiteEpAfter },
                selectedPlyIndex = uiState.selectedPlyIndex,
                classifications = report.plies.map { it.classification },
                onSelectPly = onSelectPlyJumpToWalkthrough,
                modifier = Modifier.height(78.dp)
            )

            // Side-by-Side Players & Large Accuracy % Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(26.dp)) {
                    Text("Players", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                    Text("Accuracy", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                }

                // White Side Tile
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(whiteName, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!playerIsBlack) {
                        UserAvatarView(
                            avatarPath = userAvatarPath,
                            initials = userInitials,
                            size = 56.dp,
                            cornerRadius = 13.dp,
                            borderColor = ApexColors.EmeraldPrimary
                        )
                    } else if (!gameBotId.isNullOrBlank() && !isCoachGame) {
                        BotPortraitAvatar(
                            botId = gameBotId,
                            size = 56.dp,
                            cornerRadius = 13.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE7E6E2))
                                .border(2.dp, ApexColors.EmeraldPrimary, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            ApexBrandMark(modifier = Modifier.size(34.dp))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF3F2EE),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = String.format("%.1f", report.whiteAccuracy),
                            style = ApexTextStyles.TabularStat,
                            fontSize = 20.sp,
                            color = Color(0xFF22201D),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                // Black Side Tile
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(blackName, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (playerIsBlack) {
                        UserAvatarView(
                            avatarPath = userAvatarPath,
                            initials = userInitials,
                            size = 56.dp,
                            cornerRadius = 13.dp,
                            borderColor = ApexColors.EmeraldPrimary
                        )
                    } else if (!gameBotId.isNullOrBlank() && !isCoachGame) {
                        BotPortraitAvatar(
                            botId = gameBotId,
                            size = 56.dp,
                            cornerRadius = 13.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF33302C))
                                .border(1.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CoachAvatarIllustration(size = 46.dp)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF3A3733),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = String.format("%.1f", report.blackAccuracy),
                            style = ApexTextStyles.TabularStat,
                            fontSize = 20.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Skills Earned Row (+N ★)
            if (skills != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSkillsSheet)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Skills", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.75f))
                    Text(
                        text = "+${skills.totalSkillsEarned}",
                        style = ApexTextStyles.TabularStat,
                        color = ApexColors.SkyGreat,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ApexColors.SkyGreat),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            }

            // Aligned Move Classification Table (Best / Excellent / Good / Inaccuracy / Mistake / Miss / Blunder)
            val rows = listOf(
                MoveClassification.BRILLIANT,
                MoveClassification.GREAT,
                MoveClassification.BEST,
                MoveClassification.EXCELLENT,
                MoveClassification.GOOD,
                MoveClassification.INACCURACY,
                MoveClassification.MISTAKE,
                MoveClassification.MISS,
                MoveClassification.BLUNDER
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (cls in rows) {
                    val wCount = report.whiteCounts[cls] ?: 0
                    val bCount = report.blackCounts[cls] ?: 0
                    if ((cls == MoveClassification.BRILLIANT || cls == MoveClassification.GREAT) && wCount == 0 && bCount == 0) {
                        continue
                    }
                    val color = Color(cls.colorHex)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cls.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.TextPrimary,
                            modifier = Modifier.weight(0.95f)
                        )
                        Text(
                            text = "$wCount",
                            style = ApexTextStyles.TabularStat,
                            color = color,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.7f)
                        )
                        Box(modifier = Modifier.weight(0.6f), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(color),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cls.symbol, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text(
                            text = "$bCount",
                            style = ApexTextStyles.TabularStat,
                            color = color,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }

            // Preserved Retry Mistakes Drill Shortcut
            if (errorCount > 0) {
                Spacer(Modifier.height(4.dp))
                TactileSecondaryButton(
                    onClick = onStartRetryDrill,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                ) {
                    Icon(Icons.Rounded.FitnessCenter, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Retry $errorCount Mistake${if (errorCount == 1) "" else "s"}", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Sticky 3D Matte-Green "Start Review" CTA at Bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF1F1D1B).copy(alpha = 0.96f))))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Tactile3DButton(
                onClick = onStartWalkthrough,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp
            ) {
                Text("Start Review", fontSize = 19.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/**
 * STAGE 2: Step-by-Step Guided Walkthrough matching the coaching reference video:
 * Coach speech bubble (classification + Figurine SAN + result/eval pill), interactive board,
 * animated Skill Progress Bar ("Captures 2/5"), move strip, and Explain | Best | Skills | Next/New Game bar.
 */
@Composable
private fun GuidedWalkthroughStage(
    uiState: GameReviewUiState,
    report: GameReviewReport,
    skills: GameSkillsSummary?,
    settings: AppSettings,
    showExpandedExplain: Boolean,
    onToggleExplain: () -> Unit,
    onSelectPly: (Int) -> Unit,
    onPreviewBestLine: () -> Unit,
    onOpenSkillsSheet: () -> Unit,
    onNewGame: () -> Unit
) {
    val ply = uiState.currentPly
    val totalPlies = report.plies.size
    val isLastPly = uiState.selectedPlyIndex >= totalPlies && totalPlies > 0
    val skillMilestone = ply?.let { skills?.plySkillTag?.get(it.plyIndex) }
    val lastMove = ply?.let { p ->
        val before = com.apexchess.app.core.chess.FenCodec.parse(p.fenBefore)
        MoveGenerator.findMoveByUci(before, p.uciMove)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Illustrated Coach Commentary Bubble (full scrollable explanation — never cut off with "...")
            val coachExplainScroll = rememberScrollState()
            LaunchedEffect(ply?.plyIndex, showExpandedExplain) {
                coachExplainScroll.scrollTo(0)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoachAvatarIllustration(size = 54.dp)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF5F4F0),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onToggleExplain() }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (ply != null) {
                            val badgeColor = Color(ply.classification.colorHex)
                            val displaySan = if (settings.useFigurineNotation) SanFormatter.toFigurineSan(ply.sanMove) else ply.sanMove
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(ply.classification.symbol, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text(
                                        text = "$displaySan is ${ply.classification.label.lowercase()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color(0xFF1F1D1A),
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFE5E3DD)
                                ) {
                                    Text(
                                        text = if (isLastPly && !uiState.game?.result.isNullOrBlank()) {
                                            uiState.game!!.result
                                        } else {
                                            ply.scoreAfterForWhite.formatDisplay(isWhiteToMove = true)
                                        },
                                        style = ApexTextStyles.TabularMove,
                                        color = Color(0xFF262421),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(coachExplainScroll)
                            ) {
                                Text(
                                    text = ply.coachExplanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = Color(0xFF262421)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "Starting position — tap Next to walk through the game move by move.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF262421)
                                )
                            }
                        }
                    }
                }
            }

            // Board + Vertical Eval Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerticalEvalBar(
                    score = ply?.scoreAfterForWhite ?: com.apexchess.app.core.engine.EngineScore.EQUAL,
                    wdl = ply?.wdlAfterForWhite,
                    isWhiteToMove = true,
                    flipped = uiState.flipped,
                    modifier = Modifier.height(340.dp)
                )
                ChessBoardCanvas(
                    board = uiState.displayedBoard,
                    flipped = uiState.flipped,
                    interactive = false,
                    palette = settings.boardPalette,
                    showCoordinates = settings.showCoordinates,
                    showLegalMoves = false,
                    showMoveTrails = settings.showMoveTrails,
                    lastMoveFrom = lastMove?.from,
                    lastMoveTo = lastMove?.to,
                    arrows = uiState.activeArrows,
                    badge = uiState.activeBadge,
                    onMoveSelected = {},
                    modifier = Modifier.weight(1f)
                )
            }

            // Animated Skill Progress Meter (e.g. "Captures  2/5") OR Scrollable Move Strip
            if (skillMilestone != null) {
                val targetFrac = skillMilestone.earnedSoFar.toFloat() / skillMilestone.totalInCategory.coerceAtLeast(1)
                val animFrac by animateFloatAsState(
                    targetValue = targetFrac,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
                    label = "skillMeter"
                )
                val accent = Color(skillMilestone.category.accentHex)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = skillMilestone.category.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${skillMilestone.earnedSoFar}/${skillMilestone.totalInCategory}",
                            style = ApexTextStyles.TabularMove,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animFrac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = accent,
                        trackColor = Color(0xFF3A3733)
                    )
                }
            } else {
                CompactMoveStrip(
                    sanMoves = report.plies.map { it.sanMove },
                    selectedPly = uiState.selectedPlyIndex,
                    openingLabel = report.openingName,
                    useFigurineNotation = settings.useFigurineNotation,
                    onSelectPly = onSelectPly
                )
            }
        }

        // Bottom Walkthrough Control Bar: Explain | Best | Skills | [Next / New Game]
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexColors.Surface)
        ) {
            HorizontalDivider(color = ApexColors.Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WalkthroughMiniButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = "Explain",
                    active = showExpandedExplain,
                    onClick = onToggleExplain,
                    modifier = Modifier.weight(0.75f)
                )
                WalkthroughMiniButton(
                    icon = Icons.Rounded.PlayArrow,
                    label = "Best",
                    active = false,
                    onClick = onPreviewBestLine,
                    modifier = Modifier.weight(0.75f)
                )
                WalkthroughMiniButton(
                    icon = Icons.Rounded.Star,
                    label = "Skills",
                    active = false,
                    onClick = onOpenSkillsSheet,
                    modifier = Modifier.weight(0.75f)
                )
                Tactile3DButton(
                    onClick = {
                        if (isLastPly) onNewGame()
                        else onSelectPly((uiState.selectedPlyIndex + 1).coerceAtMost(totalPlies))
                    },
                    height = 48.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1.55f)
                ) {
                    Text(
                        text = if (isLastPly) "New Game" else "Next",
                        fontSize = 17.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showExpandedExplain && ply != null) {
        val displaySan = if (settings.useFigurineNotation) SanFormatter.toFigurineSan(ply.sanMove) else ply.sanMove
        Dialog(onDismissRequest = onToggleExplain) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF252320),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(ply.classification.colorHex).copy(alpha = 0.65f), RoundedCornerShape(18.dp))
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$displaySan is ${ply.classification.label.lowercase()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Eval ${ply.scoreAfterForWhite.formatDisplay(isWhiteToMove = true)}",
                                style = ApexTextStyles.TabularMove,
                                color = Color(ply.classification.colorHex),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = ply.coachExplanation,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = ApexColors.TextPrimary
                    )
                    Tactile3DButton(
                        onClick = onToggleExplain,
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkthroughMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (active) ApexColors.EmeraldPrimary else ApexColors.TextSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@Composable
private fun RetryMistakesView(
    uiState: GameReviewUiState,
    settings: AppSettings,
    onSubmitDrillMove: (ChessMove) -> Unit,
    onRevealDrillSolution: () -> Unit,
    onNextDrill: () -> Unit,
    onExitRetryDrill: () -> Unit
) {
    val drill = uiState.retryDrill
    val target = drill.currentTarget
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DepthCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp, accentGlow = ApexColors.GoldAccent) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Mistake ${drill.currentDrillIdx + 1} / ${drill.targetPlies.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApexColors.GoldAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = drill.attemptMessage ?: "You played ${target?.sanMove ?: "?"}. Find a stronger move!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }

        ChessBoardCanvas(
            board = uiState.displayedBoard,
            flipped = uiState.flipped,
            interactive = !drill.solved,
            palette = settings.boardPalette,
            showCoordinates = settings.showCoordinates,
            showLegalMoves = settings.showLegalMoves,
            hapticsEnabled = settings.hapticsEnabled,
            hapticIntensity = settings.hapticIntensity,
            showMoveTrails = settings.showMoveTrails,
            arrows = uiState.activeArrows,
            onMoveSelected = onSubmitDrillMove,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onRevealDrillSolution, modifier = Modifier.weight(1f)) {
                Text("Show Best")
            }
            Tactile3DButton(
                onClick = {
                    if (drill.currentDrillIdx + 1 < drill.targetPlies.size) onNextDrill() else onExitRetryDrill()
                },
                height = 46.dp,
                modifier = Modifier.weight(1.2f)
            ) {
                Text(
                    text = if (drill.currentDrillIdx + 1 < drill.targetPlies.size) "Next Mistake" else "Finish Drills",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
