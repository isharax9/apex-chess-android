package com.apexchess.app.ui.screens.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.BuildConfig
import com.apexchess.app.data.preferences.ApexAiProfile
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.theme.ApexColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    engineVersion: String,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit = {}
) {
    var inspectingProfile by remember { mutableStateOf<ApexAiProfile?>(null) }
    var showEngineOverviewInfo by remember { mutableStateOf(false) }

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
                bottom = navBarBottom + 28.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Apex AI Engine — 4 Consumer-Friendly Performance Profiles + (i) Info Icons
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = Color(settings.aiProfile.accentHex)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Apex AI Engine",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Choose how hard Apex AI thinks — tap (i) to learn more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { showEngineOverviewInfo = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About Apex AI Engine",
                                    tint = ApexColors.EmeraldPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // 2 x 2 Grid of Uniform Depth-of-Field Profile Cards
                        val rows = ApexAiProfile.entries.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (rowProfiles in rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (profile in rowProfiles) {
                                        AiProfileCard(
                                            profile = profile,
                                            selected = settings.aiProfile == profile,
                                            onSelect = { onUpdateSettings { it.withAiProfile(profile) } },
                                            onInfoClick = { inspectingProfile = profile },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Board Theme Palette Selector
            item {
                SectionCard(title = "Board Theme") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (palette in BoardPalette.entries) {
                            val selected = settings.boardPalette == palette
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ApexColors.EmeraldPrimary.copy(alpha = 0.16f) else Color(0xFF211F1D))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateSettings { it.copy(boardPalette = palette) } }
                                    .padding(8.dp)
                            ) {
                                Column(modifier = Modifier.clip(RoundedCornerShape(6.dp))) {
                                    Row {
                                        Box(Modifier.size(18.dp).background(Color(palette.lightSquareHex)))
                                        Box(Modifier.size(18.dp).background(Color(palette.darkSquareHex)))
                                    }
                                    Row {
                                        Box(Modifier.size(18.dp).background(Color(palette.darkSquareHex)))
                                        Box(Modifier.size(18.dp).background(Color(palette.lightSquareHex)))
                                    }
                                }
                                Text(
                                    text = palette.displayName.substringAfter(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 3. Gameplay Preferences
            item {
                SectionCard(title = "Gameplay & Board") {
                    ToggleRow("Show Coordinates (a-h, 1-8)", settings.showCoordinates) { v ->
                        onUpdateSettings { it.copy(showCoordinates = v) }
                    }
                    ToggleRow("Show Legal Move Hints", settings.showLegalMoves) { v ->
                        onUpdateSettings { it.copy(showLegalMoves = v) }
                    }
                    ToggleRow("Always Auto-Promote to Queen", settings.autoQueen) { v ->
                        onUpdateSettings { it.copy(autoQueen = v) }
                    }
                    ToggleRow("Show Eval Bar in Standard Bot Games", settings.showEvalBarInBotGames) { v ->
                        onUpdateSettings { it.copy(showEvalBarInBotGames = v) }
                    }
                    ToggleRow("Figurine Move Notation (♘f3, ♕d8#)", settings.useFigurineNotation) { v ->
                        onUpdateSettings { it.copy(useFigurineNotation = v) }
                    }
                    ToggleRow("Subtle Piece Motion Trails", settings.showMoveTrails) { v ->
                        onUpdateSettings { it.copy(showMoveTrails = v) }
                    }
                    ToggleRow("Sound Effects", settings.soundEnabled) { v ->
                        onUpdateSettings { it.copy(soundEnabled = v) }
                    }
                    ToggleRow("Haptic Feedback", settings.hapticsEnabled) { v ->
                        onUpdateSettings { it.copy(hapticsEnabled = v) }
                    }
                }
            }

            // 4. About & Open-Source Attribution
            item {
                SectionCard(title = "About Apex Chess") {
                    Text("Apex Chess v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Active Profile: ${settings.aiProfile.title} (${settings.aiProfile.strengthLabel})", style = MaterialTheme.typography.labelSmall, color = ApexColors.EmeraldPrimary)
                    Text("Neural Network: ${BuildConfig.STOCKFISH_NNUE_NAME}", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                    Text(
                        text = "All games, opponents, puzzles, coaching, and reviews run 100% offline on your device. Local engine core licensed under GNU GPLv3.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextMuted
                    )
                }
            }
        }

        // Translucent Apple Liquid Glass Top Bar
        LiquidGlassTopBar(modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Text("Settings", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    // Profile Detail Info Dialog
    val activeInfoProfile = inspectingProfile
    if (activeInfoProfile != null) {
        ApexAiProfileInfoDialog(
            profile = activeInfoProfile,
            isSelected = settings.aiProfile == activeInfoProfile,
            onSelect = {
                onUpdateSettings { it.withAiProfile(activeInfoProfile) }
                inspectingProfile = null
            },
            onDismiss = { inspectingProfile = null }
        )
    }

    // General "What is Apex AI?" Info Dialog
    if (showEngineOverviewInfo) {
        Dialog(onDismissRequest = { showEngineOverviewInfo = false }) {
            DepthCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                accentGlow = ApexColors.EmeraldPrimary
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(22.dp))
                        }
                        Text("What is Apex AI?", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = "Apex AI is the built-in neural chess brain running 100% locally on your phone—no internet or subscription required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextPrimary
                    )
                    Text(
                        text = "It powers all 20 adaptive opponents, live Coach hints & move explanations, post-game Accuracy reviews, and alternate-win checking in Puzzles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextSecondary
                    )
                    Text(
                        text = "Pick any of the 4 profiles to control how deeply Apex AI thinks versus how much battery it uses. Tap the (i) icon on any profile card for details.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.EmeraldPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Tactile3DButton(
                        onClick = { showEngineOverviewInfo = false },
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    ) {
                        Text("Got It", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiProfileCard(
    profile: ApexAiProfile,
    selected: Boolean,
    onSelect: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(profile.accentHex)
    val icon: ImageVector = when (profile) {
        ApexAiProfile.BATTERY_SAVER -> Icons.Rounded.BatteryChargingFull
        ApexAiProfile.BALANCED -> Icons.Rounded.Tune
        ApexAiProfile.TOURNAMENT_PRO -> Icons.Rounded.EmojiEvents
        ApexAiProfile.GRANDMASTER_MAX -> Icons.Rounded.Bolt
    }

    DepthCard(
        modifier = modifier.height(126.dp),
        cornerRadius = 14.dp,
        accentGlow = if (selected) accent else null,
        highlightedBorder = if (selected) accent else null,
        onClick = onSelect
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                    IconButton(
                        onClick = onInfoClick,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Info about ${profile.title}",
                            tint = ApexColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = profile.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accent else ApexColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ApexAiProfileInfoDialog(
    profile: ApexAiProfile,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = Color(profile.accentHex)
    Dialog(onDismissRequest = onDismiss) {
        DepthCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            accentGlow = accent,
            highlightedBorder = accent.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = profile.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = profile.tagline,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )

                // Plain-English Strength & Battery Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Thinking Depth", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                            Text(profile.strengthLabel, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Battery Use", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                            Text(profile.batteryLabel, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                Text(
                    text = profile.detailedDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexColors.TextPrimary
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1F1D1A)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Best For", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                        Text(profile.bestFor, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextSecondary)
                    }
                }

                Tactile3DButton(
                    onClick = if (isSelected) onDismiss else onSelect,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                ) {
                    Text(
                        text = if (isSelected) "Currently Active" else "Use ${profile.title}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    DepthCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ApexColors.EmeraldPrimary, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
