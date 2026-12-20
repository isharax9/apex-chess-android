package com.apexchess.app.ui.screens.puzzles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.puzzles.ChessPuzzle
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.DailyPuzzleCalendarIllustration
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassCtaBackdrop
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.PuzzleRankEmblemIllustration
import com.apexchess.app.ui.components.StreakFlameIllustration
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles
import kotlin.math.sin

/**
 * Visual winding tactical Puzzles progression path with Apple Liquid Glass top/bottom chrome,
 * illustrated Coach speech bubble, Daily Puzzle hero card, 3D beveled stepping stones,
 * and auto-mined "My Mistakes" puzzles from reviewed games.
 */
@Composable
fun PuzzlesPathScreen(
    profile: UserProfileEntity,
    curatedPuzzles: List<ChessPuzzle>,
    dailyPuzzle: ChessPuzzle?,
    personalPuzzles: List<ChessPuzzle>,
    solvedIds: Set<String>,
    onLaunchPuzzle: (mode: String, puzzleId: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Rated Path, 1 = My Mistakes
    val rank = remember(profile.puzzleElo) { ProgressionEngine.puzzleRankFor(profile.puzzleElo) }
    val nextPuzzle = remember(curatedPuzzles, solvedIds) {
        curatedPuzzles.firstOrNull { it.id !in solvedIds } ?: curatedPuzzles.firstOrNull()
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF284126), Color(0xFF1E321D), Color(0xFF172517))
                )
            )
    ) {
        // Subtle diagonal checkered woodland chessboard texture behind path
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tile = 56.dp.toPx()
            val cols = (size.width / tile).toInt() + 2
            val rows = (size.height / tile).toInt() + 2
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.028f),
                            topLeft = Offset(c * tile, r * tile),
                            size = androidx.compose.ui.geometry.Size(tile, tile)
                        )
                    }
                }
            }
        }

        // Scrollable Content flowing cleanly under Liquid Glass Top Bar & Bottom CTA
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarTop + 112.dp,
                bottom = navBarBottom + 206.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Coach Illustrated Speech Card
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
                            text = if (selectedTab == 0) {
                                "Solving puzzles daily sharpens tactical vision and calculation!"
                            } else {
                                "Practice exact positions where you missed a tactic in your own reviewed games."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF22201D),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Daily Puzzle Depth Card
            if (dailyPuzzle != null && selectedTab == 0) {
                item {
                    val dailySolved = dailyPuzzle.id in solvedIds
                    DepthCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp),
                        cornerRadius = 14.dp,
                        accentGlow = ApexColors.GoldAccent,
                        highlightedBorder = ApexColors.GoldAccent.copy(alpha = 0.55f),
                        onClick = { onLaunchPuzzle("DAILY", dailyPuzzle.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                DailyPuzzleCalendarIllustration(size = 46.dp)
                                Column {
                                    Text("Daily Puzzle", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${dailyPuzzle.title} · ${dailyPuzzle.rating} Elo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApexColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (dailySolved) ApexColors.EmeraldPrimary else ApexColors.GoldAccent
                            ) {
                                Text(
                                    text = if (dailySolved) "Solved ✓" else "Solve",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF1A240E),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Winding Puzzle Stepping Stones OR My Mistakes Cards
            if (selectedTab == 0) {
                itemsIndexed(curatedPuzzles, key = { _, p -> p.id }) { idx, puzzle ->
                    val isSolved = puzzle.id in solvedIds
                    val isCurrent = puzzle.id == nextPuzzle?.id
                    val waveFraction = (sin(idx * 0.85) * 0.32).toFloat()
                    WindingPuzzleNodeRow(
                        puzzle = puzzle,
                        waveFraction = waveFraction,
                        isSolved = isSolved,
                        isCurrent = isCurrent,
                        hasNext = idx < curatedPuzzles.lastIndex,
                        nextWaveFraction = (sin((idx + 1) * 0.85) * 0.32).toFloat(),
                        onClick = { onLaunchPuzzle("CURATED", puzzle.id) }
                    )
                }
            } else if (personalPuzzles.isEmpty()) {
                item {
                    DepthCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        cornerRadius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No Personal Mistake Puzzles Yet", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Run Game Review on any finished or imported game and your Mistakes, Misses, and Blunders will automatically appear here as custom puzzles!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ApexColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(personalPuzzles, key = { _, p -> p.id }) { _, p ->
                    val solved = p.id in solvedIds
                    DepthCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        highlightedBorder = if (solved) ApexColors.EmeraldPrimary else null,
                        onClick = { onLaunchPuzzle("PERSONAL", p.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    text = p.hintText ?: "Find Apex AI's best move in your game!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = if (solved) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (solved) ApexColors.EmeraldPrimary else ApexColors.GoldAccent
                            )
                        }
                    }
                }
            }
        }

        // Upper Apple Liquid Glass Header
        LiquidGlassTopBar(
            modifier = Modifier.align(Alignment.TopCenter),
            tintColor = Color(0xFF1D2C1B)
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
                        PuzzleRankEmblemIllustration(accentColor = Color(rank.accentHex), size = 28.dp)
                        Text("Puzzles", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(rank.accentHex).copy(alpha = 0.22f),
                        modifier = Modifier.border(0.8.dp, Color(rank.accentHex).copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = "${rank.label} · ${profile.puzzleElo}",
                            style = ApexTextStyles.TabularMove,
                            color = Color(rank.accentHex),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Rated Path (${solvedIds.count { it.startsWith("puz_") }}/${curatedPuzzles.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.26f),
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("My Mistakes (${personalPuzzles.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexColors.GoldAccent.copy(alpha = 0.26f),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Bottom Translucent Glass Rank Progress + 3D Extruded "Solve Puzzles" CTA
        LiquidGlassCtaBackdrop(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 72.dp),
            tintColor = Color(0xFF192618)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("${profile.puzzleElo}", style = ApexTextStyles.TabularStat, fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            StreakFlameIllustration(active = profile.currentStreakDays > 0, size = 20.dp)
                            Text("${profile.currentStreakDays}", style = ApexTextStyles.TabularMove, color = ApexColors.GoldAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "${rank.label} (${(rank.progressFraction(profile.puzzleElo) * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(rank.accentHex),
                        fontWeight = FontWeight.Bold
                    )
                }

                LinearProgressIndicator(
                    progress = { rank.progressFraction(profile.puzzleElo) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = ApexColors.GoldAccent,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )

                Tactile3DButton(
                    onClick = {
                        val target = if (selectedTab == 1 && personalPuzzles.isNotEmpty()) {
                            "PERSONAL" to (personalPuzzles.firstOrNull { it.id !in solvedIds } ?: personalPuzzles.first()).id
                        } else if (nextPuzzle != null) {
                            "CURATED" to nextPuzzle.id
                        } else null
                        if (target != null) onLaunchPuzzle(target.first, target.second)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp
                ) {
                    Text(
                        text = if (selectedTab == 1) "Practice My Mistakes" else "Solve Puzzles",
                        fontSize = 18.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WindingPuzzleNodeRow(
    puzzle: ChessPuzzle,
    waveFraction: Float,
    isSolved: Boolean,
    isCurrent: Boolean,
    hasNext: Boolean,
    nextWaveFraction: Float,
    onClick: () -> Unit
) {
    val topColor = when {
        isSolved -> Color(0xFF94CB53)
        isCurrent -> Color(0xFFF6C652)
        else -> Color(0xFFCFA774) // Warm carved wood stump top
    }
    val bottomColor = when {
        isSolved -> Color(0xFF6B9E35)
        isCurrent -> Color(0xFFD98B17)
        else -> Color(0xFF9C764A)
    }
    val ledgeColor = when {
        isSolved -> Color(0xFF43651F)
        isCurrent -> Color(0xFF8E5507)
        else -> Color(0xFF5A3F23)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
    ) {
        if (hasNext) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startX = size.width * (0.48f + waveFraction)
                val endX = size.width * (0.48f + nextWaveFraction)
                drawLine(
                    color = Color(0x77362819),
                    start = Offset(startX, size.height * 0.52f),
                    end = Offset(endX, size.height * 1.15f),
                    strokeWidth = 14f,
                    cap = StrokeCap.Round
                )
            }
        }

        val horizontalBias = (waveFraction * 2f).coerceIn(-0.68f, 0.68f)
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(
                    start = if (horizontalBias > 0) (horizontalBias * 105).dp else 0.dp,
                    end = if (horizontalBias < 0) (-horizontalBias * 105).dp else 0.dp
                )
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 3D Beveled Stepping Stone with extruded base & specular rim
            val tileSize = if (isCurrent) 60.dp else 52.dp
            val shape = RoundedCornerShape(15.dp)
            Box(
                modifier = Modifier
                    .size(tileSize)
                    .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.7f))
                    .clip(shape)
                    .background(ledgeColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileSize - 5.dp)
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                        .border(
                            width = if (isCurrent) 2.dp else 1.2.dp,
                            color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.30f),
                            shape = shape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSolved) {
                        Icon(Icons.Rounded.Check, "Solved", tint = Color.White, modifier = Modifier.size(28.dp))
                    } else {
                        Text(
                            text = "${puzzle.number}",
                            style = ApexTextStyles.TabularStat,
                            color = Color(0xFF2B1C0E),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            DepthCard(
                cornerRadius = 10.dp,
                highlightedBorder = if (isCurrent) ApexColors.GoldAccent else null
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = puzzle.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${puzzle.theme} · ${puzzle.rating}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent) ApexColors.GoldAccent else ApexColors.TextSecondary
                    )
                }
            }
        }
    }
}
