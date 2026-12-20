package com.apexchess.app.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.apexchess.app.data.preferences.ApexAiProfile
import com.apexchess.app.ui.screens.settings.ApexAiProfileInfoDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.ui.screens.play.PlayMode
import com.apexchess.app.ui.screens.play.TimeControl
import com.apexchess.app.ui.theme.ApexColors
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * In-game matte-dark Modal Bottom Sheet consolidating secondary controls so the user
 * remains anchored on the board during active play:
 * Flip board, Take back, Draw, Resign, Copy PGN, Eval bar toggle, Board themes, Audio/Haptics,
 * and Stockfish UCI Threads/Hash tuning.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameOptionsBottomSheet(
    settings: AppSettings,
    isGameOver: Boolean,
    canTakeBack: Boolean,
    showEvalBar: Boolean,
    onDismiss: () -> Unit,
    onFlipBoard: () -> Unit,
    onTakeBack: () -> Unit,
    onOfferDraw: () -> Unit,
    onResign: () -> Unit,
    onCopyPgn: () -> Unit,
    onToggleEvalBar: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ApexColors.Surface,
        contentColor = ApexColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Game Options", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)

            // Quick tactile action buttons (min 48dp touch height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SheetActionTile(
                    icon = Icons.Rounded.SwapVert,
                    label = "Flip",
                    onClick = { onFlipBoard(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = "Undo",
                    enabled = canTakeBack && !isGameOver,
                    onClick = { onTakeBack(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.ContentCopy,
                    label = "PGN",
                    onClick = { onCopyPgn(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.Handshake,
                    label = "Draw",
                    enabled = !isGameOver,
                    onClick = { onOfferDraw(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.Flag,
                    label = "Resign",
                    enabled = !isGameOver,
                    tint = ApexColors.CrimsonBlunder,
                    onClick = { onResign(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = ApexColors.Border)

            // Board Theme Swatches
            Text("Board Theme", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (palette in BoardPalette.entries) {
                    val selected = settings.boardPalette == palette
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) ApexColors.SurfaceBright else ApexColors.Background)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ApexColors.EmeraldPrimary else ApexColors.Border,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(boardPalette = palette) } }
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.clip(RoundedCornerShape(4.dp))) {
                            Row {
                                Box(Modifier.size(16.dp).background(Color(palette.lightSquareHex)))
                                Box(Modifier.size(16.dp).background(Color(palette.darkSquareHex)))
                            }
                            Row {
                                Box(Modifier.size(16.dp).background(Color(palette.darkSquareHex)))
                                Box(Modifier.size(16.dp).background(Color(palette.lightSquareHex)))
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

            HorizontalDivider(color = ApexColors.Border)

            // Display & Tactile Switches
            SheetToggleRow("Evaluation Bar", showEvalBar, onToggleEvalBar)
            SheetToggleRow("Figurine Notation (♘f3, ♕d8#)", settings.useFigurineNotation) { v ->
                onUpdateSettings { it.copy(useFigurineNotation = v) }
            }
            SheetToggleRow("Piece Motion Trails", settings.showMoveTrails) { v ->
                onUpdateSettings { it.copy(showMoveTrails = v) }
            }
            SheetToggleRow("Move Coordinates", settings.showCoordinates) { v ->
                onUpdateSettings { it.copy(showCoordinates = v) }
            }
            SheetToggleRow("Spoken Move Announcements (TTS)", settings.announceMovesEnabled) { v ->
                onUpdateSettings { it.copy(announceMovesEnabled = v) }
            }
            SheetToggleRow("Sound Effects (44.1 kHz Wood)", settings.soundEnabled) { v ->
                onUpdateSettings { it.copy(soundEnabled = v) }
            }
            SheetToggleRow("Piece-Signature Haptics", settings.hapticsEnabled) { v ->
                onUpdateSettings { it.copy(hapticsEnabled = v) }
            }

            HorizontalDivider(color = ApexColors.Border)

            // Apex AI Engine 4 Friendly Profiles
            var infoProfile by remember { mutableStateOf<ApexAiProfile?>(null) }
            Text("Apex AI Engine Profile", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in ApexAiProfile.entries.chunked(2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (profile in row) {
                            val selected = settings.aiProfile == profile
                            val accent = Color(profile.accentHex)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) accent.copy(alpha = 0.18f) else ApexColors.Background)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else ApexColors.Border,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onUpdateSettings { it.withAiProfile(profile) } }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
                                    Text(profile.strengthLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) accent else ApexColors.TextSecondary, maxLines = 1)
                                }
                                IconButton(onClick = { infoProfile = profile }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Info, "Info", tint = ApexColors.TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            val showing = infoProfile
            if (showing != null) {
                ApexAiProfileInfoDialog(
                    profile = showing,
                    isSelected = settings.aiProfile == showing,
                    onSelect = {
                        onUpdateSettings { it.withAiProfile(showing) }
                        infoProfile = null
                    },
                    onDismiss = { infoProfile = null }
                )
            }
        }
    }
}

/**
 * In-game Modal Bottom Sheet for launching a New Game or switching Stockfish Elo / Coach / OTB
 * without navigating away from the chessboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameBottomSheet(
    currentMode: PlayMode,
    currentBotId: String,
    currentTimeControl: TimeControl,
    onDismiss: () -> Unit,
    onStartMatch: (PlayMode, String, PieceColor, TimeControl) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember { mutableStateOf(currentMode) }
    var selectedBotId by remember { mutableStateOf(currentBotId) }
    var colorChoice by remember { mutableStateOf("WHITE") }
    var selectedTc by remember { mutableStateOf(currentTimeControl) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ApexColors.Surface,
        contentColor = ApexColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Game", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)

            // Mode chips
            Text("Mode", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (mode in PlayMode.entries) {
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.label) },
                        colors = matteFilterChipColors()
                    )
                }
            }

            // Stockfish Opponent / Elo selector (for Bot & Coach modes)
            if (selectedMode != PlayMode.OTB) {
                val activeBot = BotCatalog.findById(selectedBotId)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Apex AI Opponent", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                    Text(
                        text = "${activeBot.name} · ${if (activeBot.elo >= 3400) "3400+ MAX" else "${activeBot.elo} Elo"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.EmeraldPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (bot in BotCatalog.allBots) {
                        val isSelected = bot.id == selectedBotId
                        val accent = Color(bot.accentHex)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .width(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) ApexColors.SurfaceBright else ApexColors.Background)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ApexColors.EmeraldPrimary else ApexColors.Border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedBotId = bot.id }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = bot.avatarInitials,
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = bot.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = if (bot.elo >= 3400) "MAX" else "${bot.elo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextSecondary
                            )
                        }
                    }
                }

                Text("Play As", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (opt in listOf("WHITE" to "White", "RANDOM" to "Random", "BLACK" to "Black")) {
                        FilterChip(
                            selected = colorChoice == opt.first,
                            onClick = { colorChoice = opt.first },
                            label = { Text(opt.second) },
                            colors = matteFilterChipColors()
                        )
                    }
                }
            }

            Text("Time Control", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (tc in TimeControl.entries) {
                    FilterChip(
                        selected = selectedTc == tc,
                        onClick = { selectedTc = tc },
                        label = { Text(tc.label) },
                        colors = matteFilterChipColors()
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val resolvedColor = when (colorChoice) {
                        "WHITE" -> PieceColor.WHITE
                        "BLACK" -> PieceColor.BLACK
                        else -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                    }
                    onStartMatch(selectedMode, selectedBotId, resolvedColor, selectedTc)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Start Game",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1A240E),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SheetActionTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = ApexColors.TextPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedTint = if (enabled) tint else ApexColors.TextMuted.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ApexColors.Background)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = resolvedTint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = resolvedTint)
    }
}

@Composable
private fun SheetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1A240E),
                checkedTrackColor = ApexColors.EmeraldPrimary
            )
        )
    }
}

@Composable
private fun matteFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.22f),
    selectedLabelColor = ApexColors.EmeraldPrimary,
    containerColor = ApexColors.Background,
    labelColor = ApexColors.TextSecondary
)
