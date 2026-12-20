package com.apexchess.app.ui.screens.settings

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.Squares
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.theme.ApexColors

/**
 * Dedicated screen for Board Themes, Coordinates, Piece Motion Trails, and Figurine SAN Notation,
 * featuring a live interactive mini-board preview that reflects every preference immediately.
 */
@Composable
fun BoardAppearanceScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit = {}
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val previewBoard = remember {
        FenCodec.parse("r1bqkbnr/1ppp1ppp/p1n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 0 4")
    }
    val previewFrom = remember { Squares.fromAlgebraic("f1") }
    val previewTo = remember { Squares.fromAlgebraic("b5") }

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
            // 1. Live Board & Notation Preview Card
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    accentGlow = Color(settings.boardPalette.darkSquareHex)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Live Board Preview",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = settings.boardPalette.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = if (settings.useFigurineNotation) "Figurine SAN" else "Classic SAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(224.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        ) {
                            ChessBoardCanvas(
                                board = previewBoard,
                                flipped = false,
                                interactive = false,
                                palette = settings.boardPalette,
                                showCoordinates = settings.showCoordinates,
                                showLegalMoves = settings.showLegalMoves,
                                autoQueen = settings.autoQueen,
                                hapticsEnabled = false,
                                showMoveTrails = settings.showMoveTrails,
                                cornerRadius = 10.dp,
                                lastMoveFrom = previewFrom,
                                lastMoveTo = previewTo,
                                onMoveSelected = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Live Notation Strip Preview
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1D1B18),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Notation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (settings.useFigurineNotation) {
                                        "1. e4 e5  2. ♘f3 ♘c6  3. ♗b5 a6"
                                    } else {
                                        "1. e4 e5  2. Nf3 Nc6  3. Bb5 a6"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Board Theme Swatches (2 x 2 Rich Cards)
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Board Palette",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.EmeraldPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )

                        val rows = BoardPalette.entries.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (row in rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (palette in row) {
                                        BoardPaletteTile(
                                            palette = palette,
                                            selected = settings.boardPalette == palette,
                                            onSelect = {
                                                onUpdateSettings { it.copy(boardPalette = palette) }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Notation & Visual Assists
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Notation & Board Assists",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.EmeraldPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )

                        AppearanceToggleRow(
                            title = "Figurine Move Notation",
                            subtitle = "Show piece icons in move lists (♘f3, ♕d8#)",
                            checked = settings.useFigurineNotation,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(useFigurineNotation = v) } }
                        )
                        AppearanceToggleRow(
                            title = "Board Coordinates",
                            subtitle = "Display rank (1–8) and file (a–h) labels",
                            checked = settings.showCoordinates,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showCoordinates = v) } }
                        )
                        AppearanceToggleRow(
                            title = "Legal Move Dots & Rings",
                            subtitle = "Show destination hints when selecting a piece",
                            checked = settings.showLegalMoves,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showLegalMoves = v) } }
                        )
                        AppearanceToggleRow(
                            title = "Piece Motion Trails",
                            subtitle = "Subtle smooth trails during 120Hz piece slides",
                            checked = settings.showMoveTrails,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showMoveTrails = v) } }
                        )
                        AppearanceToggleRow(
                            title = "Auto-Promote to Queen",
                            subtitle = "Skip promotion picker and promote directly to Queen",
                            checked = settings.autoQueen,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(autoQueen = v) } }
                        )
                        AppearanceToggleRow(
                            title = "Eval Bar in Standard Bot Games",
                            subtitle = "Show live side evaluation meter during normal matches",
                            checked = settings.showEvalBarInBotGames,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showEvalBarInBotGames = v) } }
                        )
                    }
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
                Text(
                    text = "Board Themes & Notation",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun BoardPaletteTile(
    palette: BoardPalette,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) ApexColors.EmeraldPrimary.copy(alpha = 0.16f) else Color(0xFF211F1D))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ApexColors.EmeraldPrimary else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onSelect)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = palette.displayName.substringAfter(' '),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = palette.displayName.substringBefore(' '),
                style = MaterialTheme.typography.labelSmall,
                color = ApexColors.TextSecondary
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(ApexColors.EmeraldPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun AppearanceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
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
