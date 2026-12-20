package com.apexchess.app.ui.screens.more

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.AwardCatalog
import com.apexchess.app.ui.components.AwardMedalIllustration
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.PlayBotMascotIllustration
import com.apexchess.app.ui.theme.ApexColors

/**
 * Tactile depth-of-field "More" hub housing Profile & Stats, Awards, Play Bots, Play Coach,
 * Apex AI Analysis Lab, Pass & Play, Board Themes, and Settings.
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
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF282623), Color(0xFF201E1C)))
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarTop + 68.dp,
                bottom = navBarBottom + 92.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Local Profile Card with depth & green avatar badge
            item {
                DepthCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp),
                    cornerRadius = 15.dp,
                    accentGlow = ApexColors.EmeraldPrimary,
                    onClick = onOpenProfile
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF91C752), Color(0xFF5A882A))))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.avatarInitials,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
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
                Text("Play & Analysis", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary, fontWeight = FontWeight.Bold)
            }
            item {
                DepthCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MoreMenuRow("Play Bots", "20 Apex AI opponents (250–3400+ Elo)", onOpenBots) {
                            PlayBotMascotIllustration(size = 32.dp)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        MoreMenuRow("Play Coach", "Unlimited Apex AI hints & tactical feedback", onStartCoach) {
                            CoachAvatarIllustration(size = 32.dp)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        MoreMenuRow("Apex AI Analysis Lab", "Live multi-line evaluation & FEN/PGN explorer", onOpenAnalysis) {
                            Icon(Icons.Rounded.Psychology, null, tint = ApexColors.TealBrilliant, modifier = Modifier.size(26.dp))
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        MoreMenuRow("Pass & Play", "2 players on one device with chess clocks", onStartPassAndPlay) {
                            Icon(Icons.Rounded.Groups, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }

            // Profile, Awards & Customization
            item {
                Text("Account & App", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary, fontWeight = FontWeight.Bold)
            }
            item {
                DepthCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MoreMenuRow("Profile & Stats", "Interactive ratings, streaks & history", onOpenProfile) {
                            Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        MoreMenuRow("Awards & Medals", "$unlockedAwardsCount / ${AwardCatalog.allAwards.size} unlocked", onOpenProfile) {
                            AwardMedalIllustration(accentColor = ApexColors.GoldAccent, unlocked = true, size = 32.dp)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        MoreMenuRow("Board Themes & Notation", "Green, Slate, Walnut, Figurine SAN", onOpenSettings) {
                            Icon(Icons.Rounded.Palette, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(26.dp))
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        MoreMenuRow("Apex AI & App Settings", "${profile.displayName} · 4 AI profiles & preferences", onOpenSettings) {
                            Icon(Icons.Rounded.Settings, null, tint = ApexColors.TextSecondary, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }

        // Upper Apple Liquid Glass Header
        LiquidGlassTopBar(modifier = Modifier.align(Alignment.TopCenter)) {
            Text("More", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun MoreMenuRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            leading()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ApexColors.TextMuted)
    }
}
