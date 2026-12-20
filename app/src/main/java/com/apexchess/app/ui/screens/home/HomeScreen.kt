package com.apexchess.app.ui.screens.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.ui.theme.ApexColors

@Composable
fun HomeScreen(
    engineState: EngineState,
    engineVersion: String,
    recentGames: List<GameEntity>,
    onOpenBots: () -> Unit,
    onStartQuickCoach: () -> Unit,
    onOpenReviewHub: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onStartPassAndPlay: () -> Unit,
    onReviewGame: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Hero + Engine Status Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(20.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF262421), Color(0xFF2D2B28))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Apex Chess",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ApexColors.TextPrimary
                                )
                                Text(
                                    text = "100% On-Device Official Stockfish NNUE",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ApexColors.TextSecondary
                                )
                            }
                            EngineStatusPill(engineState)
                        }

                        if (engineState is EngineState.ExtractingNnue) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Preparing Stockfish neural network (${(engineState.progress * 100).toInt()}%)...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.EmeraldPrimary
                                )
                                LinearProgressIndicator(
                                    progress = { engineState.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = ApexColors.EmeraldPrimary,
                                    trackColor = ApexColors.SurfaceBright
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = ApexColors.EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = engineVersion.ifBlank { "Stockfish NNUE" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary 2x2 Feature Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureActionCard(
                        title = "Play Bots",
                        subtitle = "20 personas · 250–3400+ Elo",
                        icon = Icons.Rounded.SmartToy,
                        accent = ApexColors.EmeraldPrimary,
                        onClick = onOpenBots,
                        modifier = Modifier.weight(1f)
                    )
                    FeatureActionCard(
                        title = "Play Coach",
                        subtitle = "Unlimited hints & live feedback",
                        icon = Icons.Rounded.School,
                        accent = ApexColors.GoldAccent,
                        onClick = onStartQuickCoach,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureActionCard(
                        title = "Game Review",
                        subtitle = "WDL accuracy, badges & drills",
                        icon = Icons.Rounded.AutoGraph,
                        accent = ApexColors.TealBrilliant,
                        onClick = onOpenReviewHub,
                        modifier = Modifier.weight(1f)
                    )
                    FeatureActionCard(
                        title = "Analysis",
                        subtitle = "MultiPV lines & FEN/PGN lab",
                        icon = Icons.Rounded.Psychology,
                        accent = ApexColors.SkyGreat,
                        onClick = onOpenAnalysis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Pass & Play Secondary Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
                    .clickable(onClick = onStartPassAndPlay)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ApexColors.SurfaceBright),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = ApexColors.TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pass & Play (Over the Board)",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.TextPrimary
                        )
                        Text(
                            text = "2 players on one device with clocks & instant post-game review",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Recent Games Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Games",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApexColors.TextPrimary
                )
                if (recentGames.isNotEmpty()) {
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.EmeraldPrimary,
                        modifier = Modifier.clickable(onClick = onOpenReviewHub)
                    )
                }
            }
        }

        if (recentGames.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No games played yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.TextPrimary
                        )
                        Text(
                            text = "Challenge a bot, start a coaching match, or import a PGN in Game Review to get started.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            items(recentGames, key = { it.id }) { game ->
                RecentGameRow(game = game, onClick = { onReviewGame(game.id) })
            }
        }
    }
}

@Composable
private fun EngineStatusPill(state: EngineState) {
    val (label, color) = when (state) {
        is EngineState.Ready -> "Engine Ready" to ApexColors.EmeraldPrimary
        is EngineState.ExtractingNnue -> "Loading Net" to ApexColors.GoldAccent
        is EngineState.Error -> "Engine Error" to ApexColors.CrimsonBlunder
        is EngineState.Uninitialized -> "Starting" to ApexColors.TextSecondary
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FeatureActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = modifier
            .height(126.dp)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ApexColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RecentGameRow(game: GameEntity, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${game.whiteName} vs ${game.blackName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApexColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val openingText = listOfNotNull(game.ecoCode, game.openingName)
                    .joinToString(" · ")
                    .ifBlank { "${game.mode} · ${game.timeControlLabel}" }
                Text(
                    text = openingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ApexColors.SurfaceBright
                ) {
                    Text(
                        text = game.result,
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (game.isReviewed && game.whiteAccuracy != null && game.blackAccuracy != null) {
                    Text(
                        text = String.format("%.1f%% · %.1f%%", game.whiteAccuracy, game.blackAccuracy),
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.EmeraldPrimary
                    )
                } else {
                    Text(
                        text = "Review →",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.GoldAccent
                    )
                }
            }
        }
    }
}
