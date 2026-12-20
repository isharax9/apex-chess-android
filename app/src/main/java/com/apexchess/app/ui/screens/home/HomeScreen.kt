package com.apexchess.app.ui.screens.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.puzzles.ChessPuzzle
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfileEntity,
    engineState: EngineState,
    dailyPuzzle: ChessPuzzle?,
    recentGames: List<GameEntity>,
    onOpenProfile: () -> Unit,
    onOpenDailyPuzzle: () -> Unit,
    onOpenPuzzles: () -> Unit,
    onOpenBots: () -> Unit,
    onStartQuickCoach: () -> Unit,
    onStartQuickRematch: (botId: String) -> Unit,
    onStartPassAndPlay: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenReviewHub: () -> Unit,
    onReviewGame: (Long) -> Unit
) {
    var showPlayPickerSheet by remember { mutableStateOf(false) }
    val puzzleRank = remember(profile.puzzleElo) { ProgressionEngine.puzzleRankFor(profile.puzzleElo) }
    val recommendedBot = remember(recentGames) {
        val lastBotId = recentGames.firstOrNull { !it.botId.isNullOrBlank() }?.botId
        if (lastBotId != null) BotCatalog.findById(lastBotId) else BotCatalog.findById("bot_nadia")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Matte-Dark Top Chrome Header (Avatar + Streak Flame | Apex Chess | Engine Dot)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable(onClick = onOpenProfile)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ApexColors.SurfaceBright)
                                .border(1.dp, ApexColors.Border, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.avatarInitials,
                                style = MaterialTheme.typography.labelLarge,
                                color = ApexColors.TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Daily Streak",
                                tint = if (profile.currentStreakDays > 0) ApexColors.GoldAccent else ApexColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${profile.currentStreakDays}",
                                style = ApexTextStyles.TabularMove,
                                color = ApexColors.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Apex Chess",
                        style = MaterialTheme.typography.titleLarge,
                        color = ApexColors.TextPrimary
                    )

                    EngineDotBadge(engineState)
                }
            }

            if (engineState is EngineState.ExtractingNnue) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Preparing Official Stockfish NNUE (${(engineState.progress * 100).toInt()}%)...",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.EmeraldPrimary
                        )
                        LinearProgressIndicator(
                            progress = { engineState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = ApexColors.EmeraldPrimary,
                            trackColor = ApexColors.SurfaceBright
                        )
                    }
                }
            }

            // 2. Quick-Access Horizontal Cards (Daily Puzzle | Play Bots | Puzzle Path | Play Coach)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTileCard(
                        title = "Daily Puzzle",
                        subtitle = dailyPuzzle?.theme ?: "Tactics",
                        icon = Icons.Rounded.WbSunny,
                        accent = ApexColors.GoldAccent,
                        onClick = onOpenDailyPuzzle
                    )
                    QuickTileCard(
                        title = "Play Bots",
                        subtitle = "${recommendedBot.name} (${recommendedBot.elo})",
                        icon = Icons.Rounded.SmartToy,
                        accent = ApexColors.EmeraldPrimary,
                        onClick = onOpenBots
                    )
                    QuickTileCard(
                        title = puzzleRank.label,
                        subtitle = "${profile.puzzleElo} Puzzles",
                        icon = Icons.Rounded.Extension,
                        accent = Color(puzzleRank.accentHex),
                        onClick = onOpenPuzzles
                    )
                    QuickTileCard(
                        title = "Play Coach",
                        subtitle = "Live Hints",
                        icon = Icons.Rounded.School,
                        accent = ApexColors.SkyGreat,
                        onClick = onStartQuickCoach
                    )
                }
            }

            // 3. Recommended / Quick Rematch Match Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recommended Match", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
                            .clickable { onStartQuickRematch(recommendedBot.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Miniature 2x2 chess swatch icon
                            Column(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                Row(Modifier.weight(1f)) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF769656)))
                                }
                                Row(Modifier.weight(1f)) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF769656)))
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${recommendedBot.name} (${recommendedBot.elo})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ApexColors.TextPrimary
                                )
                                Text(
                                    text = recommendedBot.style.label.uppercase() + " · QUICK REMATCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, "Start Match", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // 4. Local Ratings Strip (Rapid | Blitz | Bullet | Puzzles)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ratings", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = ApexColors.TextSecondary,
                            modifier = Modifier.clickable(onClick = onOpenProfile)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RatingMiniCard("Rapid", profile.rapidElo, Icons.Rounded.Timer, ApexColors.EmeraldPrimary, onOpenProfile)
                        RatingMiniCard("Blitz", profile.blitzElo, Icons.Rounded.Bolt, ApexColors.GoldAccent, onOpenProfile)
                        RatingMiniCard("Bullet", profile.bulletElo, Icons.Rounded.Speed, Color(0xFFE58F2A), onOpenProfile)
                        RatingMiniCard("Puzzles", profile.puzzleElo, Icons.Rounded.Extension, ApexColors.TealBrilliant, onOpenPuzzles)
                    }
                }
            }

            // 5. Game History List with Accuracy column & Green ★ Review buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Game History  ${recentGames.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    Text(
                        text = "Accuracy",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextSecondary
                    )
                }
            }

            if (recentGames.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ApexColors.Border, RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "Tap Play below to start your first match against Official Stockfish!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recentGames, key = { it.id }) { game ->
                    GameHistoryRow(game = game, onReviewClick = { onReviewGame(game.id) })
                }
                item {
                    Button(
                        onClick = onOpenReviewHub,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceBright),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("View All Games", color = ApexColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 6. Sticky Prominent Matte-Green "Play" CTA floating above Bottom Navigation Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(ApexColors.Background.copy(alpha = 0.94f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Button(
                onClick = { showPlayPickerSheet = true },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Play",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    if (showPlayPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPlayPickerSheet = false },
            sheetState = sheetState,
            containerColor = ApexColors.Surface,
            contentColor = ApexColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Choose How to Play", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                PlaySheetOptionRow(
                    icon = Icons.Rounded.SmartToy,
                    accent = ApexColors.EmeraldPrimary,
                    title = "Play vs Bots",
                    subtitle = "20 Stockfish personas from 250 Elo to 3400+ Max",
                    onClick = { showPlayPickerSheet = false; onOpenBots() }
                )
                PlaySheetOptionRow(
                    icon = Icons.Rounded.School,
                    accent = ApexColors.GoldAccent,
                    title = "Play with Coach",
                    subtitle = "Unlimited live hints, move badges & tactical explanations",
                    onClick = { showPlayPickerSheet = false; onStartQuickCoach() }
                )
                PlaySheetOptionRow(
                    icon = Icons.Rounded.Groups,
                    accent = ApexColors.SkyGreat,
                    title = "Pass & Play (2 Players)",
                    subtitle = "Over-the-board match with Bullet, Blitz & Rapid clocks",
                    onClick = { showPlayPickerSheet = false; onStartPassAndPlay() }
                )
                PlaySheetOptionRow(
                    icon = Icons.Rounded.Psychology,
                    accent = ApexColors.TealBrilliant,
                    title = "Stockfish Analysis Lab",
                    subtitle = "MultiPV 1–5 live NNUE lines, FEN & PGN explorer",
                    onClick = { showPlayPickerSheet = false; onOpenAnalysis() }
                )
            }
        }
    }
}

