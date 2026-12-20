package com.apexchess.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.ui.audio.CoachVoiceOption
import com.apexchess.app.ui.audio.TtsEngineOption
import com.apexchess.app.ui.theme.ApexColors

/**
 * 6-Toggle Live Coaching Settings bottom sheet with expandable inline Coach Voice customization
 * (4 Voice Presets, Offline Device Voice selector, Speed & Pitch sliders, and instant Test Voice preview).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachSettingsBottomSheet(
    settings: AppSettings,
    availableEngines: List<TtsEngineOption> = emptyList(),
    activeEngineLabel: String = "Phone Built-in TTS",
    availableVoices: List<CoachVoiceOption> = emptyList(),
    onTestVoice: (enginePackage: String, voiceName: String, rate: Float, pitch: Float) -> Unit = { _, _, _, _ -> },
    onSave: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var voice by remember(settings.coachVoiceEnabled) { mutableStateOf(settings.coachVoiceEnabled) }
    var announceMoves by remember(settings.announceMovesEnabled) { mutableStateOf(settings.announceMovesEnabled) }
    var voiceEngine by remember(settings.coachVoiceEngine) { mutableStateOf(settings.coachVoiceEngine) }
    var voicePreset by remember(settings.coachVoicePreset) { mutableStateOf(settings.coachVoicePreset) }
    var voiceName by remember(settings.coachVoiceName) { mutableStateOf(settings.coachVoiceName) }
    var voiceRate by remember(settings.coachVoiceRate) { mutableFloatStateOf(settings.coachVoiceRate) }
    var voicePitch by remember(settings.coachVoicePitch) { mutableFloatStateOf(settings.coachVoicePitch) }

    var legalMoves by remember(settings.coachTeachLegalMoves) { mutableStateOf(settings.coachTeachLegalMoves) }
    var suggestionArrows by remember(settings.coachSuggestionArrows) { mutableStateOf(settings.coachSuggestionArrows) }
    var threatArrows by remember(settings.coachThreatArrows) { mutableStateOf(settings.coachThreatArrows) }
    var evalBar by remember(settings.coachEvalBar) { mutableStateOf(settings.coachEvalBar) }
    var moveFeedback by remember(settings.coachMoveFeedback) { mutableStateOf(settings.coachMoveFeedback) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF23211E),
        contentColor = ApexColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Coach Settings",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(2.dp))

            CoachToggleRow("Coach Voice (Inbuilt TTS)", "Spoken on-device Coach commentary", voice) { voice = it }
            CoachToggleRow("Announce Moves", "Call out piece moves, checks & checkmate", announceMoves) { announceMoves = it }

            AnimatedVisibility(
                visible = voice || announceMoves,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoachVoiceControls(
                        selectedEngine = voiceEngine,
                        activeEngineLabel = activeEngineLabel,
                        availableEngines = availableEngines,
                        selectedPreset = voicePreset,
                        selectedVoiceName = voiceName,
                        speechRate = voiceRate,
                        speechPitch = voicePitch,
                        availableVoices = availableVoices,
                        onSelectEngine = { eng ->
                            voiceEngine = eng
                            voiceName = ""
                            onSave { it.copy(coachVoiceEngine = eng, coachVoiceName = "") }
                        },
                        onSelectPreset = { preset ->
                            voicePreset = preset
                            voiceRate = preset.rate
                            voicePitch = preset.pitch
                        },
                        onSelectVoiceName = { voiceName = it },
                        onRateChange = { voiceRate = it },
                        onPitchChange = { voicePitch = it },
                        onTestVoice = { onTestVoice(voiceEngine, voiceName, voiceRate, voicePitch) },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }

            CoachToggleRow("Teach Legal Moves", "Highlight valid squares & capture rings", legalMoves) { legalMoves = it }
            CoachToggleRow("Suggestion Arrows", "Show live green best-move arrows", suggestionArrows) { suggestionArrows = it }
            CoachToggleRow("Threat Arrows", "Highlight opponent attacks with red arrows", threatArrows) { threatArrows = it }
            CoachToggleRow("Evaluation Bar", "Show horizontal advantage meter above Coach", evalBar) { evalBar = it }
            CoachToggleRow("Move Feedback", "Show live quality badges on the board", moveFeedback) { moveFeedback = it }

            Spacer(Modifier.height(8.dp))

            Tactile3DButton(
                onClick = {
                    onSave {
                        it.copy(
                            coachVoiceEnabled = voice,
                            announceMovesEnabled = announceMoves,
                            coachVoiceEngine = voiceEngine,
                            coachVoicePreset = voicePreset,
                            coachVoiceName = voiceName,
                            coachVoiceRate = voiceRate,
                            coachVoicePitch = voicePitch,
                            coachTeachLegalMoves = legalMoves,
                            coachSuggestionArrows = suggestionArrows,
                            coachThreatArrows = threatArrows,
                            coachEvalBar = evalBar,
                            coachMoveFeedback = moveFeedback
                        )
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            ) {
                Text("Save", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun CoachToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
        }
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
