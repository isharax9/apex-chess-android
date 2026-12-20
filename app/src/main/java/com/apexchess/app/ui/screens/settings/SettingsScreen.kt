package com.apexchess.app.ui.screens.settings

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.apexchess.app.ui.audio.CoachVoiceOption
import com.apexchess.app.ui.components.CoachVoiceControls
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.theme.ApexColors

/**
 * Apex AI Engine, Coach Voice Customization, Audio/Haptics, and App Settings.
 * Board Themes, Coordinates, and Figurine Notation live on the dedicated BoardAppearanceScreen.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    engineVersion: String,
    availableVoices: List<CoachVoiceOption> = emptyList(),
    onTestVoice: (voiceName: String, rate: Float, pitch: Float) -> Unit = { _, _, _ -> },
    onOpenBoardAppearance: () -> Unit = {},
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

            // 2. Coach Voice Customization
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = ApexColors.SkyGreat
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.SkyGreat.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = ApexColors.SkyGreat,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Coach Voice",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Customize spoken coaching style, speed & pitch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        ToggleRow("Spoken Coach Commentary", settings.coachVoiceEnabled) { v ->
                            onUpdateSettings { it.copy(coachVoiceEnabled = v) }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        CoachVoiceControls(
                            selectedPreset = settings.coachVoicePreset,
                            selectedVoiceName = settings.coachVoiceName,
                            speechRate = settings.coachVoiceRate,
                            speechPitch = settings.coachVoicePitch,
                            availableVoices = availableVoices,
                            onSelectPreset = { preset ->
                                onUpdateSettings { it.withVoicePreset(preset) }
                            },
                            onSelectVoiceName = { voiceId ->
                                onUpdateSettings { it.copy(coachVoiceName = voiceId) }
                            },
                            onRateChange = { rate ->
                                onUpdateSettings { it.copy(coachVoiceRate = rate) }
                            },
                            onPitchChange = { pitch ->
                                onUpdateSettings { it.copy(coachVoicePitch = pitch) }
                            },
                            onTestVoice = {
                                onTestVoice(
                                    settings.coachVoiceName,
                                    settings.coachVoiceRate,
                                    settings.coachVoicePitch
                                )
                            }
                        )
                    }
                }
            }

            // 3. Audio & Haptic Feedback
            item {
                SectionCard(title = "Audio & Tactile Feedback") {
                    ToggleRow("Chess Sound Effects", settings.soundEnabled) { v ->
                        onUpdateSettings { it.copy(soundEnabled = v) }
                    }
                    ToggleRow("Haptic Feedback", settings.hapticsEnabled) { v ->
                        onUpdateSettings { it.copy(hapticsEnabled = v) }
                    }
                }
            }

            // 4. Quick Link to Board Appearance (clean separation from Engine/App Settings)
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 15.dp,
                    onClick = onOpenBoardAppearance
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Palette, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(21.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Board Themes & Notation", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${settings.boardPalette.displayName} · ${if (settings.useFigurineNotation) "Figurine SAN" else "Classic SAN"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ApexColors.TextMuted)
                    }
                }
            }

            // 5. About & Open-Source Attribution
            item {
                SectionCard(title = "About Apex Chess") {
                    Text("Apex Chess v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Active Profile: ${settings.aiProfile.title} (${settings.aiProfile.strengthLabel})", style = MaterialTheme.typography.labelSmall, color = ApexColors.EmeraldPrimary)
                    Text("Neural Network: ${BuildConfig.STOCKFISH_NNUE_NAME}", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                    Text(
                        text = "All games, opponents, puzzles, coaching, voice feedback, and reviews run 100% offline on your device. Local engine core licensed under GNU GPLv3.",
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
                Text("Apex AI & Settings", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ApexColors.EmeraldPrimary,
                uncheckedThumbColor = Color(0xFFB5B2AC),
                uncheckedTrackColor = Color(0xFF3E3B37)
            )
        )
    }
}
