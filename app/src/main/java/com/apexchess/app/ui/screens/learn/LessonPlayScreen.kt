package com.apexchess.app.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.domain.lessons.ChessLesson
import com.apexchess.app.domain.lessons.LessonCatalog
import com.apexchess.app.ui.audio.ChessSound
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.EvalBarQuickGuideSheet
import com.apexchess.app.ui.components.HorizontalEvalBar
import com.apexchess.app.ui.theme.ApexColors
import kotlinx.coroutines.launch

/**
 * Interactive Guided Lesson Runner with Coach explanations, hint arrows, and step progression.
 */
@Composable
fun LessonPlayScreen(
    app: ApexChessApplication,
    lesson: ChessLesson,
    settings: AppSettings,
    onCompleted: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose { app.coachVoiceSpeaker.stop() }
    }

    var stepIndex by remember(lesson.id) { mutableIntStateOf(0) }
    val step = lesson.steps[stepIndex.coerceIn(0, lesson.steps.lastIndex)]

    var board by remember(lesson.id, stepIndex) { mutableStateOf(FenCodec.parse(step.fen)) }
    var lastMove by remember(lesson.id, stepIndex) { mutableStateOf<ChessMove?>(null) }
    var stepSolved by remember(lesson.id, stepIndex) { mutableStateOf(false) }
    var showHint by remember(lesson.id, stepIndex) { mutableStateOf(false) }
    var statusMessage by remember(lesson.id, stepIndex) { mutableStateOf(step.coachMessage) }
    var showEvalGuide by remember { mutableStateOf(false) }

    LaunchedEffect(lesson.id, stepIndex, settings.coachVoiceEnabled) {
        if (settings.coachVoiceEnabled) {
            app.coachVoiceSpeaker.speak(step.coachMessage, enabled = true)
        }
    }

    val progressFrac = (stepIndex + if (stepSolved) 1 else 0).toFloat() / lesson.steps.size.coerceAtLeast(1)

    fun onUserMove(move: ChessMove) {
        if (stepSolved) return
        val matched = step.acceptedMovesUci.any { it.equals(move.toUci(), ignoreCase = true) }
        if (matched) {
            val boardBefore = board
            val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
            val boardAfter = MoveGenerator.applyMove(boardBefore, move)
            board = boardAfter
            lastMove = move
            stepSolved = true
            showHint = false
            statusMessage = step.successMessage
            app.soundPlayer.playMove(
                pieceType = movingPiece,
                move = move,
                isCheck = MoveGenerator.isInCheck(boardAfter),
                isGameOver = false,
                soundEnabled = settings.soundEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                hapticIntensity = settings.hapticIntensity
            )
            if (settings.coachVoiceEnabled) {
                app.coachVoiceSpeaker.speak(step.successMessage, enabled = true)
            }
        } else {
            app.soundPlayer.play(
                sound = ChessSound.ILLEGAL,
                soundEnabled = settings.soundEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                hapticIntensity = settings.hapticIntensity
            )
            statusMessage = "Not quite that move! Re-read the Coach tip or tap Hint to see the arrow."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
    ) {
        // Header + Lesson Progress
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ApexColors.TextSecondary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                Text(
                    text = "Step ${stepIndex + 1} of ${lesson.steps.size} · ${step.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary
                )
            }
            if (step.evalScoreBefore != null) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = ApexColors.SkyGreat.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ApexColors.SkyGreat.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { showEvalGuide = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, "Quick Visual Guide", tint = ApexColors.SkyGreat, modifier = Modifier.size(15.dp))
                        Text("Guide", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { progressFrac },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = ApexColors.EmeraldPrimary,
            trackColor = ApexColors.SurfaceBright
        )

        Spacer(Modifier.height(8.dp))

        // Live animated Eval Bar for Eval Bar tutorial steps (fixed height = 0px board shift)
        val liveEvalScore = if (stepSolved) (step.evalScoreAfter ?: step.evalScoreBefore) else step.evalScoreBefore
        if (liveEvalScore != null) {
            HorizontalEvalBar(
                score = liveEvalScore,
                wdl = null,
                isWhiteToMove = true,
                resultOverride = if (stepSolved && liveEvalScore.isMate) "1-0" else null,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        // Fixed-height scrollable Coach Explanation Card (full text readable, 0px board shift)
        val msgScroll = rememberScrollState()
        LaunchedEffect(statusMessage) { msgScroll.scrollTo(0) }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ApexColors.Surface,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 12.dp)
                .border(
                    1.dp,
                    if (stepSolved) ApexColors.EmeraldPrimary else ApexColors.SkyGreat.copy(alpha = 0.55f),
                    RoundedCornerShape(12.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(msgScroll)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexColors.TextPrimary
                )
            }
        }

        // Centered Board
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val side = min(maxWidth, maxHeight)
            ChessBoardCanvas(
                board = board,
                flipped = board.sideToMove == PieceColor.BLACK && !stepSolved,
                interactive = !stepSolved,
                palette = settings.boardPalette,
                showCoordinates = settings.showCoordinates,
                showLegalMoves = settings.showLegalMoves,
                autoQueen = false,
                hapticsEnabled = settings.hapticsEnabled,
                hapticIntensity = settings.hapticIntensity,
                showMoveTrails = settings.showMoveTrails,
                cornerRadius = 0.dp,
                lastMoveFrom = lastMove?.from,
                lastMoveTo = lastMove?.to,
                arrows = if (showHint) listOfNotNull(step.hintArrow) else emptyList(),
                onMoveSelected = ::onUserMove,
                modifier = Modifier.size(side)
            )
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexColors.Surface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!stepSolved) {
                if (step.evalScoreBefore != null) {
                    OutlinedButton(
                        onClick = { showEvalGuide = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Quick Guide")
                    }
                    OutlinedButton(
                        onClick = { showHint = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Lightbulb, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hint Arrow")
                    }
                } else {
                    OutlinedButton(
                        onClick = { showHint = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Lightbulb, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Show Hint Arrow")
                    }
                }
            } else {
                val isLastStep = stepIndex + 1 >= lesson.steps.size
                Button(
                    onClick = {
                        if (!isLastStep) {
                            stepIndex += 1
                        } else {
                            scope.launch {
                                app.progressionRepository.recordLessonCompleted(
                                    lessonId = lesson.id,
                                    totalSteps = lesson.steps.size,
                                    totalCatalogLessons = LessonCatalog.allLessons.size
                                )
                                onCompleted()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isLastStep) "Complete Lesson ✓" else "Next Step →",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showEvalGuide) {
        EvalBarQuickGuideSheet(
            onStartInteractiveLesson = null,
            onDismiss = { showEvalGuide = false }
        )
    }
}
