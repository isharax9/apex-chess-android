package com.apexchess.app.ui.screens.bots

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.data.local.BotProgressEntity
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.bots.BotProfile
import com.apexchess.app.domain.bots.BotTier
import com.apexchess.app.ui.screens.play.PlayMode
import com.apexchess.app.ui.screens.play.TimeControl
import com.apexchess.app.ui.theme.ApexColors
import kotlin.random.Random

@Composable
fun BotSelectionScreen(
    botProgressMap: Map<String, BotProgressEntity>,
    onStartMatch: (botId: String, mode: PlayMode, color: PieceColor, timeControl: TimeControl) -> Unit
) {
    var selectedTier by remember { mutableStateOf<BotTier?>(null) }
    var configuringBot by remember { mutableStateOf<BotProfile?>(null) }

    val bots = remember(selectedTier) {
        if (selectedTier == null) BotCatalog.allBots
        else BotCatalog.allBots.filter { it.tier == selectedTier }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "Play Bots & Coach",
                style = MaterialTheme.typography.headlineMedium,
                color = ApexColors.TextPrimary
            )
            Text(
                text = "Unlimited on-device Apex AI opponents from 250 Elo to 3400+ Max",
                style = MaterialTheme.typography.bodyMedium,
                color = ApexColors.TextSecondary
            )
        }

        // Tier filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTier == null,
                onClick = { selectedTier = null },
                label = { Text("All (20)") }
            )
            for (tier in BotTier.entries) {
                FilterChip(
                    selected = selectedTier == tier,
                    onClick = { selectedTier = if (selectedTier == tier) null else tier },
                    label = { Text(tier.displayName) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(bots, key = { it.id }) { bot ->
                BotCard(
                    bot = bot,
                    progress = botProgressMap[bot.id],
                    onClick = { configuringBot = bot }
                )
            }
        }
    }

    val targetBot = configuringBot
    if (targetBot != null) {
        BotMatchSetupDialog(
            bot = targetBot,
            onDismiss = { configuringBot = null },
            onLaunch = { mode, color, tc ->
                configuringBot = null
                onStartMatch(targetBot.id, mode, color, tc)
            }
        )
    }
}

@Composable
private fun BotCard(
    bot: BotProfile,
    progress: BotProgressEntity?,
    onClick: () -> Unit
) {
    val accent = Color(bot.accentHex)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(2.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bot.avatarInitials,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = bot.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (bot.elo >= 3400) "3400+ MAX" else "${bot.elo} Elo",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ApexColors.SurfaceBright
                    ) {
                        Text(
                            text = bot.style.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = bot.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexColors.TextSecondary
                )
                if (progress != null && (progress.wins + progress.draws + progress.losses) > 0) {
                    Text(
                        text = "Record: ${progress.wins}W · ${progress.draws}D · ${progress.losses}L",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextMuted
                    )
                }
            }

            if ((progress?.bestCrownTier ?: 0) > 0) {
                val crownColor = when (progress!!.bestCrownTier) {
                    3 -> ApexColors.GoldAccent
                    2 -> Color(0xFFCBD5E1)
                    else -> Color(0xFFD97706)
                }
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Defeated",
                    tint = crownColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun BotMatchSetupDialog(
    bot: BotProfile,
    onDismiss: () -> Unit,
    onLaunch: (PlayMode, PieceColor, TimeControl) -> Unit
) {
    var colorChoice by remember { mutableStateOf("WHITE") } // WHITE, RANDOM, BLACK
    var selectedTc by remember { mutableStateOf(TimeControl.UNLIMITED) }
    var selectedMode by remember { mutableStateOf(PlayMode.BOT) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
            modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Challenge ${bot.name} (${bot.elo})",
                    style = MaterialTheme.typography.titleLarge,
                    color = ApexColors.TextPrimary
                )
                Text(
                    text = "\"${bot.greeting}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexColors.TextSecondary
                )

                // Match Mode
                Text("Mode", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedMode == PlayMode.BOT,
                        onClick = { selectedMode = PlayMode.BOT },
                        label = { Text("Standard Bot") },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = selectedMode == PlayMode.COACH,
                        onClick = { selectedMode = PlayMode.COACH },
                        label = { Text("With Coach") },
                        leadingIcon = { Icon(Icons.Rounded.School, null, Modifier.size(16.dp)) }
                    )
                }

                // Side Selection
                Text("Play As", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (opt in listOf("WHITE" to "White", "RANDOM" to "Random", "BLACK" to "Black")) {
                        FilterChip(
                            selected = colorChoice == opt.first,
                            onClick = { colorChoice = opt.first },
                            label = { Text(opt.second) }
                        )
                    }
                }

                // Time Control
                Text("Clock", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (tc in TimeControl.entries) {
                        FilterChip(
                            selected = selectedTc == tc,
                            onClick = { selectedTc = tc },
                            label = { Text(tc.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val resolved = when (colorChoice) {
                                "WHITE" -> PieceColor.WHITE
                                "BLACK" -> PieceColor.BLACK
                                else -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                            }
                            onLaunch(selectedMode, resolved, selectedTc)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text("Start Game", color = Color(0xFF052E16), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
