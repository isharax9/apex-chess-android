package com.apexchess.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.GameOutcome
import com.apexchess.app.core.chess.GameTermination
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.Piece
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.ui.audio.HapticIntensity
import com.apexchess.app.ui.components.ChessPieceRenderer.drawPiece
import com.apexchess.app.ui.theme.ApexColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class SquareBadge(
    val square: Int,
    val classification: MoveClassification
)

/**
 * Interactive 8x8 Jetpack Compose chessboard supporting:
 * - Both tap-to-move and thumb-offset drag-and-drop (~1.22x lifted scale above finger + hover target outline)
 * - Smooth ~165ms ease-out piece sliding animation for taps, Stockfish replies, and undo/redo
 * - Crisp vector piece rendering (reusing [ChessPieceRenderer])
 * - Soft last-move tints, legal move dots/capture rings, check radial glow, best-move arrows, and badges
 */
@Composable
fun ChessBoardCanvas(
    board: BoardState,
    flipped: Boolean,
    interactive: Boolean,
    palette: BoardPalette = BoardPalette.EMERALD,
    showCoordinates: Boolean = true,
    showLegalMoves: Boolean = true,
    autoQueen: Boolean = false,
    hapticsEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.PRO_CRISP,
    showMoveTrails: Boolean = true,
    cornerRadius: Dp = 0.dp,
    lastMoveFrom: Int? = null,
    lastMoveTo: Int? = null,
    hintSquare: Int? = null,
    arrows: List<BoardArrow> = emptyList(),
    badge: SquareBadge? = null,
    kingOutcomeOverlay: GameOutcome? = null,
    allowedMoverColor: PieceColor? = null,
    onMoveSelected: (ChessMove) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val soundPlayer = remember(context) {
        (context.applicationContext as? ApexChessApplication)?.soundPlayer
    }

    var selectedSquare by remember(board.zobristHash) { mutableStateOf<Int?>(null) }
    var draggingSquare by remember(board.zobristHash) { mutableStateOf<Int?>(null) }
    var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
    var dragHoverSquare by remember(board.zobristHash) { mutableStateOf<Int?>(null) }
    var pendingPromotions by remember { mutableStateOf<List<ChessMove>?>(null) }

    // Track drag-dropped moves so they land crisply without re-sliding from origin
    var skipAnimationMovePair by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Smooth 120Hz piece glide + animated arrow growth + spring-pop classification badges
    val moveAnimProgress = remember { Animatable(1f) }
    val arrowAnimProgress = remember { Animatable(1f) }
    val badgePopScale = remember { Animatable(1f) }
    var animatingFrom by remember { mutableStateOf<Int?>(null) }
    var animatingTo by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(arrows) {
        if (arrows.isEmpty()) {
            arrowAnimProgress.snapTo(1f)
        } else {
            arrowAnimProgress.snapTo(0f)
            arrowAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(badge?.square, badge?.classification) {
        if (badge == null) {
            badgePopScale.snapTo(0f)
        } else {
            badgePopScale.snapTo(0.2f)
            badgePopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.48f,
                    stiffness = 460f
                )
            )
        }
    }

    LaunchedEffect(board.zobristHash, lastMoveFrom, lastMoveTo) {
        if (lastMoveFrom != null && lastMoveTo != null && board.pieceAt(lastMoveTo) != null) {
            val pair = lastMoveFrom to lastMoveTo
            if (skipAnimationMovePair == pair) {
                skipAnimationMovePair = null
                animatingFrom = null
                animatingTo = null
                moveAnimProgress.snapTo(1f)
            } else {
                animatingFrom = lastMoveFrom
                animatingTo = lastMoveTo
                moveAnimProgress.snapTo(0f)
                moveAnimProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                )
                animatingFrom = null
                animatingTo = null
            }
        } else {
            animatingFrom = null
            animatingTo = null
            moveAnimProgress.snapTo(1f)
        }
    }

    val legalMoves = remember(board.zobristHash) { MoveGenerator.generateLegalMoves(board) }
    val inCheckKingSq = remember(board.zobristHash) {
        if (MoveGenerator.isInCheck(board)) board.kingSquare(board.sideToMove) else -1
    }

    val activeSource = draggingSquare ?: selectedSquare
    val legalTargetsForSource = remember(activeSource, legalMoves) {
        if (activeSource == null) emptyList()
        else legalMoves.filter { it.from == activeSource }
    }

    fun canControlSide(): Boolean =
        interactive && (allowedMoverColor == null || allowedMoverColor == board.sideToMove)

    fun tryDispatchMove(from: Int, to: Int, viaDrag: Boolean) {
        val matching = legalMoves.filter { it.from == from && it.to == to }
        if (matching.isEmpty()) return
        if (viaDrag) skipAnimationMovePair = from to to
        if (matching.size == 1) {
            selectedSquare = null
            onMoveSelected(matching.first())
        } else {
            if (autoQueen) {
                selectedSquare = null
                onMoveSelected(matching.first { it.promotion == PieceType.QUEEN })
            } else {
                pendingPromotions = matching
            }
        }
    }

    fun offsetToSquare(offset: Offset, boardSize: Float): Int? {
        if (boardSize <= 0f) return null
        val sqSize = boardSize / 8f
        val col = (offset.x / sqSize).toInt()
        val row = (offset.y / sqSize).toInt()
        if (col !in 0..7 || row !in 0..7) return null
        val file = if (flipped) 7 - col else col
        val rank = if (flipped) row else 7 - row
        return Squares.of(file, rank)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(board.zobristHash, flipped, interactive, allowedMoverColor, autoQueen, hapticsEnabled, hapticIntensity) {
                    detectTapGestures { offset ->
                        if (!canControlSide()) return@detectTapGestures
                        val tappedSq = offsetToSquare(offset, size.width.toFloat()) ?: return@detectTapGestures
                        val currentSel = selectedSquare
                        if (currentSel != null) {
                            val hasMove = legalMoves.any { it.from == currentSel && it.to == tappedSq }
                            if (hasMove) {
                                tryDispatchMove(currentSel, tappedSq, viaDrag = false)
                                return@detectTapGestures
                            }
                        }
                        val piece = board.pieceAt(tappedSq)
                        if (piece != null && piece.color == board.sideToMove) {
                            selectedSquare = if (currentSel == tappedSq) null else tappedSq
                            if (hapticsEnabled && selectedSquare != null) {
                                soundPlayer?.playPickup(piece.type, true, hapticIntensity)
                            }
                        } else {
                            selectedSquare = null
                        }
                    }
                }
                .pointerInput(board.zobristHash, flipped, interactive, allowedMoverColor, autoQueen, hapticsEnabled, hapticIntensity) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            if (!canControlSide()) return@detectDragGestures
                            val sq = offsetToSquare(startOffset, size.width.toFloat()) ?: return@detectDragGestures
                            val piece = board.pieceAt(sq)
                            if (piece != null && piece.color == board.sideToMove) {
                                draggingSquare = sq
                                selectedSquare = sq
                                dragPointerOffset = startOffset
                                dragHoverSquare = sq
                                if (hapticsEnabled) {
                                    soundPlayer?.playPickup(piece.type, true, hapticIntensity)
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            val originSq = draggingSquare
                            if (originSq != null) {
                                change.consume()
                                dragPointerOffset += dragAmount
                                // Resolve destination from the visual lifted square slightly above thumb
                                val sqSize = size.width.toFloat() / 8f
                                val visualTargetOffset = Offset(
                                    dragPointerOffset.x,
                                    (dragPointerOffset.y - sqSize * 0.45f).coerceIn(0f, size.height.toFloat() - 1f)
                                )
                                val newHover = offsetToSquare(visualTargetOffset, size.width.toFloat())
                                if (newHover != dragHoverSquare) {
                                    dragHoverSquare = newHover
                                    if (hapticsEnabled && newHover != null && newHover != originSq) {
                                        val legalMatch = legalMoves.firstOrNull { it.from == originSq && it.to == newHover }
                                        val isCap = legalMatch?.isCapture == true
                                        soundPlayer?.playDragHover(
                                            isCaptureTarget = isCap,
                                            isLegalTarget = legalMatch != null,
                                            hapticsEnabled = true,
                                            hapticIntensity = hapticIntensity
                                        )
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            val from = draggingSquare
                            val target = dragHoverSquare
                            draggingSquare = null
                            dragHoverSquare = null
                            if (from != null && target != null && target != from) {
                                tryDispatchMove(from, target, viaDrag = true)
                            }
                        },
                        onDragCancel = {
                            draggingSquare = null
                            dragHoverSquare = null
                        }
                    )
                }
        ) {
            val boardPx = size.width
            val sqPx = boardPx / 8f

            val lightColor = Color(palette.lightSquareHex)
            val darkColor = Color(palette.darkSquareHex)
            val hlFrom = Color(palette.highlightFromHex)
            val hlTo = Color(palette.highlightToHex)

            // 1. Board squares & tactile highlights
            for (row in 0 until 8) {
                for (col in 0 until 8) {
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) row else 7 - row
                    val sq = Squares.of(file, rank)
                    val isLight = ((file + rank) and 1) == 1
                    val topLeft = Offset(col * sqPx, row * sqPx)

                    drawRect(
                        color = if (isLight) lightColor else darkColor,
                        topLeft = topLeft,
                        size = Size(sqPx, sqPx)
                    )

                    // Soft translucent last-move origin & destination tints
                    if (sq == lastMoveFrom) {
                        drawRect(color = hlFrom.copy(alpha = 0.50f), topLeft = topLeft, size = Size(sqPx, sqPx))
                    } else if (sq == lastMoveTo) {
                        drawRect(color = hlTo.copy(alpha = 0.62f), topLeft = topLeft, size = Size(sqPx, sqPx))
                    }

                    // Active selected piece square highlight
                    if (sq == selectedSquare) {
                        drawRect(color = Color(0x55F6F669), topLeft = topLeft, size = Size(sqPx, sqPx))
                    }

                    // Coach hint source square highlight
                    if (sq == hintSquare) {
                        drawRect(color = Color(0x665C8BB0), topLeft = topLeft, size = Size(sqPx, sqPx))
                    }

                    // Drag-hover destination highlight ring for precision thumb placement
                    if (draggingSquare != null && sq == dragHoverSquare && sq != draggingSquare) {
                        drawRect(
                            color = Color(0x88ECEBE8),
                            topLeft = topLeft + Offset(sqPx * 0.04f, sqPx * 0.04f),
                            size = Size(sqPx * 0.92f, sqPx * 0.92f),
                            style = Stroke(width = sqPx * 0.075f)
                        )
                    }

                    // Soft red radial glow behind checked king
                    if (sq == inCheckKingSq) {
                        val center = Offset(topLeft.x + sqPx / 2f, topLeft.y + sqPx / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xEECA3431), Color(0x88B91C1C), Color.Transparent),
                                center = center,
                                radius = sqPx * 0.64f
                            ),
                            center = center,
                            radius = sqPx * 0.64f
                        )
                    }
                }
            }

            // 2. Crisp edge coordinates
            if (showCoordinates) {
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = sqPx * 0.20f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                for (i in 0 until 8) {
                    val rank = if (flipped) i else 7 - i
                    val leftSqIsLight = (((if (flipped) 7 else 0) + rank) and 1) == 1
                    textPaint.color = if (leftSqIsLight) palette.darkSquareHex.toInt() else palette.lightSquareHex.toInt()
                    drawContext.canvas.nativeCanvas.drawText(
                        "${rank + 1}",
                        sqPx * 0.07f,
                        i * sqPx + sqPx * 0.24f,
                        textPaint
                    )

                    val file = if (flipped) 7 - i else i
                    val bottomRank = if (flipped) 7 else 0
                    val bottomSqIsLight = ((file + bottomRank) and 1) == 1
                    textPaint.color = if (bottomSqIsLight) palette.darkSquareHex.toInt() else palette.lightSquareHex.toInt()
                    drawContext.canvas.nativeCanvas.drawText(
                        "${('a'.code + file).toChar()}",
                        (i + 1) * sqPx - sqPx * 0.21f,
                        8 * sqPx - sqPx * 0.08f,
                        textPaint
                    )
                }
            }

            // 3. Legal move indicators (centered subtle dots on empty squares, hollow rings on captures)
            if (showLegalMoves && legalTargetsForSource.isNotEmpty()) {
                val uniqueTargets = legalTargetsForSource.map { it.to }.distinct()
                for (targetSq in uniqueTargets) {
                    val center = squareCenter(targetSq, flipped, sqPx)
                    val isCaptureTarget = board.pieceAt(targetSq) != null ||
                        legalTargetsForSource.any { it.to == targetSq && it.isEnPassant }
                    if (isCaptureTarget) {
                        drawCircle(
                            color = Color(0x3D000000),
                            radius = sqPx * 0.43f,
                            center = center,
                            style = Stroke(width = sqPx * 0.085f)
                        )
                    } else {
                        drawCircle(
                            color = Color(0x38000000),
                            radius = sqPx * 0.155f,
                            center = center
                        )
                    }
                }
            }

            // 4. Static pieces (skip dragged piece and currently animating destination piece)
            val animTo = if (moveAnimProgress.value < 1f) animatingTo else null
            for (sq in 0 until 64) {
                if (sq == draggingSquare || sq == animTo) continue
                val piece = board.squares[sq] ?: continue
                val topLeft = squareTopLeft(sq, flipped, sqPx)
                drawPiece(piece, topLeft, sqPx)
            }

            // 5. Smoothly sliding animated piece (~165ms ease-out) + subtle motion trail
            val aFrom = animatingFrom
            val aTo = animTo
            if (aFrom != null && aTo != null) {
                val movingPiece = board.squares[aTo]
                if (movingPiece != null) {
                    val startTl = squareTopLeft(aFrom, flipped, sqPx)
                    val endTl = squareTopLeft(aTo, flipped, sqPx)
                    val t = moveAnimProgress.value
                    val currentTl = Offset(
                        x = startTl.x + (endTl.x - startTl.x) * t,
                        y = startTl.y + (endTl.y - startTl.y) * t
                    )
                    if (showMoveTrails && t > 0.05f && t < 0.96f) {
                        val startCenter = Offset(startTl.x + sqPx / 2f, startTl.y + sqPx / 2f)
                        val curCenter = Offset(currentTl.x + sqPx / 2f, currentTl.y + sqPx / 2f)
                        val fadeAlpha = (1f - t) * 0.42f
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color(0xFFECEBE8).copy(alpha = fadeAlpha)),
                                start = startCenter,
                                end = curCenter
                            ),
                            start = startCenter,
                            end = curCenter,
                            strokeWidth = sqPx * 0.34f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Subtle 120Hz physical move lift arc (piece rises slightly mid-flight & casts soft shadow)
                    val liftFactor = 1f + (sin(t * Math.PI).toFloat() * 0.13f)
                    val liftedPx = sqPx * liftFactor
                    val liftOffset = (liftedPx - sqPx) / 2f
                    if (t in 0.02f..0.98f) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.20f * sin(t * Math.PI).toFloat()),
                            radius = sqPx * 0.36f,
                            center = Offset(currentTl.x + sqPx / 2f, currentTl.y + sqPx * 0.62f)
                        )
                    }
                    drawPiece(
                        piece = movingPiece,
                        topLeft = Offset(currentTl.x - liftOffset, currentTl.y - liftOffset - sqPx * 0.08f * sin(t * Math.PI).toFloat()),
                        sizePx = liftedPx
                    )
                }
            }

            // 6. Animated Apex AI suggestion / threat / hint arrows (with 90-degree L-shaped knight arrows!)
            val arrowT = arrowAnimProgress.value
            for (arrow in arrows) {
                drawBoardArrow(arrow, flipped, sqPx, arrowT)
            }

            // 7. Spring-pop move classification badge on destination square corner
            if (badge != null && moveAnimProgress.value >= 0.80f && badgePopScale.value > 0.05f) {
                drawClassificationBadge(badge, flipped, sqPx, badgePopScale.value)
            }

            // 7b. Floating Winner / Checkmate king callout badges when a game finishes
            if (kingOutcomeOverlay != null && kingOutcomeOverlay.isOver && moveAnimProgress.value >= 0.95f) {
                drawKingOutcomeBadges(board, kingOutcomeOverlay, flipped, sqPx)
            }

            // 8. Lifted dragged piece (~1.22x scale, offset above thumb so destination stays visible)
            val draggedSq = draggingSquare
            if (draggedSq != null) {
                val piece = board.squares[draggedSq]
                if (piece != null) {
                    val liftedSize = sqPx * 1.22f
                    // Soft translucent touch-target ring under lifted piece
                    drawCircle(
                        color = Color(0x28000000),
                        radius = liftedSize * 0.42f,
                        center = Offset(dragPointerOffset.x, dragPointerOffset.y - sqPx * 0.45f)
                    )
                    drawPiece(
                        piece = piece,
                        topLeft = Offset(
                            dragPointerOffset.x - liftedSize / 2f,
                            dragPointerOffset.y - sqPx * 0.45f - liftedSize / 2f
                        ),
                        sizePx = liftedSize
                    )
                }
            }
        }
    }

    // Matte-dark Promotion Picker Dialog
    val promos = pendingPromotions
    if (promos != null) {
        val moverColor = board.sideToMove
        Dialog(onDismissRequest = { pendingPromotions = null }) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Promote Pawn",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (type in PieceType.PROMOTIONS) {
                            val move = promos.first { it.promotion == type }
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.SurfaceBright)
                                    .border(1.dp, ApexColors.Border, RoundedCornerShape(10.dp))
                                    .pointerInput(move) {
                                        detectTapGestures {
                                            pendingPromotions = null
                                            selectedSquare = null
                                            onMoveSelected(move)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(50.dp)) {
                                    drawPiece(Piece(type, moverColor), Offset.Zero, size.width)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun squareTopLeft(sq: Int, flipped: Boolean, sqPx: Float): Offset {
    val file = Squares.fileOf(sq)
    val rank = Squares.rankOf(sq)
    val col = if (flipped) 7 - file else file
    val row = if (flipped) rank else 7 - rank
    return Offset(col * sqPx, row * sqPx)
}

private fun squareCenter(sq: Int, flipped: Boolean, sqPx: Float): Offset {
    val tl = squareTopLeft(sq, flipped, sqPx)
    return Offset(tl.x + sqPx / 2f, tl.y + sqPx / 2f)
}

private fun DrawScope.drawBoardArrow(
    arrow: BoardArrow,
    flipped: Boolean,
    sqPx: Float,
    animProgress: Float = 1f
) {
    val t = animProgress.coerceIn(0.01f, 1f)
    val start = squareCenter(arrow.from, flipped, sqPx)
    val end = squareCenter(arrow.to, flipped, sqPx)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < 1f) return

    val color = when (arrow.style) {
        ArrowStyle.BEST_MOVE -> Color(0xCC81B64C)
        ArrowStyle.THREAT -> Color(0xCCDC3F3B)
        ArrowStyle.HINT -> Color(0xCC58B2DC)
        ArrowStyle.USER -> Color(0xCCF0A500)
    }

    val df = kotlin.math.abs(Squares.fileOf(arrow.to) - Squares.fileOf(arrow.from))
    val dr = kotlin.math.abs(Squares.rankOf(arrow.to) - Squares.rankOf(arrow.from))
    val isKnightMove = (df == 1 && dr == 2) || (df == 2 && dr == 1)

    val strokeW = sqPx * 0.165f
    val headLen = sqPx * 0.36f
    val headHalfWidth = sqPx * 0.24f

    if (isKnightMove) {
        // 90-degree L-shaped bent arrow: travel 2 squares first, then turn 90 degrees for the 1-square leg
        val elbow = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
            Offset(end.x, start.y)
        } else {
            Offset(start.x, end.y)
        }
        val leg1Len = hypot((elbow.x - start.x).toDouble(), (elbow.y - start.y).toDouble()).toFloat()
        val leg2Len = hypot((end.x - elbow.x).toDouble(), (end.y - elbow.y).toDouble()).toFloat()
        val totalLen = (leg1Len + leg2Len).coerceAtLeast(1f)
        val drawnLen = totalLen * t

        val leg2Angle = atan2((end.y - elbow.y).toDouble(), (end.x - elbow.x).toDouble())
        val shaftEndFinal = Offset(
            end.x - (headLen * 0.72f) * cos(leg2Angle).toFloat(),
            end.y - (headLen * 0.72f) * sin(leg2Angle).toFloat()
        )

        if (drawnLen <= leg1Len) {
            val f1 = (drawnLen / leg1Len.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val cur = Offset(start.x + (elbow.x - start.x) * f1, start.y + (elbow.y - start.y) * f1)
            drawLine(color = color, start = start, end = cur, strokeWidth = strokeW, cap = StrokeCap.Round)
        } else {
            val rem = drawnLen - leg1Len
            val f2 = (rem / leg2Len.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val curEnd = Offset(elbow.x + (shaftEndFinal.x - elbow.x) * f2, elbow.y + (shaftEndFinal.y - elbow.y) * f2)
            val lPath = Path().apply {
                moveTo(start.x, start.y)
                lineTo(elbow.x, elbow.y)
                lineTo(curEnd.x, curEnd.y)
            }
            drawPath(
                path = lPath,
                color = color,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            )
            if (f2 > 0.35f) {
                val tipCur = Offset(elbow.x + (end.x - elbow.x) * f2, elbow.y + (end.y - elbow.y) * f2)
                drawArrowHead(tipCur, leg2Angle, headLen, headHalfWidth, color)
            }
        }
        return
    }

    val angle = atan2(dy.toDouble(), dx.toDouble())
    val curTip = Offset(start.x + dx * t, start.y + dy * t)
    val shaftEnd = Offset(
        curTip.x - (headLen * 0.72f) * cos(angle).toFloat(),
        curTip.y - (headLen * 0.72f) * sin(angle).toFloat()
    )

    drawLine(
        color = color,
        start = start,
        end = shaftEnd,
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    if (t > 0.22f) {
        drawArrowHead(curTip, angle, headLen, headHalfWidth, color)
    }
}

private fun DrawScope.drawArrowHead(
    tip: Offset,
    angle: Double,
    headLen: Float,
    headHalfWidth: Float,
    color: Color
) {
    val leftWing = Offset(
        tip.x - headLen * cos(angle).toFloat() + headHalfWidth * sin(angle).toFloat(),
        tip.y - headLen * sin(angle).toFloat() - headHalfWidth * cos(angle).toFloat()
    )
    val rightWing = Offset(
        tip.x - headLen * cos(angle).toFloat() - headHalfWidth * sin(angle).toFloat(),
        tip.y - headLen * sin(angle).toFloat() + headHalfWidth * cos(angle).toFloat()
    )
    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(leftWing.x, leftWing.y)
        lineTo(rightWing.x, rightWing.y)
        close()
    }
    drawPath(head, color)
}

private fun DrawScope.drawClassificationBadge(
    badge: SquareBadge,
    flipped: Boolean,
    sqPx: Float,
    popScale: Float = 1f
) {
    val tl = squareTopLeft(badge.square, flipped, sqPx)
    val baseRadius = sqPx * 0.20f
    val radius = baseRadius * popScale
    val center = Offset(tl.x + sqPx - baseRadius * 0.85f, tl.y + baseRadius * 0.85f)
    val bgColor = Color(badge.classification.colorHex)

    drawCircle(color = Color.Black.copy(alpha = 0.30f), radius = radius * 1.18f, center = Offset(center.x, center.y + 2f))
    drawCircle(color = Color(0xFFECEBE8), radius = radius * 1.12f, center = center)
    drawCircle(color = bgColor, radius = radius, center = center)

    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = radius * 1.12f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val textY = center.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(badge.classification.symbol, center.x, textY, paint)
}

private fun DrawScope.drawKingOutcomeBadges(
    board: BoardState,
    outcome: GameOutcome,
    flipped: Boolean,
    sqPx: Float
) {
    val whiteKingSq = board.kingSquare(PieceColor.WHITE)
    val blackKingSq = board.kingSquare(PieceColor.BLACK)

    fun drawKingPill(sq: Int, label: String, symbol: String, bgArgb: Int, textArgb: Int) {
        if (sq < 0) return
        val tl = squareTopLeft(sq, flipped, sqPx)
        val badgeRadius = sqPx * 0.21f
        val cx = tl.x + sqPx - badgeRadius * 0.8f
        val cy = tl.y + badgeRadius * 0.8f

        // Corner circular icon badge on king square
        drawCircle(color = Color(0xFFECEBE8), radius = badgeRadius * 1.12f, center = Offset(cx, cy))
        drawCircle(color = Color(bgArgb), radius = badgeRadius, center = Offset(cx, cy))
        val symPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = textArgb
            textSize = badgeRadius * 1.25f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val symY = cy - (symPaint.descent() + symPaint.ascent()) / 2f
        drawContext.canvas.nativeCanvas.drawText(symbol, cx, symY, symPaint)

        // Floating pill label cleanly anchored above or below the king square without clipping board edges
        val pillPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = textArgb
            textSize = sqPx * 0.23f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val textW = pillPaint.measureText(label)
        val pillW = textW + sqPx * 0.34f
        val pillH = sqPx * 0.38f
        val pillX = (tl.x + sqPx / 2f - pillW / 2f).coerceIn(4f, size.width - pillW - 4f)
        val pillY = if (tl.y > pillH + 6f) tl.y - pillH - 2f else tl.y + sqPx + 2f

        val bgPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = bgArgb
        }
        val rect = android.graphics.RectF(pillX, pillY, pillX + pillW, pillY + pillH)
        drawContext.canvas.nativeCanvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, bgPaint)
        val labelY = rect.centerY() - (pillPaint.descent() + pillPaint.ascent()) / 2f
        drawContext.canvas.nativeCanvas.drawText(label, rect.centerX(), labelY, pillPaint)
    }

    when (outcome.winner) {
        PieceColor.WHITE -> {
            drawKingPill(whiteKingSq, "Winner", "♛", 0xFF81B64C.toInt(), android.graphics.Color.WHITE)
            val loserLabel = if (outcome.termination == GameTermination.CHECKMATE) "Checkmate" else "Defeat"
            val loserSym = if (outcome.termination == GameTermination.CHECKMATE) "#" else "×"
            drawKingPill(blackKingSq, loserLabel, loserSym, 0xFFCA3431.toInt(), android.graphics.Color.WHITE)
        }
        PieceColor.BLACK -> {
            drawKingPill(blackKingSq, "Winner", "♛", 0xFF81B64C.toInt(), android.graphics.Color.WHITE)
            val loserLabel = if (outcome.termination == GameTermination.CHECKMATE) "Checkmate" else "Defeat"
            val loserSym = if (outcome.termination == GameTermination.CHECKMATE) "#" else "×"
            drawKingPill(whiteKingSq, loserLabel, loserSym, 0xFFCA3431.toInt(), android.graphics.Color.WHITE)
        }
        null -> {
            drawKingPill(whiteKingSq, "Draw", "½", 0xFF7D7B76.toInt(), android.graphics.Color.WHITE)
            drawKingPill(blackKingSq, "Draw", "½", 0xFF7D7B76.toInt(), android.graphics.Color.WHITE)
        }
    }
}
