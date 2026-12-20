package com.apexchess.app.ui.screens.analysis

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.HorizontalEvalBar
import com.apexchess.app.ui.components.VerticalEvalBar
import com.apexchess.app.ui.theme.ApexColors

@Composable
fun AnalysisScreen(
    uiState: AnalysisUiState,
    settings: AppSettings,
    onMove: (ChessMove) -> Unit,
    onPlayPvMove: (String) -> Unit,
    onJumpToPly: (Int) -> Unit,
    onToggleEngine: () -> Unit,
    onSetMultiPv: (Int) -> Unit,
    onToggleFlip: () -> Unit,
    onToggleArrows: () -> Unit,
    onReset: () -> Unit,
    onLoadFen: (String) -> Boolean,
    onLoadPgn: (String) -> Boolean,
    onExportPgn: () -> String
) {
    val context = LocalContext.current
    var showLoadDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + Telemetry
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.gameTitle ?: "Apex AI Analysis Lab",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val top = uiState.lines.firstOrNull()
                val telemetry = if (uiState.engineEnabled && top != null) {
                    val npsK = top.nps / 1000L
                    "Depth ${top.depth}/${top.selDepth} · ${npsK}k nps · ${uiState.opening?.name ?: "Custom"}"
                } else if (uiState.opening != null) {
                    "${uiState.opening.eco} ${uiState.opening.name}"
                } else {
                    "Play any move or load FEN/PGN"
                }
                Text(
                    text = telemetry,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.EmeraldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                IconButton(onClick = onToggleEngine) {
                    Icon(
                        if (uiState.engineEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "Toggle Engine",
                        tint = if (uiState.engineEnabled) ApexColors.EmeraldPrimary else ApexColors.TextMuted
                    )
                }
                IconButton(onClick = onToggleFlip) {
                    Icon(Icons.Rounded.SwapVert, "Flip", tint = ApexColors.TextSecondary)
                }
                IconButton(onClick = { showLoadDialog = true }) {
                    Icon(Icons.AutoMirrored.Rounded.Input, "Load FEN/PGN", tint = ApexColors.TextSecondary)
                }
                IconButton(onClick = onReset) {
                    Icon(Icons.Rounded.Refresh, "Reset", tint = ApexColors.TextSecondary)
                }
            }
        }

        // Smooth 120Hz Horizontal Top Eval Bar
        HorizontalEvalBar(
            score = uiState.topScore,
            wdl = uiState.topWdl,
            isWhiteToMove = uiState.currentBoard.sideToMove == PieceColor.WHITE,
            flipped = uiState.flipped,
            resultOverride = if (uiState.currentPly == uiState.moves.size && uiState.moves.isNotEmpty()) uiState.gameResult else null
        )

        // Board + Live Eval Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                VerticalEvalBar(
                    score = uiState.topScore,
                    wdl = uiState.topWdl,
                    isWhiteToMove = uiState.currentBoard.sideToMove == PieceColor.WHITE,
                    flipped = uiState.flipped,
                    modifier = Modifier.fillMaxHeight()
                )
                ChessBoardCanvas(
                    board = uiState.currentBoard,
                    flipped = uiState.flipped,
                    interactive = true,
                    palette = settings.boardPalette,
                    showCoordinates = settings.showCoordinates,
                    showLegalMoves = settings.showLegalMoves,
                    autoQueen = settings.autoQueen,
                    hapticsEnabled = settings.hapticsEnabled,
                    hapticIntensity = settings.hapticIntensity,
                    cornerRadius = 0.dp,
                    lastMoveFrom = uiState.lastMove?.from,
                    lastMoveTo = uiState.lastMove?.to,
                    arrows = uiState.arrows,
                    onMoveSelected = onMove,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Controls: Lines selector, Arrows, Copy FEN/PGN, Prev/Next
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for (n in listOf(1, 3, 5)) {
                    FilterChip(
                        selected = uiState.multiPvCount == n,
                        onClick = { onSetMultiPv(n) },
                        label = { Text("${n}L") }
                    )
                }
                FilterChip(
                    selected = uiState.showBestArrow,
                    onClick = onToggleArrows,
                    label = { Text("Arrows") }
                )
            }
            Row {
                IconButton(onClick = { onJumpToPly(uiState.currentPly - 1) }) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, "Back", tint = ApexColors.TextPrimary)
                }
                IconButton(onClick = { onJumpToPly(uiState.currentPly + 1) }) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, "Forward", tint = ApexColors.TextPrimary)
                }
                IconButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val pgn = onExportPgn()
                    cm.setPrimaryClip(ClipData.newPlainText("Apex Chess PGN", pgn))
                    Toast.makeText(context, "PGN copied", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Rounded.ContentCopy, "Copy PGN", tint = ApexColors.TextSecondary)
                }
            }
        }

        // Live Stockfish MultiPV Lines
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.lines.isEmpty()) {
                    Text(
                        text = if (uiState.engineEnabled) "Calculating NNUE principal variations..." else "Engine paused.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextSecondary
                    )
                } else {
                    val isWhiteToMove = uiState.currentBoard.sideToMove == PieceColor.WHITE
                    for (line in uiState.lines.take(uiState.multiPvCount)) {
                        val sanPv = remember(uiState.currentBoard.zobristHash, line.pvMoves) {
                            SanFormatter.formatPvLine(uiState.currentBoard, line.pvMoves, maxPlies = 8)
                        }
                        val scoreText = line.score.formatDisplay(isWhiteToMove)
                        val whiteWinning = line.score.toWhitePerspective(isWhiteToMove).value >= 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ApexColors.Surface)
                                .clickable { line.bestMoveUci?.let(onPlayPvMove) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (whiteWinning) ApexColors.EvalBarWhite else ApexColors.EvalBarBlack
                            ) {
                                Text(
                                    text = scoreText,
                                    style = com.apexchess.app.ui.theme.ApexTextStyles.TabularMove,
                                    fontWeight = FontWeight.Bold,
                                    color = if (whiteWinning) Color(0xFF262421) else ApexColors.EvalBarWhite,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = sanPv.joinToString(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Move Strip
        if (uiState.sanMoves.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(uiState.sanMoves) { idx, san ->
                    val ply = idx + 1
                    val selected = uiState.currentPly == ply
                    val num = if (idx % 2 == 0) "${idx / 2 + 1}." else ""
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) ApexColors.EmeraldPrimary.copy(alpha = 0.22f) else ApexColors.Surface,
                        modifier = Modifier.clickable { onJumpToPly(ply) }
                    ) {
                        Text(
                            text = "$num$san",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ApexColors.EmeraldPrimary else ApexColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showLoadDialog) {
        var input by remember { mutableStateOf(uiState.currentBoard.toFen()) }
        var isPgn by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showLoadDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
                modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Load Position", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isPgn, onClick = { isPgn = false; input = uiState.currentBoard.toFen() }, label = { Text("FEN") })
                        FilterChip(selected = isPgn, onClick = { isPgn = true; input = "" }, label = { Text("PGN") })
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; err = null },
                        label = { Text(if (isPgn) "Paste PGN" else "Enter FEN") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, style = MaterialTheme.typography.labelSmall, color = ApexColors.CrimsonBlunder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showLoadDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val ok = if (isPgn) onLoadPgn(input) else onLoadFen(input)
                                if (ok) showLoadDialog = false else err = "Could not parse input."
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Load", color = Color(0xFF052E16), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
