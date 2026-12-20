package com.apexchess.app.ui.screens.review

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.domain.review.GameReviewReport
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.ui.components.AdvantageEvalGraph
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.VerticalEvalBar
import com.apexchess.app.ui.theme.ApexColors

@Composable
fun GameReviewScreen(
    uiState: GameReviewUiState,
    settings: AppSettings,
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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Review Board, 1 = Full Report

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ApexColors.TextPrimary)
                }
                Column {
                    Text(
                        text = uiState.game?.let { "${it.whiteName} vs ${it.blackName}" } ?: "Game Review",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    val openingLine = listOfNotNull(uiState.report?.openingEco, uiState.report?.openingName)
                        .joinToString(" · ")
                    if (openingLine.isNotBlank()) {
                        Text(
                            text = openingLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.EmeraldPrimary
                        )
                    }
                }
            }
            Row {
                IconButton(onClick = onFlip) {
                    Icon(Icons.Rounded.SwapVert, "Flip", tint = ApexColors.TextSecondary)
                }
                if (uiState.game != null) {
                    IconButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Apex Chess PGN", uiState.game.pgn))
                        Toast.makeText(context, "PGN copied to clipboard", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Rounded.ContentCopy, "Copy PGN", tint = ApexColors.TextSecondary)
                    }
                }
            }
        }

        // Analyzing Progress Card
        if (uiState.isAnalyzing) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Apex AI is reviewing your game...",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    Text(
                        text = if (uiState.progress.totalPlies > 0) {
                            "Move ${uiState.progress.completedPlies} / ${uiState.progress.totalPlies} ${uiState.progress.currentMoveSan}"
                        } else {
                            "Preparing NNUE MultiPV analysis..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.EmeraldPrimary
                    )
                    LinearProgressIndicator(
                        progress = { uiState.progress.fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = ApexColors.EmeraldPrimary,
                        trackColor = ApexColors.SurfaceBright
                    )
                }
            }
            return@Column
        }

        val report = uiState.report
        if (report == null) {
            Text(
                text = uiState.errorMessage ?: "Loading game review...",
                style = MaterialTheme.typography.bodyMedium,
                color = ApexColors.TextSecondary,
                modifier = Modifier.padding(16.dp)
            )
            return@Column
        }

        // Compact Accuracy Strip + Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AccuracyMiniCard(
                label = uiState.game?.whiteName ?: "White",
                accuracy = report.whiteAccuracy,
                estElo = report.whiteEstimatedElo,
                isWhite = true,
                modifier = Modifier.weight(1f)
            )
            AccuracyMiniCard(
                label = uiState.game?.blackName ?: "Black",
                accuracy = report.blackAccuracy,
                estElo = report.blackEstimatedElo,
                isWhite = false,
                modifier = Modifier.weight(1f)
            )
        }

        // Tabs: Walkthrough Board vs Full Report
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeTab == 0 && !uiState.retryDrill.active,
                onClick = { onExitRetryDrill(); activeTab = 0 },
                label = { Text("Coach Walkthrough") }
            )
            FilterChip(
                selected = activeTab == 1 && !uiState.retryDrill.active,
                onClick = { onExitRetryDrill(); activeTab = 1 },
                label = { Text("Report & Stats") }
            )
            FilterChip(
                selected = uiState.retryDrill.active,
                onClick = { onStartRetryDrill() },
                label = { Text("Retry Mistakes") },
                leadingIcon = { Icon(Icons.Rounded.FitnessCenter, null, Modifier.size(16.dp)) }
            )
        }

        if (uiState.errorMessage != null) {
            Text(
                text = uiState.errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = ApexColors.GoldAccent
            )
        }

        if (activeTab == 1 && !uiState.retryDrill.active) {
            // FULL REPORT VIEW
            AdvantageEvalGraph(
                whiteEpSeries = report.plies.map { it.whiteEpAfter },
                selectedPlyIndex = uiState.selectedPlyIndex,
                classifications = report.plies.map { it.classification },
                onSelectPly = { ply -> onSelectPly(ply); activeTab = 0 },
                modifier = Modifier.height(110.dp)
            )

            ClassificationSummaryCard(
                report = report,
                whiteName = uiState.game?.whiteName ?: "White",
                blackName = uiState.game?.blackName ?: "Black"
            )

            // Re-run at different depth speed
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Re-Analyze Depth Preset",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (speed in ReviewSpeed.entries) {
                            OutlinedButton(
                                onClick = { onRunReview(speed) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${speed.label} (d${speed.depth})", maxLines = 1)
                            }
                        }
                    }
                }
            }
        } else {
            // INTERACTIVE REVIEW BOARD OR RETRY DRILL
            val currentPly = uiState.currentPly
            val whiteScore = currentPly?.scoreAfterForWhite ?: EngineScore.EQUAL
            val lastMove = remember(currentPly, uiState.retryDrill.active) {
                if (uiState.retryDrill.active || currentPly == null) null
                else MoveGenerator.findMoveByUci(FenCodec.parse(currentPly.fenBefore), currentPly.uciMove)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    VerticalEvalBar(
                        score = whiteScore,
                        wdl = currentPly?.wdlAfterForWhite,
                        isWhiteToMove = true, // whiteScore is already White perspective
                        flipped = uiState.flipped,
                        modifier = Modifier.fillMaxHeight()
                    )
                    ChessBoardCanvas(
                        board = uiState.displayedBoard,
                        flipped = uiState.flipped,
                        interactive = uiState.retryDrill.active && !uiState.retryDrill.solved,
                        palette = settings.boardPalette,
                        showCoordinates = settings.showCoordinates,
                        showLegalMoves = settings.showLegalMoves,
                        autoQueen = settings.autoQueen,
                        hapticsEnabled = settings.hapticsEnabled,
                        cornerRadius = 0.dp,
                        lastMoveFrom = lastMove?.from,
                        lastMoveTo = lastMove?.to,
                        arrows = uiState.activeArrows,
                        badge = uiState.activeBadge,
                        onMoveSelected = { move ->
                            if (uiState.retryDrill.active) onSubmitDrillMove(move)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (uiState.retryDrill.active) {
                RetryDrillPanel(
                    drill = uiState.retryDrill,
                    onReveal = onRevealDrillSolution,
                    onNext = onNextDrill,
                    onExit = onExitRetryDrill
                )
            } else {
                // Interactive Eval Graph Scrubber
                AdvantageEvalGraph(
                    whiteEpSeries = report.plies.map { it.whiteEpAfter },
                    selectedPlyIndex = uiState.selectedPlyIndex,
                    classifications = report.plies.map { it.classification },
                    onSelectPly = onSelectPly,
                    modifier = Modifier.height(64.dp)
                )

                // Coach Narration Card for Selected Ply
                val accent = currentPly?.let { Color(it.classification.colorHex) } ?: ApexColors.EmeraldPrimary
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = CircleShape, color = accent.copy(alpha = 0.22f)) {
                                    Text(
                                        text = currentPly?.classification?.symbol ?: "★",
                                        color = accent,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = currentPly?.coachHeadline ?: "Starting Position",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ApexColors.TextPrimary
                                )
                            }
                            if (currentPly != null) {
                                Text(
                                    text = currentPly.scoreAfterForWhite.formatDisplay(isWhiteToMove = true),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        Text(
                            text = currentPly?.coachExplanation
                                ?: "Step through the game or tap Key Moment to inspect turning points.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary
                        )

                        if (currentPly != null && currentPly.bestMoveSan != null && currentPly.bestMoveUci != currentPly.uciMove) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onPreviewBestLine,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Show Best (${currentPly.bestMoveSan})")
                                }
                                OutlinedButton(
                                    onClick = onNextKeyMoment,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.FastForward, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Key Moment")
                                }
                            }
                        }
                    }
                }

                // Playback Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ApexColors.Surface)
                        .border(1.dp, ApexColors.Border, RoundedCornerShape(12.dp))
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectPly(0) }) {
                        Icon(Icons.Rounded.SkipPrevious, "Start", tint = ApexColors.TextPrimary)
                    }
                    IconButton(onClick = { onSelectPly(uiState.selectedPlyIndex - 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateBefore, "Prev", tint = ApexColors.TextPrimary)
                    }
                    IconButton(onClick = onToggleAutoPlay) {
                        Icon(
                            if (uiState.isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            "Auto-Play",
                            tint = ApexColors.EmeraldPrimary
                        )
                    }
                    IconButton(onClick = { onSelectPly(uiState.selectedPlyIndex + 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, "Next", tint = ApexColors.TextPrimary)
                    }
                    IconButton(onClick = { onSelectPly(report.plies.size) }) {
                        Icon(Icons.Rounded.SkipNext, "End", tint = ApexColors.TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccuracyMiniCard(
    label: String,
    accuracy: Double,
    estElo: Int,
    isWhite: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isWhite) ApexColors.EvalBarWhite else ApexColors.EvalBarBlack)
                            .border(1.dp, ApexColors.Border, CircleShape)
                    )
                    Text(label, style = MaterialTheme.typography.labelLarge, color = ApexColors.TextPrimary, maxLines = 1)
                }
                Text("Est. $estElo Elo", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextMuted)
            }
            Text(
                text = String.format("%.1f%%", accuracy),
                style = com.apexchess.app.ui.theme.ApexTextStyles.TabularStat,
                color = if (accuracy >= 80.0) ApexColors.EmeraldPrimary else ApexColors.GoldAccent
            )
        }
    }
}

