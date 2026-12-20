package com.apexchess.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexchess.app.data.preferences.CoachVoicePreset
import com.apexchess.app.ui.audio.CoachVoiceOption
import com.apexchess.app.ui.audio.CoachVoiceSpeaker
import com.apexchess.app.ui.audio.TtsEngineOption
import com.apexchess.app.ui.theme.ApexColors
import java.util.Locale

/**
 * Reusable Native Mobile TTS & Voice Customization Panel shared by SettingsScreen and CoachSettingsBottomSheet:
 * - Active Inbuilt Phone TTS Engine selector (e.g. Samsung TTS / Google Speech / Phone Default)
 * - 4 curated voice style presets (Phone Natural, Warm Mentor, Crisp Analyst, Calm Master)
 * - Live-discovered offline neural/HD device voices with direct link to system TTS voice packs
 * - Fine-tune Speed (0.75x–1.35x) & Pitch (0.75x–1.30x) sliders
 * - Instant "Test Phone Voice" audio preview CTA
 */
@Composable
fun CoachVoiceControls(
    selectedEngine: String,
    activeEngineLabel: String,
    availableEngines: List<TtsEngineOption>,
    selectedPreset: CoachVoicePreset,
    selectedVoiceName: String,
    speechRate: Float,
    speechPitch: Float,
    availableVoices: List<CoachVoiceOption>,
    onSelectEngine: (String) -> Unit,
    onSelectPreset: (CoachVoicePreset) -> Unit,
    onSelectVoiceName: (String) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Inbuilt Mobile TTS Engine Selector (Samsung TTS, Google Speech, etc.)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = ApexColors.EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Phone TTS Engine",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ApexColors.EmeraldPrimary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$activeEngineLabel · Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (availableEngines.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (eng in availableEngines) {
                        val active = selectedEngine == eng.packageName
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ApexColors.EmeraldPrimary.copy(alpha = 0.22f) else Color(0xFF1D1B19),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.09f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectEngine(eng.packageName) }
                        ) {
                            Text(
                                text = eng.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else ApexColors.TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1. Voice Style Presets (2 x 2 grid)
        Text(
            text = "Voice Tone & Pace",
            style = MaterialTheme.typography.labelLarge,
            color = ApexColors.TextSecondary,
            fontWeight = FontWeight.Bold
        )
        val presetRows = CoachVoicePreset.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in presetRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (preset in row) {
                        val isSelected = selectedPreset == preset
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) ApexColors.EmeraldPrimary.copy(alpha = 0.18f)
                                    else Color(0xFF1D1B19)
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectPreset(preset) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else ApexColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) ApexColors.EmeraldPrimary else ApexColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Installed Offline / Neural Device Voices (Horizontal Scroll Pills)
        if (availableVoices.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = ApexColors.SkyGreat,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Inbuilt Device Voices (${availableVoices.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ApexColors.TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { CoachVoiceSpeaker.openSystemTtsSettings(context) }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsVoice,
                            contentDescription = "System TTS Settings",
                            tint = ApexColors.SkyGreat,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Phone Voices",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.SkyGreat,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (option in availableVoices) {
                        val active = selectedVoiceName == option.voiceId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ApexColors.SkyGreat.copy(alpha = 0.22f) else Color(0xFF1D1B19),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) ApexColors.SkyGreat else Color.White.copy(alpha = 0.09f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectVoiceName(option.voiceId) }
                        ) {
                            Text(
                                text = option.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else ApexColors.TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Speed & Pitch Sliders
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1D1B19),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(15.dp))
                        Text("Speaking Speed", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = String.format(Locale.US, "%.2fx", speechRate),
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.EmeraldPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Slider(
                    value = speechRate.coerceIn(0.75f, 1.35f),
                    onValueChange = onRateChange,
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = ApexColors.EmeraldPrimary,
                        inactiveTrackColor = Color(0xFF3E3B37)
                    ),
                    modifier = Modifier.height(30.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Voice Pitch", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = String.format(Locale.US, "%.2fx", speechPitch),
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.SkyGreat,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Slider(
                    value = speechPitch.coerceIn(0.75f, 1.30f),
                    onValueChange = onPitchChange,
                    valueRange = 0.75f..1.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = ApexColors.SkyGreat,
                        inactiveTrackColor = Color(0xFF3E3B37)
                    ),
                    modifier = Modifier.height(30.dp)
                )
            }
        }

        // 4. Instant Audio Preview CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.18f))
                .border(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                .clickable(onClick = onTestVoice),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Test Phone Voice",
                    tint = ApexColors.EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Test Phone Voice",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
