package com.apexchess.app.ui.screens.bots

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.core.chess.Piece
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.data.local.BotProgressEntity
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.bots.BotProfile
import com.apexchess.app.domain.bots.BotTier
import com.apexchess.app.ui.components.BotPortraitAvatar
import com.apexchess.app.ui.components.ChessPieceRenderer.drawPiece
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.CoachGuidanceStyle
import com.apexchess.app.ui.components.CoachLevelPreset
import com.apexchess.app.ui.components.CoachSessionSetupSheet
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.screens.play.PlayMode
import com.apexchess.app.ui.screens.play.TimeControl
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotSelectionScreen(
    botProgressMap: Map<String, BotProgressEntity>,
    onStartMatch: (botId: String, mode: PlayMode, color: PieceColor, timeControl: TimeControl) -> Unit,
    onApplyCoachGuidance: (CoachGuidanceStyle) -> Unit = {},
    onBack: () -> Unit = {}
) {
    var selectedTier by remember { mutableStateOf<BotTier?>(null) }
    var configuringBot by remember { mutableStateOf<BotProfile?>(null) }
    var selectedCoachTierBotId by remember { mutableStateOf("bot_nadia") }
    var showCoachSetupSheet by remember { mutableStateOf(false) }

    val defeatedCount = remember(botProgressMap) {
        botProgressMap.values.count { it.bestCrownTier > 0 }
    }

    val bots = remember(selectedTier) {
        if (selectedTier == null) BotCatalog.allBots
        else BotCatalog.allBots.filter { it.tier == selectedTier }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF282623), Color(0xFF201E1C), Color(0xFF1B1917)))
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Featured Interactive "Play with Coach" Hero Card (9 Levels + Full Session Customizer)
            item {
                val coachPresets = CoachLevelPreset.ALL
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    accentGlow = ApexColors.SkyGreat,
                    highlightedBorder = ApexColors.SkyGreat.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFF2B4C66), Color(0xFF172B3B))))
                                    .border(1.5.dp, ApexColors.SkyGreat.copy(alpha = 0.65f), RoundedCornerShape(15.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                CoachAvatarIllustration(size = 56.dp)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Play with Coach", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ApexColors.EmeraldPrimary.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "FREE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ApexColors.EmeraldPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Live voice coaching, threat & suggestion arrows, hints, and instant move feedback.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (preset in coachPresets) {
                                FilterChip(
                                    selected = selectedCoachTierBotId == preset.botId,
                                    onClick = { selectedCoachTierBotId = preset.botId },
                                    label = { Text("${preset.title} (${preset.eloLabel})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ApexColors.SkyGreat.copy(alpha = 0.28f),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Tactile3DButton(
                                onClick = {
                                    onStartMatch(selectedCoachTierBotId, PlayMode.COACH, PieceColor.WHITE, TimeControl.UNLIMITED)
                                },
                                modifier = Modifier.weight(1f),
                                height = 48.dp
                            ) {
                                Icon(Icons.Rounded.School, null, tint = Color.White, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Start Coaching", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ApexColors.SkyGreat.copy(alpha = 0.18f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ApexColors.SkyGreat.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showCoachSetupSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Tune, "Customize Coach", tint = ApexColors.SkyGreat, modifier = Modifier.size(18.dp))
                                    Text("Customize", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Section Heading + Tier Filter Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Meet the 20 Players",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedTier == null,
                            onClick = { selectedTier = null },
                            label = { Text("All (20)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                        for (tier in BotTier.entries) {
                            FilterChip(
                                selected = selectedTier == tier,
                                onClick = { selectedTier = if (selectedTier == tier) null else tier },
                                label = { Text(tier.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ApexColors.EmeraldPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // 3. Lifelike Character Portrait Bot Cards
            items(bots, key = { it.id }) { bot ->
                PortraitBotCard(
                    bot = bot,
                    progress = botProgressMap[bot.id],
                    onClick = { configuringBot = bot }
                )
            }
        }

        // Translucent Apple Liquid Glass Top Bar
        LiquidGlassTopBar(modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                    }
                    Text("Play Bots & Coach", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ApexColors.GoldAccent.copy(alpha = 0.18f),
                    modifier = Modifier.border(0.8.dp, ApexColors.GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "$defeatedCount/20",
                            style = ApexTextStyles.TabularMove,
                            color = ApexColors.GoldAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    val targetBot = configuringBot
    if (targetBot != null) {
        BotMatchSetupSheet(
            bot = targetBot,
            onDismiss = { configuringBot = null },
            onLaunch = { mode, color, tc ->
                configuringBot = null
                onStartMatch(targetBot.id, mode, color, tc)
            }
        )
    }

    if (showCoachSetupSheet) {
        CoachSessionSetupSheet(
            initialBotId = selectedCoachTierBotId,
            onDismiss = { showCoachSetupSheet = false },
            onStartCoachSession = { botId, color, tc, guidanceStyle ->
                selectedCoachTierBotId = botId
                onApplyCoachGuidance(guidanceStyle)
                onStartMatch(botId, PlayMode.COACH, color, tc)
            }
        )
    }
}

@Composable
private fun PortraitBotCard(
    bot: BotProfile,
    progress: BotProgressEntity?,
    onClick: () -> Unit
) {
    val accent = Color(bot.accentHex)
    val defeated = (progress?.bestCrownTier ?: 0) > 0

    DepthCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        accentGlow = accent,
        highlightedBorder = if (defeated) ApexColors.GoldAccent.copy(alpha = 0.45f) else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BotPortraitAvatar(
                botId = bot.id,
                size = 66.dp,
                cornerRadius = 14.dp,
                borderColor = accent.copy(alpha = 0.70f)
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = bot.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 16.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = if (bot.elo >= 3400) "3400+" else "${bot.elo}",
                            style = ApexTextStyles.TabularMove,
                            fontSize = 11.sp,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = bot.style.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = bot.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    color = ApexColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (progress != null && (progress.wins + progress.draws + progress.losses) > 0) {
                    Text(
                        text = "Record: ${progress.wins}W · ${progress.draws}D · ${progress.losses}L",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.EmeraldPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (defeated) {
                val crownColor = when (progress!!.bestCrownTier) {
                    3 -> ApexColors.GoldAccent
                    2 -> Color(0xFFCBD5E1)
                    else -> Color(0xFFD97706)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(crownColor.copy(alpha = 0.18f))
                        .border(1.dp, crownColor.copy(alpha = 0.50f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, "Defeated", tint = crownColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BotMatchSetupSheet(
    bot: BotProfile,
    onDismiss: () -> Unit,
    onLaunch: (PlayMode, PieceColor, TimeControl) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = Color(bot.accentHex)
    var colorChoice by remember { mutableStateOf("WHITE") }
    var selectedTc by remember { mutableStateOf(TimeControl.RAPID_10_0) }
    var selectedMode by remember { mutableStateOf(PlayMode.BOT) }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Character Hero Row + Speech Bubble Greeting
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BotPortraitAvatar(
                    botId = bot.id,
                    size = 78.dp,
                    cornerRadius = 18.dp,
                    borderColor = accent
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(bot.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.22f)) {
                            Text(
                                text = "${bot.elo} Elo",
                                style = ApexTextStyles.TabularMove,
                                color = accent,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF3F2EE)
                    ) {
                        Text(
                            text = "\"${bot.greeting}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF22201D),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Mode Picker
            Text("Mode", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = selectedMode == PlayMode.BOT,
                    onClick = { selectedMode = PlayMode.BOT },
                    label = { Text("Rated Bot Match") },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedMode == PlayMode.COACH,
                    onClick = { selectedMode = PlayMode.COACH },
                    label = { Text("With Coach") },
                    leadingIcon = { Icon(Icons.Rounded.School, null, Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Visual King Piece Side Picker
            Text("Play As", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SideChoiceTile("WHITE", "White", colorChoice == "WHITE", Modifier.weight(1f)) { colorChoice = "WHITE" }
                SideChoiceTile("RANDOM", "Random", colorChoice == "RANDOM", Modifier.weight(1f)) { colorChoice = "RANDOM" }
                SideChoiceTile("BLACK", "Black", colorChoice == "BLACK", Modifier.weight(1f)) { colorChoice = "BLACK" }
            }

            // Clock Picker
            Text("Time Control", style = MaterialTheme.typography.labelLarge, color = ApexColors.TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (tc in TimeControl.entries) {
                    FilterChip(
                        selected = selectedTc == tc,
                        onClick = { selectedTc = tc },
                        label = { Text(tc.label) }
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            Tactile3DButton(
                onClick = {
                    val resolved = when (colorChoice) {
                        "WHITE" -> PieceColor.WHITE
                        "BLACK" -> PieceColor.BLACK
                        else -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                    }
                    onLaunch(selectedMode, resolved, selectedTc)
                },
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp
            ) {
                Text("Play ${bot.name}", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun SideChoiceTile(
    key: String,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(if (selected) ApexColors.EmeraldPrimary.copy(alpha = 0.20f) else Color(0xFF2D2B27))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.10f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (key == "RANDOM") {
            Text("?", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        } else {
            Canvas(modifier = Modifier.size(26.dp)) {
                drawPiece(
                    Piece(PieceType.KING, if (key == "WHITE") PieceColor.WHITE else PieceColor.BLACK),
                    Offset.Zero,
                    size.width
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
    }
}
