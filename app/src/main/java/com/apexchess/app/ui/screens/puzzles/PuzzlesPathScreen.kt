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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.puzzles.ChessPuzzle
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles
import kotlin.math.sin

/**
 * Visual winding tactical Puzzles progression path with rank tiers (Wood -> Master),
 * Daily Puzzle shortcut, and auto-mined "My Mistakes" puzzles from reviewed games.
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF233223)) // Rich matte woodland tactical backdrop
    ) {
        // Top Header + Rank Badge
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
                    Icon(Icons.Rounded.Extension, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(24.dp))
                    Text("Puzzles", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(rank.accentHex).copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "${rank.label} · ${profile.puzzleElo}",
                        style = ApexTextStyles.TabularMove,
                        color = Color(rank.accentHex),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Mode filter chips (Rated Path | Daily | My Mistakes)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Rated Path (${solvedIds.count { it.startsWith("puz_") }}/${curatedPuzzles.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = ApexColors.EmeraldPrimary
                    )
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("My Mistakes (${personalPuzzles.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ApexColors.GoldAccent.copy(alpha = 0.22f),
                        selectedLabelColor = ApexColors.GoldAccent
                    )
                )
            }
        }

        // Coach Speech Tip + Daily Puzzle Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ApexColors.Surface)
                        .border(1.5.dp, ApexColors.EmeraldPrimary, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("SF", style = MaterialTheme.typography.labelLarge, color = ApexColors.EmeraldPrimary, fontWeight = FontWeight.ExtraBold)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ApexColors.EvalBarWhite,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (selectedTab == 0) {
                            "Solving puzzles daily sharpens tactical pattern recognition and calculation!"
                        } else {
                            "Practice exact positions where you made a mistake in your own reviewed games."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF262421),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (dailyPuzzle != null && selectedTab == 0) {
                val dailySolved = dailyPuzzle.id in solvedIds
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ApexColors.Surface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ApexColors.GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { onLaunchPuzzle("DAILY", dailyPuzzle.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.WbSunny, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(22.dp))
                            Column {
                                Text("Daily Puzzle", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextPrimary)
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
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Main Winding Map OR My Mistakes List
        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(curatedPuzzles, key = { _, p -> p.id }) { idx, puzzle ->
                    val isSolved = puzzle.id in solvedIds
                    val isCurrent = puzzle.id == nextPuzzle?.id
                    val waveFraction = (sin(idx * 0.85) * 0.34).toFloat() // Winding S-curve offset
                    WindingPuzzleNodeRow(
                        puzzle = puzzle,
                        waveFraction = waveFraction,
                        isSolved = isSolved,
                        isCurrent = isCurrent,
                        hasNext = idx < curatedPuzzles.lastIndex,
                        nextWaveFraction = (sin((idx + 1) * 0.85) * 0.34).toFloat(),
                        onClick = { onLaunchPuzzle("CURATED", puzzle.id) }
                    )
                }
            }
        } else {
            if (personalPuzzles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                        modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No Personal Mistake Puzzles Yet", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                            Text(
                                text = "Run Game Review on any finished or imported game and your Mistakes, Misses, and Blunders will automatically appear here as custom puzzles!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ApexColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(personalPuzzles, key = { _, p -> p.id }) { _, p ->
                        val solved = p.id in solvedIds
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (solved) ApexColors.EmeraldPrimary else ApexColors.Border, RoundedCornerShape(14.dp))
                                .clickable { onLaunchPuzzle("PERSONAL", p.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.title, style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                                    Text(
                                        text = p.hintText ?: "Find Stockfish's best move in your game!",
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
        }

        // Bottom Sticky Rank Bar + Prominent Matte Green "Solve Puzzles" CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexColors.Surface)
                .border(1.dp, ApexColors.Border)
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
                    Text("${profile.puzzleElo}", style = ApexTextStyles.TabularStat, color = ApexColors.TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(16.dp))
                        Text("${profile.currentStreakDays}", style = ApexTextStyles.TabularMove, color = ApexColors.GoldAccent)
                    }
                }
                Text(
                    text = "${rank.label} (${(rank.progressFraction(profile.puzzleElo) * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(rank.accentHex)
                )
            }

            LinearProgressIndicator(
                progress = { rank.progressFraction(profile.puzzleElo) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = ApexColors.EmeraldPrimary,
                trackColor = ApexColors.SurfaceBright
            )

            Button(
                onClick = {
                    val target = if (selectedTab == 1 && personalPuzzles.isNotEmpty()) {
                        "PERSONAL" to (personalPuzzles.firstOrNull { it.id !in solvedIds } ?: personalPuzzles.first()).id
                    } else if (nextPuzzle != null) {
                        "CURATED" to nextPuzzle.id
                    } else null
                    if (target != null) onLaunchPuzzle(target.first, target.second)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (selectedTab == 1) "Practice My Mistakes" else "Solve Puzzles",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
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
    val nodeBg = when {
        isSolved -> ApexColors.EmeraldPrimary
        isCurrent -> ApexColors.GoldAccent
        else -> Color(0xFF7D6344) // Warm wood tile aesthetic
    }
    val borderColor = when {
        isCurrent -> Color.White
        isSolved -> Color(0xFFB5E07B)
        else -> Color(0xFF56422C)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
    ) {
        // Connecting wooden path trail to next stepping stone
        if (hasNext) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startX = size.width * (0.5f + waveFraction)
                val endX = size.width * (0.5f + nextWaveFraction)
                drawLine(
                    color = Color(0x66493826),
                    start = Offset(startX, size.height * 0.5f),
                    end = Offset(endX, size.height * 1.15f),
                    strokeWidth = 14f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Positioned stepping stone + info pill
        val horizontalBias = (waveFraction * 2f).coerceIn(-0.7f, 0.7f)
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(
                    start = if (horizontalBias > 0) (horizontalBias * 120).dp else 0.dp,
                    end = if (horizontalBias < 0) (-horizontalBias * 120).dp else 0.dp
                )
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCurrent) 58.dp else 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(nodeBg)
                    .border(if (isCurrent) 2.5.dp else 1.5.dp, borderColor, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (isSolved) {
                    Icon(Icons.Rounded.Check, "Solved", tint = Color.White, modifier = Modifier.size(26.dp))
                } else {
                    Text(
                        text = "${puzzle.number}",
                        style = ApexTextStyles.TabularStat,
                        color = if (isCurrent) Color(0xFF231800) else Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ApexColors.Surface.copy(alpha = 0.88f),
                modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(8.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                    Text(
                        text = puzzle.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextPrimary,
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
