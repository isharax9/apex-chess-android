package com.apexchess.app.ui.screens.learn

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.chess.Piece
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.domain.lessons.ChessLesson
import com.apexchess.app.domain.lessons.LessonCatalog
import com.apexchess.app.domain.lessons.LessonTrack
import com.apexchess.app.ui.components.ChessPieceRenderer.drawPiece
import com.apexchess.app.ui.theme.ApexColors
import kotlin.math.sin

/**
 * Interactive stepping-stone Learn path with diamond chess tiles, piece vectors,
 * glowing Next indicator, track filter, and sticky green Next Lesson CTA.
 */
@Composable
fun LearnPathScreen(
    completedLessonIds: Set<String>,
    onStartLesson: (String) -> Unit
) {
    var selectedTrack by remember { mutableStateOf<LessonTrack?>(null) }
    val lessons = remember(selectedTrack) {
        if (selectedTrack == null) LessonCatalog.allLessons
        else LessonCatalog.allLessons.filter { it.track == selectedTrack }
    }
    val nextLesson = remember(completedLessonIds) {
        LessonCatalog.nextUncompleted(completedLessonIds)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E221D))
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexColors.Surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.School, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(24.dp))
                    Text("Learn", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ApexColors.EmeraldPrimary.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "${completedLessonIds.size} / ${LessonCatalog.allLessons.size} Complete",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                        selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = ApexColors.EmeraldPrimary
                    )
                )
                for (track in LessonTrack.entries) {
                    FilterChip(
                        selected = selectedTrack == track,
                        onClick = { selectedTrack = if (selectedTrack == track) null else track },
                        label = { Text(track.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = ApexColors.EmeraldPrimary
                        )
                    )
                }
            }
        }

        // Coach Speech Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ApexColors.Surface)
                    .border(1.5.dp, ApexColors.SkyGreat, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("SF", style = MaterialTheme.typography.labelLarge, color = ApexColors.SkyGreat, fontWeight = FontWeight.ExtraBold)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ApexColors.EvalBarWhite,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Up next: ${nextLesson.title} — ${nextLesson.subtitle}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF262421),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Diamond Stepping-Stone Path
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(lessons, key = { _, l -> l.id }) { idx, lesson ->
                val completed = lesson.id in completedLessonIds
                val isNext = lesson.id == nextLesson.id
                val wave = (sin(idx * 1.1) * 0.28).toFloat()
                LessonStepTileRow(
                    lesson = lesson,
                    waveFraction = wave,
                    completed = completed,
                    isNext = isNext,
                    hasNext = idx < lessons.lastIndex,
                    nextWaveFraction = (sin((idx + 1) * 1.1) * 0.28).toFloat(),
                    onClick = { onStartLesson(lesson.id) }
                )
            }
        }

        // Sticky Footer: Track Subtitle + Prominent Matte Green "Next Lesson" CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexColors.Surface)
                .border(1.dp, ApexColors.Border)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = nextLesson.track.title,
                style = MaterialTheme.typography.titleMedium,
                color = ApexColors.TextPrimary
            )
            Button(
                onClick = { onStartLesson(nextLesson.id) },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Next Lesson: ${nextLesson.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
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
    val tileFill = when {
        isNext -> ApexColors.EmeraldPrimary
        completed -> Color(0xFF4B6435)
        else -> Color(0xFF333930)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        if (hasNext) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sx = size.width * (0.36f + waveFraction * 0.5f)
                val ex = size.width * (0.36f + nextWaveFraction * 0.5f)
                drawLine(
                    color = Color(0x664E5B47),
                    start = Offset(sx, size.height * 0.55f),
                    end = Offset(ex, size.height * 1.12f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(start = ((waveFraction + 0.30f) * 70).coerceAtLeast(4f).dp)
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Isometric Diamond Stepping Stone + Vector Chess Piece
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val diamond = Path().apply {
                        moveTo(cx, 4f)
                        lineTo(size.width - 4f, cy)
                        lineTo(cx, size.height - 4f)
                        lineTo(4f, cy)
                        close()
                    }
                    drawPath(diamond, color = tileFill)
                    if (isNext) {
                        drawPath(diamond, color = Color(0xFFBBF7D0), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
                    }
                    drawPiece(
                        piece = Piece(lesson.iconPiece, PieceColor.WHITE),
                        topLeft = Offset(size.width * 0.18f, size.height * 0.14f),
                        sizePx = size.width * 0.64f
                    )
                }
                if (completed) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ApexColors.EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, "Done", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                } else if (isNext) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ApexColors.EvalBarWhite,
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF262421),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ApexColors.Surface.copy(alpha = 0.92f),
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = if (isNext) 1.5.dp else 1.dp,
                        color = if (isNext) ApexColors.EmeraldPrimary else ApexColors.Border,
                        shape = RoundedCornerShape(10.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = "${lesson.number}. ${lesson.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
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
