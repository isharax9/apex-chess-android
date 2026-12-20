package com.apexchess.app.ui.screens.settings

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.apexchess.app.BuildConfig
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.ui.theme.ApexColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    engineVersion: String,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = ApexColors.TextPrimary)
            Text("Customize board appearance and Apex AI performance", style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextSecondary)
        }

        // Board Theme Palette Selector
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
                                .background(if (selected) ApexColors.EmeraldPrimary.copy(alpha = 0.14f) else ApexColors.Surface)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ApexColors.EmeraldPrimary else ApexColors.Border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onUpdateSettings { it.copy(boardPalette = palette) } }
                                .padding(8.dp)
                        ) {
                            // 2x2 miniature chessboard swatch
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
                                color = ApexColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Gameplay Preferences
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

        // Apex AI Engine Configuration
        item {
            SectionCard(title = "Apex AI Engine") {
                Text(
                    text = "CPU Threads: ${settings.engineThreads}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ApexColors.TextPrimary
                )
                Slider(
                    value = settings.engineThreads.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(engineThreads = v.roundToInt().coerceIn(1, 8)) } },
                    valueRange = 1f..8f,
                    steps = 6
                )

                Text(
                    text = "Hash Table Memory: ${settings.engineHashMb} MB",
                    style = MaterialTheme.typography.labelLarge,
                    color = ApexColors.TextPrimary
                )
                Slider(
                    value = settings.engineHashMb.toFloat(),
                    onValueChange = { v ->
                        val snapped = (v.roundToInt() / 16).coerceIn(1, 16) * 16
                        onUpdateSettings { it.copy(engineHashMb = snapped) }
                    },
                    valueRange = 16f..256f
                )

                Text(
                    text = "Default Game Review Depth",
                    style = MaterialTheme.typography.labelLarge,
                    color = ApexColors.TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (speed in ReviewSpeed.entries) {
                        FilterChip(
                            selected = settings.reviewSpeed == speed,
                            onClick = { onUpdateSettings { it.copy(reviewSpeed = speed) } },
                            label = { Text("${speed.label} (d${speed.depth})") }
                        )
                    }
                }
            }
        }

        // About & GPLv3 Notice
        item {
            SectionCard(title = "About & Licensing") {
                Text("Apex Chess v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                Text("Apex AI Engine: On-Device Neural Core", style = MaterialTheme.typography.labelSmall, color = ApexColors.EmeraldPrimary)
                Text("Neural Network: ${BuildConfig.STOCKFISH_NNUE_NAME}", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                Text(
                    text = "All analysis, opponents, puzzles, and coaching run 100% locally on your device. Core engine licensed under GNU GPLv3.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ApexColors.EmeraldPrimary)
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
