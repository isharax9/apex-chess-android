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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.ui.screens.play.TimeControl
import com.apexchess.app.ui.theme.ApexColors
import kotlin.random.Random

data class CoachLevelPreset(
    val botId: String,
    val title: String,
    val eloLabel: String,
    val accentHex: Long
) {
    companion object {
        val ALL: List<CoachLevelPreset> = listOf(
            CoachLevelPreset("bot_pip", "Beginner", "250", 0xFF6EE7B7),
            CoachLevelPreset("bot_sora", "Novice", "550", 0xFF10B981),
            CoachLevelPreset("bot_nadia", "Casual", "850", 0xFF60A5FA),
            CoachLevelPreset("bot_cleo", "Intermediate", "1150", 0xFF38BDF8),
            CoachLevelPreset("bot_hana", "Club", "1400", 0xFFF59E0B),
            CoachLevelPreset("bot_amina", "Advanced", "1700", 0xFFD97706),
            CoachLevelPreset("bot_elena", "Master", "2050", 0xFFA855F7),
            CoachLevelPreset("bot_priya", "Grandmaster", "2600", 0xFFEC4899),
            CoachLevelPreset("bot_sf_max", "Apex Max", "3400+", 0xFFEF4444)
        )
    }
}

enum class CoachGuidanceStyle(
    val title: String,
    val subtitle: String,
    val teachLegalMoves: Boolean,
    val suggestionArrows: Boolean,
    val threatArrows: Boolean,
    val evalBar: Boolean,
    val moveFeedback: Boolean
) {
    FULL_GUIDANCE(
        title = "Full Guidance",
        subtitle = "Best-move arrows, threats, eval bar & live voice tips",
        teachLegalMoves = true,
        suggestionArrows = true,
        threatArrows = true,
        evalBar = true,
        moveFeedback = true
    ),
    BALANCED(
        title = "Balanced Coach",
        subtitle = "Threat warnings, eval bar & feedback—no spoiler arrows",
        teachLegalMoves = true,
        suggestionArrows = false,
        threatArrows = true,
        evalBar = true,
        moveFeedback = true
    ),
    CHALLENGE(
        title = "Challenge Mode",
        subtitle = "Minimal hints—test your own instincts with live review",
        teachLegalMoves = false,
        suggestionArrows = false,
        threatArrows = false,
        evalBar = true,
        moveFeedback = true
    );

    fun applyTo(settings: AppSettings): AppSettings = settings.copy(
        coachTeachLegalMoves = teachLegalMoves,
        coachSuggestionArrows = suggestionArrows,
        coachThreatArrows = threatArrows,
        coachEvalBar = evalBar,
        coachMoveFeedback = moveFeedback
    )
}

/**
 * Full-featured Coaching Session Customizer:
 * - 9 Coach skill tiers (Beginner 250 -> Apex Max 3400+) with live illustrated bot portraits
 * - Choose Side (White / Random / Black)
 * - Choose Clock (Unlimited / 10 min / 15 | 10 / 5 min)
 * - Choose Coach Assistance Style (Full Guidance / Balanced Coach / Challenge Mode)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachSessionSetupSheet(
    initialBotId: String = "bot_nadia",
    onDismiss: () -> Unit,
    onStartCoachSession: (
        botId: String,
        playerColor: PieceColor,
        timeControl: TimeControl,
        guidanceStyle: CoachGuidanceStyle
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedBotId by remember(initialBotId) { mutableStateOf(initialBotId) }
    var sideChoice by remember { mutableStateOf("WHITE") } // WHITE, RANDOM, BLACK
    var selectedTc by remember { mutableStateOf(TimeControl.UNLIMITED) }
    var selectedGuidance by remember { mutableStateOf(CoachGuidanceStyle.BALANCED) }

    val activeLevel = CoachLevelPreset.ALL.firstOrNull { it.botId == selectedBotId }
        ?: CoachLevelPreset.ALL[2]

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CoachAvatarIllustration(size = 52.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Coaching Session",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${activeLevel.title} (${activeLevel.eloLabel} Elo) · ${selectedGuidance.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.SkyGreat,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 1. 9 Coach Levels Carousel
            Text(
                text = "Coach Opponent Level (9 Tiers)",
                style = MaterialTheme.typography.labelLarge,
                color = ApexColors.TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (level in CoachLevelPreset.ALL) {
                    val selected = selectedBotId == level.botId
                    val accent = Color(level.accentHex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .width(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.20f) else Color(0xFF1A1816))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedBotId = level.botId }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        BotPortraitAvatar(
                            botId = level.botId,
                            size = 42.dp,
                            cornerRadius = 10.dp,
                            borderColor = if (selected) accent else Color.White.copy(alpha = 0.16f)
                        )
                        Text(
                            text = level.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else ApexColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = level.eloLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // 2. Choose Your Side
            Text(
                text = "Play As",
                style = MaterialTheme.typography.labelLarge,
                color = ApexColors.TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sides = listOf("WHITE" to "♔ White", "RANDOM" to "🎲 Random", "BLACK" to "♚ Black")
                for ((key, label) in sides) {
                    val active = sideChoice == key
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) ApexColors.EmeraldPrimary.copy(alpha = 0.20f) else Color(0xFF1A1816),
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.09f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { sideChoice = key }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else ApexColors.TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Time Control
            Text(
                text = "Clock",
                style = MaterialTheme.typography.labelLarge,
                color = ApexColors.TextSecondary,
                fontWeight = FontWeight.Bold
            )
            val clocks = listOf(
                TimeControl.UNLIMITED,
                TimeControl.RAPID_10_0,
                TimeControl.RAPID_15_10,
                TimeControl.BLITZ_5_0
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (tc in clocks) {
                    FilterChip(
                        selected = selectedTc == tc,
                        onClick = { selectedTc = tc },
                        label = { Text(tc.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexColors.SkyGreat.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // 4. Coaching Assistance Style
            Text(
                text = "Coaching Style",
                style = MaterialTheme.typography.labelLarge,
                color = ApexColors.TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (style in CoachGuidanceStyle.entries) {
                    val active = selectedGuidance == style
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) ApexColors.SkyGreat.copy(alpha = 0.16f) else Color(0xFF1A1816))
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) ApexColors.SkyGreat else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedGuidance = style }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = style.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else ApexColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = style.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ApexColors.SkyGreat else ApexColors.TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Tactile3DButton(
                onClick = {
                    val resolvedColor = when (sideChoice) {
                        "WHITE" -> PieceColor.WHITE
                        "BLACK" -> PieceColor.BLACK
                        else -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                    }
                    onDismiss()
                    onStartCoachSession(selectedBotId, resolvedColor, selectedTc, selectedGuidance)
                },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            ) {
                Icon(Icons.Rounded.School, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Start Coaching Session", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