@Composable
private fun ClassificationSummaryCard(
    report: GameReviewReport,
    whiteName: String,
    blackName: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(whiteName, style = MaterialTheme.typography.labelLarge, color = ApexColors.TextPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("Category", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextMuted, modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
                Text(blackName, style = MaterialTheme.typography.labelLarge, color = ApexColors.TextPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
            for (cat in MoveClassification.entries) {
                val wCount = report.whiteCounts[cat] ?: 0
                val bCount = report.blackCounts[cat] ?: 0
                val cColor = Color(cat.colorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$wCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (wCount > 0) cColor else ApexColors.TextMuted,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.weight(1.4f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(cColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cat.symbol, style = MaterialTheme.typography.labelSmall, color = cColor, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(cat.label, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextPrimary)
                    }
                    Text(
                        text = "$bCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (bCount > 0) cColor else ApexColors.TextMuted,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun RetryDrillPanel(
    drill: RetryDrillState,
    onReveal: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (drill.solved) ApexColors.EmeraldPrimary else ApexColors.GoldAccent,
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Retry Mistake ${drill.currentDrillIdx + 1} of ${drill.targetPlies.size}",
                style = MaterialTheme.typography.titleMedium,
                color = if (drill.solved) ApexColors.EmeraldPrimary else ApexColors.GoldAccent
            )
            Text(
                text = drill.attemptMessage ?: "Play the strongest move directly on the board.",
                style = MaterialTheme.typography.bodyMedium,
                color = ApexColors.TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!drill.solved) {
                    OutlinedButton(onClick = onReveal, modifier = Modifier.weight(1f)) {
                        Text("Show Solution")
                    }
                } else {
                    Button(
                        onClick = onNext,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text(
                            if (drill.currentDrillIdx + 1 >= drill.targetPlies.size) "Finish Drill" else "Next Mistake →",
                            color = Color(0xFF052E16),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(onClick = onExit, modifier = Modifier.weight(0.8f)) {
                    Text("Exit")
                }
            }
        }
    }
}
