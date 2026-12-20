package com.apexchess.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.apexchess.app.ui.theme.ApexColors

/**
 * 6-Toggle Live Coaching Settings bottom sheet:
 * Voice (offline TTS), Teach Legal Moves, Suggestion Arrows, Threat Arrows,
 * Evaluation Bar, and Move Feedback — with tactile 3D green Save CTA.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachSettingsBottomSheet(
    settings: AppSettings,
    onSave: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var voice by remember(settings.coachVoiceEnabled) { mutableStateOf(settings.coachVoiceEnabled) }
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

            CoachToggleRow("Voice", "Spoken on-device Coach commentary", voice) { voice = it }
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
