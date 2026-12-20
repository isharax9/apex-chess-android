package com.apexchess.app.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.core.chess.Piece
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.domain.lessons.ChessLesson
import com.apexchess.app.domain.lessons.LessonCatalog
import com.apexchess.app.domain.lessons.LessonTrack
import com.apexchess.app.ui.components.ChessPieceRenderer.drawPiece
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.EvalBarQuickGuideSheet
import com.apexchess.app.ui.components.HorizontalEvalBar
import com.apexchess.app.ui.components.LearnCapIllustration
import com.apexchess.app.ui.components.LiquidGlassCtaBackdrop
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.theme.ApexColors
import kotlin.math.sin

/**
 * Interactive stepping-stone Learn path with Apple Liquid Glass header & footer,
 * illustrated Coach bubble, isometric 3D diamond chess tiles, and tactile green CTA.
 */
@Composable
fun LearnPathScreen(
    completedLessonIds: Set<String>,
    onStartLesson: (String) -> Unit
) {
    var selectedTrack by remember { mutableStateOf<LessonTrack?>(null) }
    var showEvalBarGuideSheet by remember { mutableStateOf(false) }
    val lessons = remember(selectedTrack) {
        if (selectedTrack == null) LessonCatalog.allLessons
        else LessonCatalog.allLessons.filter { it.track == selectedTrack }
    }
    val nextLesson = remember(completedLessonIds) {
        LessonCatalog.nextUncompleted(completedLessonIds)
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF212620), Color(0xFF191D18), Color(0xFF151814)))
            )
    ) {
        // Scrollable Diamond Lesson Path
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarTop + 114.dp,
                bottom = navBarBottom + 186.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Illustrated Coach Tip Banner
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoachAvatarIllustration(size = 54.dp)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF3F2EE),
                        shadowElevation = 6.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Up next: ${nextLesson.title} — ${nextLesson.subtitle}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF22201D),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Featured "How the Eval Bar Works" Card (Hands-On Lesson + Quick Visual Guide Sheet)
            item {
                val evalCompleted = LessonCatalog.EVAL_BAR_LESSON_ID in completedLessonIds
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = ApexColors.SkyGreat,
                    highlightedBorder = ApexColors.SkyGreat.copy(alpha = 0.50f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.SkyGreat.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Equalizer, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(21.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "How the Eval Bar Works",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (evalCompleted) ApexColors.EmeraldPrimary.copy(alpha = 0.22f) else ApexColors.SkyGreat.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = if (evalCompleted) "DONE" else "GUIDE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (evalCompleted) ApexColors.EmeraldPrimary else ApexColors.SkyGreat,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Learn +1.0, -3.0 & M2 in plain English—interactive practice + visual cheat sheet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        // Live sample bar preview
                        HorizontalEvalBar(
                            score = EngineScore(isMate = false, value = 240),
                            wdl = null,
                            isWhiteToMove = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ApexColors.EmeraldPrimary.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onStartLesson(LessonCatalog.EVAL_BAR_LESSON_ID) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hands-On Lesson", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ApexColors.SkyGreat.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ApexColors.SkyGreat.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showEvalBarGuideSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Quick Guide", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(lessons, key = { _, l -> l.id }) { idx, lesson ->
                val completed = lesson.id in completedLessonIds
                val isNext = lesson.id == nextLesson.id
                val wave = (sin(idx * 1.1) * 0.26).toFloat()
                LessonStepTileRow(
                    lesson = lesson,
                    waveFraction = wave,
                    completed = completed,
                    isNext = isNext,
                    hasNext = idx < lessons.lastIndex,
                    nextWaveFraction = (sin((idx + 1) * 1.1) * 0.26).toFloat(),
                    onClick = { onStartLesson(lesson.id) }
                )
            }
        }

        // Upper Apple Liquid Glass Header
        LiquidGlassTopBar(
            modifier = Modifier.align(Alignment.TopCenter),
            tintColor = Color(0xFF1E221D)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LearnCapIllustration(size = 28.dp)
                        Text("Learn", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ApexColors.EmeraldPrimary.copy(alpha = 0.22f),
                        modifier = Modifier.border(0.8.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = "${completedLessonIds.size} / ${LessonCatalog.allLessons.size} Complete",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.EmeraldPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTrack == null,
                        onClick = { selectedTrack = null },
                        label = { Text("All Tracks") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.26f),
                            selectedLabelColor = Color.White
                        )
                    )
                    for (track in LessonTrack.entries) {
                        FilterChip(
                            selected = selectedTrack == track,
                            onClick = { selectedTrack = if (selectedTrack == track) null else track },
                            label = { Text(track.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.26f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Bottom Liquid Glass CTA Backdrop + 3D Extruded "Next Lesson" Button
        LiquidGlassCtaBackdrop(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 72.dp),
            tintColor = Color(0xFF191D18)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = nextLesson.track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Tactile3DButton(
                    onClick = { onStartLesson(nextLesson.id) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp
                ) {
                    Text(
                        text = "Next Lesson",
                        fontSize = 18.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showEvalBarGuideSheet) {
        EvalBarQuickGuideSheet(
            onStartInteractiveLesson = { onStartLesson(LessonCatalog.EVAL_BAR_LESSON_ID) },
            onDismiss = { showEvalBarGuideSheet = false }
        )
    }
}

@Composable
private fun LessonStepTileRow(
    lesson: ChessLesson,
    waveFraction: Float,
    completed: Boolean,
    isNext: Boolean,
    hasNext: Boolean,
    nextWaveFraction: Float,
    onClick: () -> Unit
) {
    val topColor = when {
        isNext -> Color(0xFF9EE058)
        completed -> Color(0xFF5D7F41)
        else -> Color(0xFF3E4A3A)
    }
    val bottomColor = when {
        isNext -> Color(0xFF72A739)
        completed -> Color(0xFF425C2D)
        else -> Color(0xFF2A3327)
    }
    val shadowColor = when {
        isNext -> Color(0xFF496F21)
        completed -> Color(0xFF28381B)
        else -> Color(0xFF181E16)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
    ) {
        if (hasNext) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sx = size.width * (0.34f + waveFraction * 0.45f)
                val ex = size.width * (0.34f + nextWaveFraction * 0.45f)
                drawLine(
                    color = Color(0x6656674D),
                    start = Offset(sx, size.height * 0.56f),
                    end = Offset(ex, size.height * 1.15f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(start = ((waveFraction + 0.28f) * 62).coerceAtLeast(4f).dp)
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3D Isometric Diamond Stepping Stone + Vector Chess Piece
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Ambient glow for active Next tile
                    if (isNext) {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFF8EC54E).copy(alpha = 0.42f), Color.Transparent)),
                            radius = size.width * 0.56f,
                            center = Offset(cx, cy)
                        )
                    }

                    // 3D Extruded diamond underside shadow
                    val ledgeDiamond = Path().apply {
                        moveTo(cx, 12f)
                        lineTo(size.width - 4f, cy + 7f)
                        lineTo(cx, size.height - 2f)
                        lineTo(4f, cy + 7f)
                        close()
                    }
                    drawPath(ledgeDiamond, color = shadowColor)

                    // Top glossy diamond face
                    val topDiamond = Path().apply {
                        moveTo(cx, 6f)
                        lineTo(size.width - 4f, cy)
                        lineTo(cx, size.height - 8f)
                        lineTo(4f, cy)
                        close()
                    }
                    drawPath(topDiamond, brush = Brush.verticalGradient(listOf(topColor, bottomColor)))
                    drawPath(
                        topDiamond,
                        color = if (isNext) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                        style = Stroke(width = if (isNext) 3.5f else 1.8f)
                    )

                    drawPiece(
                        piece = Piece(lesson.iconPiece, PieceColor.WHITE),
                        topLeft = Offset(size.width * 0.20f, size.height * 0.14f),
                        sizePx = size.width * 0.60f
                    )
                }

                if (completed) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ApexColors.EmeraldPrimary)
                            .border(1.5.dp, Color.White, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, "Done", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                } else if (isNext) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF22201D),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            DepthCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 12.dp,
                accentGlow = if (isNext) ApexColors.EmeraldPrimary else null,
                highlightedBorder = if (isNext) ApexColors.EmeraldPrimary else null
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = "${lesson.number}. ${lesson.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lesson.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextSecondary
                    )
                }
            }
        }
    }
}
