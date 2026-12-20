package com.apexchess.app.ui.screens.more

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.AwardCatalog
import com.apexchess.app.ui.theme.ApexColors

/**
 * Clean matte-dark "More" hub housing Profile & Stats, Awards, Play Bots, Play Coach,
 * Stockfish Analysis Lab, Pass & Play, Board Themes, and Settings.
 */
@Composable
fun MoreScreen(
    profile: UserProfileEntity,
    unlockedAwardsCount: Int,
    onOpenProfile: () -> Unit,
    onOpenBots: () -> Unit,
    onStartCoach: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onStartPassAndPlay: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("More", style = MaterialTheme.typography.headlineMedium, color = ApexColors.TextPrimary)
        }

        // Account / Local Profile Card
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenProfile)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ApexColors.EmeraldPrimary.copy(alpha = 0.2f))
                            .border(1.5.dp, ApexColors.EmeraldPrimary, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.avatarInitials,
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.EmeraldPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                        Text(
                            text = "Rapid ${profile.rapidElo} · Puzzles ${profile.puzzleElo} · ${profile.currentStreakDays}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.TextSecondary
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ApexColors.TextMuted)
                }
            }
        }

        // Play & Training Modes
        item {
            Text("Play & Analysis", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
        }
        item {
            MenuGroupCard {
                MoreMenuRow(Icons.Rounded.SmartToy, ApexColors.EmeraldPrimary, "Play vs Bots", "20 Stockfish personas (250–3400+ Elo)", onOpenBots)
                HorizontalDivider(color = ApexColors.Border)
                MoreMenuRow(Icons.Rounded.School, ApexColors.GoldAccent, "Play with Coach", "Unlimited hints & real-time explanations", onStartCoach)
                HorizontalDivider(color = ApexColors.Border)
                MoreMenuRow(Icons.Rounded.Psychology, ApexColors.TealBrilliant, "Analysis Lab", "Live MultiPV 1–5 lines & FEN/PGN editor", onOpenAnalysis)
                HorizontalDivider(color = ApexColors.Border)
                MoreMenuRow(Icons.Rounded.Groups, ApexColors.SkyGreat, "Pass & Play", "2 players on one device with clocks", onStartPassAndPlay)
            }
        }

        // Profile, Awards & Customization
        item {
            Text("Account & App", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
        }
        item {
            MenuGroupCard {
                MoreMenuRow(Icons.Rounded.Person, ApexColors.TextPrimary, "Profile & Stats", "Ratings, streaks & game history", onOpenProfile)
                HorizontalDivider(color = ApexColors.Border)
                MoreMenuRow(
                    Icons.Rounded.EmojiEvents,
                    ApexColors.GoldAccent,
                    "Awards & Medals",
                    "$unlockedAwardsCount / ${AwardCatalog.allAwards.size} unlocked",
                    onOpenProfile
                )
                HorizontalDivider(color = ApexColors.Border)
                MoreMenuRow(Icons.Rounded.Palette, ApexColors.EmeraldPrimary, "Board Themes & Notation", "Green, Slate, Walnut, Figurine SAN", onOpenSettings)
                HorizontalDivider(color = ApexColors.Border)
                MoreMenuRow(Icons.Rounded.Settings, ApexColors.TextSecondary, "Engine & App Settings", "Stockfish threads, hash, review depth", onOpenSettings)
            }
        }
    }
}

@Composable
private fun MenuGroupCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ApexColors.TextMuted)
    }
}
