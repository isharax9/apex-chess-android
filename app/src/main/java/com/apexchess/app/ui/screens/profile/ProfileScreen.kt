package com.apexchess.app.ui.screens.profile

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.AwardCatalog
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.ui.screens.home.GameHistoryRow
import com.apexchess.app.ui.screens.home.RatingMiniCard
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: UserProfileEntity,
    unlockedAwardIds: Set<String>,
    recentGames: List<GameEntity>,
    onUpdateDisplayName: (String) -> Unit,
    onReviewGame: (Long) -> Unit,
    onViewAllGames: () -> Unit,
    onBack: () -> Unit
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    val puzzleRank = remember(profile.puzzleElo) { ProgressionEngine.puzzleRankFor(profile.puzzleElo) }
    val joinedStr = remember(profile.joinedEpochMs) {
        SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(profile.joinedEpochMs))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Avatar + Editable Name
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ApexColors.TextSecondary)
                }
                Text("Profile & Stats", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.2f))
                                .border(2.dp, ApexColors.EmeraldPrimary, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.avatarInitials,
                                style = MaterialTheme.typography.headlineMedium,
                                color = ApexColors.EmeraldPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                                IconButton(onClick = { showEditNameDialog = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Edit, "Rename", tint = ApexColors.TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text("Joined $joinedStr · Offline Stockfish Profile", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                        }
                    }

                    // 3 Highlight Summary Cards (Streak | Puzzle Rank | Awards)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadgeCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = ApexColors.GoldAccent,
                            value = "${profile.currentStreakDays} day${if (profile.currentStreakDays == 1) "" else "s"}",
                            label = "Streak (Best ${profile.longestStreakDays})",
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            icon = Icons.Rounded.Extension,
                            tint = Color(puzzleRank.accentHex),
                            value = puzzleRank.label,
                            label = "${profile.puzzlesSolvedCount} Solved",
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            icon = Icons.Rounded.EmojiEvents,
                            tint = ApexColors.EmeraldPrimary,
                            value = "${unlockedAwardIds.size}/${AwardCatalog.allAwards.size}",
                            label = "Awards",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Local Ratings Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ratings", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RatingMiniCard("Rapid", profile.rapidElo, Icons.Rounded.Timer, ApexColors.EmeraldPrimary) {}
                    RatingMiniCard("Blitz", profile.blitzElo, Icons.Rounded.Bolt, ApexColors.GoldAccent) {}
                    RatingMiniCard("Bullet", profile.bulletElo, Icons.Rounded.Speed, Color(0xFFE58F2A)) {}
                    RatingMiniCard("Puzzles", profile.puzzleElo, Icons.Rounded.Extension, ApexColors.TealBrilliant) {}
                }
            }
        }

        // 15 Unlockable Local Awards Horizontal Gallery
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Awards (${unlockedAwardIds.size}/${AwardCatalog.allAwards.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApexColors.TextPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (award in AwardCatalog.allAwards) {
                        val unlocked = award.id in unlockedAwardIds
                        val accent = Color(award.accentHex)
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                            modifier = Modifier
                                .width(118.dp)
                                .alpha(if (unlocked) 1f else 0.45f)
                                .border(
                                    width = if (unlocked) 1.5.dp else 1.dp,
                                    color = if (unlocked) accent else ApexColors.Border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(award.badgeGlyph, color = accent, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(
                                    text = award.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ApexColors.TextPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    text = award.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Games
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Game History", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    color = ApexColors.EmeraldPrimary,
                    modifier = Modifier.clickable(onClick = onViewAllGames)
                )
            }
        }

        items(recentGames, key = { it.id }) { game ->
            GameHistoryRow(game = game, onReviewClick = { onReviewGame(game.id) })
        }
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(profile.displayName) }
        Dialog(onDismissRequest = { showEditNameDialog = false }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Edit Display Name", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showEditNameDialog = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                onUpdateDisplayName(nameInput)
                                showEditNameDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ApexColors.Background)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Text(value, style = ApexTextStyles.TabularMove, color = ApexColors.TextPrimary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextMuted, maxLines = 1)
    }
}