@Composable
private fun EngineDotBadge(state: EngineState) {
    val color = when (state) {
        is EngineState.Ready -> ApexColors.EmeraldPrimary
        is EngineState.ExtractingNnue -> ApexColors.GoldAccent
        is EngineState.Error -> ApexColors.CrimsonBlunder
        is EngineState.Uninitialized -> ApexColors.TextMuted
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ApexColors.Surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Text("SF", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuickTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
        modifier = Modifier
            .width(126.dp)
            .height(106.dp)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = ApexColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun RatingMiniCard(
    label: String,
    elo: Int,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
        modifier = Modifier
            .width(104.dp)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
            Text("$elo", style = ApexTextStyles.TabularStat, color = ApexColors.TextPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
        }
    }
}

/**
 * Shared Game History row matching the clean matte-dark reference rhythm:
 * Mode icon | Opponent avatar + name (Elo) | Win/Loss/Draw pill | Green ★ Review / Accuracy %
 */
@Composable
fun GameHistoryRow(
    game: GameEntity,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerIsBlack = game.playerColor == "BLACK"
    val opponentName = if (playerIsBlack) game.whiteName else game.blackName
    val opponentElo = if (playerIsBlack) game.whiteElo else game.blackElo
    val playerAccuracy = if (playerIsBlack) game.blackAccuracy else game.whiteAccuracy

    val playerWon = (game.result == "1-0" && !playerIsBlack) || (game.result == "0-1" && playerIsBlack)
    val isDraw = game.result == "1/2-1/2" || game.result == "*"

    val modeIcon = when {
        game.mode == "COACH" -> Icons.Rounded.School
        game.mode == "BOT" -> Icons.Rounded.SmartToy
        game.timeControlLabel.contains("1 min") || game.timeControlLabel.contains("2 | 1") -> Icons.Rounded.Speed
        game.timeControlLabel.contains("3 | 2") || game.timeControlLabel.contains("5 min") -> Icons.Rounded.Bolt
        else -> Icons.Rounded.Timer
    }
    val modeTint = when (game.mode) {
        "COACH" -> ApexColors.SkyGreat
        "BOT" -> ApexColors.EmeraldPrimary
        else -> ApexColors.GoldAccent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ApexColors.Surface)
            .clickable(onClick = onReviewClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(modeIcon, contentDescription = game.mode, tint = modeTint, modifier = Modifier.size(20.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(ApexColors.SurfaceBright),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = opponentName.take(2).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = ApexColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = opponentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ApexColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "($opponentElo)",
                    style = ApexTextStyles.TabularMove,
                    color = ApexColors.TextSecondary
                )
            }
            if (!game.openingName.isNullOrBlank()) {
                Text(
                    text = game.openingName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Win (+) / Loss (-) / Draw (=) indicator pill
        val outcomeBg = when {
            playerWon -> ApexColors.EmeraldPrimary
            isDraw -> ApexColors.TextMuted
            else -> ApexColors.CrimsonBlunder
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(outcomeBg),
            contentAlignment = Alignment.Center
        ) {
            if (playerWon) {
                Icon(Icons.Rounded.Add, "Win", tint = Color.White, modifier = Modifier.size(15.dp))
            } else if (!isDraw) {
                Icon(Icons.Rounded.Remove, "Loss", tint = Color.White, modifier = Modifier.size(15.dp))
            } else {
                Text("=", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Right-aligned Accuracy % OR Green ★ Review shortcut button
        if (game.isReviewed && playerAccuracy != null) {
            Text(
                text = String.format("%.1f", playerAccuracy),
                style = ApexTextStyles.TabularMove,
                color = if (playerAccuracy >= 80.0) ApexColors.EmeraldPrimary else ApexColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(38.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ApexColors.EmeraldPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Star, "Review", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun PlaySheetOptionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ApexColors.Background)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
        }
    }
}
