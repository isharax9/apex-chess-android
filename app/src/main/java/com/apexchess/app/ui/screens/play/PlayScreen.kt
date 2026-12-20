package com.apexchess.app.ui.screens.play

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.components.VerticalEvalBar
import com.apexchess.app.ui.theme.ApexColors

@Composable
fun PlayScreen(
    uiState: PlayUiState,
    settings: AppSettings,
    onMove: (ChessMove) -> Unit,
    onHint: () -> Unit,
    onTakeBack: () -> Unit,
    onShowFollowUp: () -> Unit,
    onJumpToPly: (Int) -> Unit,
    onFlip: () -> Unit,
    onResign: () -> Unit,
    onDraw: () -> Unit,
    onRematch: () -> Unit,
    onReviewGame: (Long) -> Unit,
    onBack: () -> Unit
) {
    val showEvalBar = uiState.mode == PlayMode.COACH || settings.showEvalBarInBotGames
    val topColor = if (uiState.flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite

    val moveListState = rememberLazyListState()
    LaunchedEffect(uiState.sanMoves.size) {
        if (uiState.sanMoves.isNotEmpty()) {
            moveListState.animateScrollToItem(uiState.sanMoves.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ApexColors.TextPrimary)
                }
                Column {
                    Text(
                        text = when (uiState.mode) {
                            PlayMode.BOT -> "vs ${uiState.bot.name}"
                            PlayMode.COACH -> "Coach · vs ${uiState.bot.name}"
                            PlayMode.OTB -> "Pass & Play"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    if (uiState.opening != null) {
                        Text(
                            text = "${uiState.opening.eco} ${uiState.opening.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.EmeraldPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onFlip) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Flip Board", tint = ApexColors.TextSecondary)
                }
                IconButton(onClick = onRematch) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Restart", tint = ApexColors.TextSecondary)
                }
            }
        }

        // Bot chat quip pill (non-intrusive)
        if (uiState.mode != PlayMode.OTB && !uiState.botQuip.isNullOrBlank() && uiState.mode == PlayMode.BOT) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ApexColors.SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = "${uiState.bot.name}: \"${uiState.botQuip}\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Top Player Strip
        PlayerBannerRow(
            name = playerNameForColor(uiState, topColor),
            eloLabel = playerEloForColor(uiState, topColor),
            color = topColor,
            capturedFromOpponent = uiState.displayedBoard.missingPiecesOf(topColor.opposite),
            materialAdvantage = materialAdvantageFor(uiState.displayedBoard.materialDiffForWhite(), topColor),
            clockMs = if (uiState.timeControl != TimeControl.UNLIMITED) {
                if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs
            } else null,
            isActiveTurn = !uiState.outcome.isOver && uiState.liveBoard.sideToMove == topColor,
            isThinking = uiState.isBotThinking && uiState.liveBoard.sideToMove == topColor
        )

        // Chessboard + optional Eval Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showEvalBar) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VerticalEvalBar(
                            score = uiState.currentEvalScore,
                            wdl = uiState.currentWdl,
                            isWhiteToMove = uiState.liveBoard.sideToMove == PieceColor.WHITE,
                            flipped = uiState.flipped,
                            modifier = Modifier.fillMaxHeight()
                        )
                        ChessBoardCanvas(
                            board = uiState.displayedBoard,
                            flipped = uiState.flipped,
                            interactive = uiState.isViewingLive && uiState.isPlayersTurn && !uiState.isBotThinking,
                            palette = settings.boardPalette,
                            showCoordinates = settings.showCoordinates,
                            showLegalMoves = settings.showLegalMoves,
                            autoQueen = settings.autoQueen,
                            lastMoveFrom = uiState.lastMoveShown?.from,
                            lastMoveTo = uiState.lastMoveShown?.to,
                            hintSquare = uiState.activeHint?.highlightSquare,
                            arrows = uiState.arrows,
                            badge = uiState.squareBadge,
                            allowedMoverColor = if (uiState.mode == PlayMode.OTB) null else uiState.playerColor,
                            onMoveSelected = onMove,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                ChessBoardCanvas(
                    board = uiState.displayedBoard,
                    flipped = uiState.flipped,
                    interactive = uiState.isViewingLive && uiState.isPlayersTurn && !uiState.isBotThinking,
                    palette = settings.boardPalette,
                    showCoordinates = settings.showCoordinates,
                    showLegalMoves = settings.showLegalMoves,
                    autoQueen = settings.autoQueen,
                    lastMoveFrom = uiState.lastMoveShown?.from,
                    lastMoveTo = uiState.lastMoveShown?.to,
                    hintSquare = uiState.activeHint?.highlightSquare,
                    arrows = uiState.arrows,
                    badge = uiState.squareBadge,
                    allowedMoverColor = if (uiState.mode == PlayMode.OTB) null else uiState.playerColor,
                    onMoveSelected = onMove,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Player Strip
        PlayerBannerRow(
            name = playerNameForColor(uiState, bottomColor),
            eloLabel = playerEloForColor(uiState, bottomColor),
            color = bottomColor,
            capturedFromOpponent = uiState.displayedBoard.missingPiecesOf(bottomColor.opposite),
            materialAdvantage = materialAdvantageFor(uiState.displayedBoard.materialDiffForWhite(), bottomColor),
            clockMs = if (uiState.timeControl != TimeControl.UNLIMITED) {
                if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs
            } else null,
            isActiveTurn = !uiState.outcome.isOver && uiState.liveBoard.sideToMove == bottomColor,
            isThinking = uiState.isBotThinking && uiState.liveBoard.sideToMove == bottomColor
        )

        // Horizontal SAN Move Strip
        if (uiState.sanMoves.isNotEmpty()) {
            LazyRow(
                state = moveListState,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(uiState.sanMoves) { idx, san ->
                    val ply = idx + 1
                    val isSelected = uiState.viewingPly == ply
                    val moveNum = if (idx % 2 == 0) "${idx / 2 + 1}." else ""
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) ApexColors.EmeraldPrimary.copy(alpha = 0.22f) else ApexColors.Surface,
                        modifier = Modifier.clickable { onJumpToPly(ply) }
                    ) {
                        Text(
                            text = "$moveNum$san",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) ApexColors.EmeraldPrimary else ApexColors.TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Live Coach Card (Play with Coach mode)
        if (uiState.mode == PlayMode.COACH && !uiState.outcome.isOver) {
            CoachLivePanel(
                uiState = uiState,
                onHint = onHint,
                onTakeBack = onTakeBack,
                onShowFollowUp = onShowFollowUp
            )
        }

        // Game Over Card with Instant "Game Review" Button
        if (uiState.outcome.isOver) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val resultTitle = when (uiState.outcome.winner) {
                        PieceColor.WHITE -> "White Wins (${uiState.outcome.pgnResult})"
                        PieceColor.BLACK -> "Black Wins (${uiState.outcome.pgnResult})"
                        null -> "Draw (${uiState.outcome.pgnResult})"
                    }
                    Text(
                        text = "$resultTitle · ${uiState.outcome.termination.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    if (!uiState.botQuip.isNullOrBlank()) {
                        Text(
                            text = "${uiState.bot.name}: \"${uiState.botQuip}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.savedGameId != null) {
                            Button(
                                onClick = { onReviewGame(uiState.savedGameId) },
                                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Icon(Icons.Rounded.AutoGraph, null, tint = Color(0xFF052E16), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Game Review", color = Color(0xFF052E16), fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onRematch,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Rematch")
                        }
                    }
                }
            }
        } else {
            // In-Game Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.mode != PlayMode.COACH) {
                    OutlinedButton(
                        onClick = onHint,
                        enabled = uiState.isPlayersTurn && !uiState.isBotThinking,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Lightbulb, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hint", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onTakeBack,
                        enabled = uiState.moves.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Undo", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onDraw,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Handshake, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Draw", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResign,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Flag, null, Modifier.size(16.dp), tint = ApexColors.CrimsonBlunder)
                    Spacer(Modifier.width(4.dp))
                    Text("Resign", color = ApexColors.CrimsonBlunder, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CoachLivePanel(
    uiState: PlayUiState,
    onHint: () -> Unit,
    onTakeBack: () -> Unit,
    onShowFollowUp: () -> Unit
) {
    val feedback = uiState.coachFeedback
    val hint = uiState.activeHint
    val accentColor = when {
        hint != null -> Color(0xFF38BDF8)
        feedback != null -> Color(feedback.classification.colorHex)
        else -> ApexColors.GoldAccent
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = feedback?.classification?.symbol ?: "C",
                            color = accentColor,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = when {
                            uiState.isCoachEvaluating -> "Coach is analyzing your move..."
                            hint != null -> "Coach Hint (${hint.level.name.replace('_', ' ')})"
                            feedback != null -> feedback.headline
                            else -> "Coach Ready"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                }
                if (uiState.isCoachEvaluating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = ApexColors.EmeraldPrimary
                    )
                }
            }

            Text(
                text = when {
                    hint != null -> hint.message
                    feedback != null -> feedback.explanation
                    else -> "Make a move and I'll evaluate it live with Stockfish—or tap Hint anytime for a progressive clue."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ApexColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onHint,
                    enabled = uiState.isPlayersTurn && !uiState.isBotThinking,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Lightbulb, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when (uiState.nextHintLevel) {
                            com.apexchess.app.domain.coach.HintLevel.IDEA -> "Hint"
                            com.apexchess.app.domain.coach.HintLevel.PIECE -> "Piece"
                            com.apexchess.app.domain.coach.HintLevel.EXACT_MOVE -> "Best Move"
                        },
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onTakeBack,
                    enabled = uiState.moves.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (feedback?.canRetry == true) "Retry" else "Take Back", maxLines = 1)
                }

                if (feedback != null && feedback.refutationPvUci.isNotEmpty() && feedback.canRetry) {
                    OutlinedButton(
                        onClick = onShowFollowUp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Follow-Up", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerBannerRow(
    name: String,
    eloLabel: String?,
    color: PieceColor,
    capturedFromOpponent: List<PieceType>,
    materialAdvantage: Int,
    clockMs: Long?,
    isActiveTurn: Boolean,
    isThinking: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActiveTurn) ApexColors.SurfaceElevated else ApexColors.Surface)
            .border(
                1.dp,
                if (isActiveTurn) ApexColors.EmeraldPrimary.copy(alpha = 0.55f) else ApexColors.Border,
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (color == PieceColor.WHITE) Color(0xFFF8FAFC) else Color(0xFF1E293B))
                    .border(1.dp, ApexColors.Border, CircleShape)
            )
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextPrimary
                    )
                    if (eloLabel != null) {
                        Text(
                            text = eloLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.TextMuted
                        )
                    }
                    if (isThinking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp,
                            color = ApexColors.EmeraldPrimary
                        )
                    }
                }
                if (capturedFromOpponent.isNotEmpty() || materialAdvantage > 0) {
                    val symbols = capturedFromOpponent.joinToString("") { capturedSymbol(it) }
                    val adv = if (materialAdvantage > 0) " +$materialAdvantage" else ""
                    Text(
                        text = "$symbols$adv",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (clockMs != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isActiveTurn) ApexColors.EmeraldPrimary.copy(alpha = 0.2f) else ApexColors.SurfaceBright
            ) {
                Text(
                    text = formatClock(clockMs),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (clockMs < 30_000L) ApexColors.CrimsonBlunder else ApexColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun playerNameForColor(state: PlayUiState, color: PieceColor): String = when {
    state.mode == PlayMode.OTB -> if (color == PieceColor.WHITE) "White" else "Black"
    state.playerColor == color -> "You"
    else -> state.bot.name
}

private fun playerEloForColor(state: PlayUiState, color: PieceColor): String? = when {
    state.mode == PlayMode.OTB -> null
    state.playerColor == color -> null
    else -> "(${state.bot.elo})"
}

private fun materialAdvantageFor(whiteDiff: Int, color: PieceColor): Int =
    if (color == PieceColor.WHITE) whiteDiff else -whiteDiff

private fun capturedSymbol(type: PieceType): String = when (type) {
    PieceType.QUEEN -> "♛"
    PieceType.ROOK -> "♜"
    PieceType.BISHOP -> "♝"
    PieceType.KNIGHT -> "♞"
    PieceType.PAWN -> "♟"
    PieceType.KING -> ""
}

private fun formatClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (ms < 10_000L) {
        val tenths = (ms % 1000L) / 100L
        String.format("%d:%02d.%d", mins, secs, tenths)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}
