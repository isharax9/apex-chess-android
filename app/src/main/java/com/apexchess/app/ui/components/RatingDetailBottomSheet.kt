package com.apexchess.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.data.ProgressionRepository
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.progression.RatingCategory
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

/**
 * Interactive Rating Detail Modal Sheet opened when tapping Rapid, Blitz, Bullet, or Puzzles.
 * Shows live Elo, rank/games count, W/D/L breakdown, Elo progression sparkline, and a direct
 * 3D green CTA to launch a rated match or puzzle session in that category.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatingDetailBottomSheet(
    category: RatingCategory,
    profile: UserProfileEntity,
    allGames: List<GameEntity>,
    onPlayCategory: (RatingCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val puzzleRank = remember(profile.puzzleElo) { ProgressionEngine.puzzleRankFor(profile.puzzleElo) }

    val currentElo = when (category) {
        RatingCategory.RAPID -> profile.rapidElo
        RatingCategory.BLITZ -> profile.blitzElo
        RatingCategory.BULLET -> profile.bulletElo
        RatingCategory.PUZZLES -> profile.puzzleElo
    }

    val accent = when (category) {
        RatingCategory.RAPID -> ApexColors.EmeraldPrimary
        RatingCategory.BLITZ -> ApexColors.GoldAccent
        RatingCategory.BULLET -> Color(0xFFE58F2A)
        RatingCategory.PUZZLES -> Color(puzzleRank.accentHex)
    }

    // Compute live W/D/L and historical Elo trajectory for this category
    val stats = remember(category, allGames, profile) {
        if (category == RatingCategory.PUZZLES) {
            RatingCategoryStats(
                gamesCount = profile.puzzlesSolvedCount,
                wins = profile.puzzlesSolvedCount,
                draws = 0,
                losses = 0,
                eloCurve = listOf((profile.puzzleElo - 40).coerceAtLeast(100), (profile.puzzleElo - 15).coerceAtLeast(100), profile.puzzleElo)
            )
        } else {
            val matching = allGames
                .filter { (it.mode == "BOT" || it.mode == "COACH") && ProgressionRepository.categoryForTimeControlLabel(it.timeControlLabel) == category }
                .sortedBy { it.createdAtEpochMs }

            var wins = 0
            var draws = 0
            var losses = 0
            var simElo = 800
            val curve = mutableListOf(simElo)
            matching.forEachIndexed { idx, g ->
                val isBlack = g.playerColor == "BLACK"
                val oppElo = if (isBlack) g.whiteElo else g.blackElo
                val won = (g.result == "1-0" && !isBlack) || (g.result == "0-1" && isBlack)
                val draw = g.result == "1/2-1/2"
                when {
                    won -> wins++
                    draw -> draws++
                    else -> losses++
                }
                val score = when {
                    won -> 1.0
                    draw -> 0.5
                    else -> 0.0
                }
                simElo = ProgressionEngine.calculateNewElo(simElo, oppElo, score, idx)
                curve.add(simElo)
            }
            if (curve.last() != currentElo) curve.add(currentElo)
            RatingCategoryStats(
                gamesCount = maxOf(matching.size, when (category) {
                    RatingCategory.RAPID -> profile.rapidGames
                    RatingCategory.BLITZ -> profile.blitzGames
                    RatingCategory.BULLET -> profile.bulletGames
                    RatingCategory.PUZZLES -> profile.puzzlesSolvedCount
                }),
                wins = wins,
                draws = draws,
                losses = losses,
                eloCurve = curve.takeLast(14)
            )
        }
    }

    val ctaLabel = when (category) {
        RatingCategory.RAPID -> "Play Rated Rapid (10 min)"
        RatingCategory.BLITZ -> "Play Rated Blitz (3 | 2)"
        RatingCategory.BULLET -> "Play Rated Bullet (2 | 1)"
        RatingCategory.PUZZLES -> "Solve Rated Puzzles"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF23211E),
        contentColor = ApexColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DepthCard(
                    modifier = Modifier.size(64.dp),
                    cornerRadius = 16.dp,
                    accentGlow = accent
                ) {
                    Box(Modifier.align(Alignment.Center)) {
                        when (category) {
                            RatingCategory.RAPID -> RapidStopwatchIllustration(size = 44.dp)
                            RatingCategory.BLITZ -> BlitzLightningIllustration(size = 44.dp)
                            RatingCategory.BULLET -> BulletShellIllustration(size = 44.dp)
                            RatingCategory.PUZZLES -> PuzzleRankEmblemIllustration(accentColor = accent, size = 44.dp)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${category.label} Rating",
                        style = MaterialTheme.typography.titleLarge,
                        color = ApexColors.TextPrimary
                    )
                    Text(
                        text = if (category == RatingCategory.PUZZLES) {
                            "${puzzleRank.label} Rank · ${profile.puzzlesSolvedCount} solved"
                        } else if (stats.gamesCount == 0) {
                            "Unrated yet — finish a match to calibrate"
                        } else {
                            "${stats.gamesCount} rated game${if (stats.gamesCount == 1) "" else "s"} played"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.18f),
                    modifier = Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "$currentElo",
                        style = ApexTextStyles.TabularStat,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Sparkline Rating Trend Card
            DepthCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rating Progression", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                        val peak = stats.eloCurve.maxOrNull() ?: currentElo
                        Text("Peak $peak", style = ApexTextStyles.TabularMove, color = accent, fontWeight = FontWeight.Bold)
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                    ) {
                        val pts = stats.eloCurve
                        val minV = ((pts.minOrNull() ?: currentElo) - 30).toFloat()
                        val maxV = ((pts.maxOrNull() ?: currentElo) + 30).toFloat()
                        val span = (maxV - minV).coerceAtLeast(60f)

                        // Subtle horizontal guide lines
                        for (i in 0..2) {
                            val y = size.height * (0.18f + i * 0.32f)
                            drawLine(
                                color = Color.White.copy(alpha = 0.06f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.2f
                            )
                        }

                        if (pts.size >= 2) {
                            val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
                            val linePath = Path()
                            val fillPath = Path()
                            pts.forEachIndexed { idx, value ->
                                val x = idx * stepX
                                val y = size.height - ((value - minV) / span) * (size.height * 0.78f) - size.height * 0.11f
                                if (idx == 0) {
                                    linePath.moveTo(x, y)
                                    fillPath.moveTo(x, size.height)
                                    fillPath.lineTo(x, y)
                                } else {
                                    linePath.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                            }
                            fillPath.lineTo(size.width, size.height)
                            fillPath.close()

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent)
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = accent,
                                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            // Highlight latest point
                            val lastY = size.height - ((pts.last() - minV) / span) * (size.height * 0.78f) - size.height * 0.11f
                            drawCircle(color = accent, radius = 9f, center = Offset(size.width - 2f, lastY))
                            drawCircle(color = Color.White, radius = 4f, center = Offset(size.width - 2f, lastY))
                        }
                    }
                }
            }

            // W/D/L Summary Row (for game categories)
            if (category != RatingCategory.PUZZLES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniRecordBox("Wins", "${stats.wins}", ApexColors.EmeraldPrimary, Modifier.weight(1f))
                    MiniRecordBox("Draws", "${stats.draws}", ApexColors.TextSecondary, Modifier.weight(1f))
                    MiniRecordBox("Losses", "${stats.losses}", ApexColors.CrimsonBlunder, Modifier.weight(1f))
                }
            }

            // Prominent 3D Green CTA to Play Immediately
            Tactile3DButton(
                onClick = {
                    onDismiss()
                    onPlayCategory(category)
                },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

private data class RatingCategoryStats(
    val gamesCount: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val eloCurve: List<Int>
)

@Composable
private fun MiniRecordBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    DepthCard(modifier = modifier, cornerRadius = 12.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, style = ApexTextStyles.TabularStat, color = color, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
        }
    }
}
