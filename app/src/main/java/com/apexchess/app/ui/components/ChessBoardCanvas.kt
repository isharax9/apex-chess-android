package com.apexchess.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.Piece
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.data.preferences.BoardPalette
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.WinProbability
import com.apexchess.app.ui.components.ChessPieceRenderer.drawPiece
import com.apexchess.app.ui.theme.ApexColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class SquareBadge(
    val square: Int,
    val classification: MoveClassification
)

/**
 * Interactive 8x8 Jetpack Compose chessboard supporting tap-to-move, drag-and-drop,
 * legal move hints, check glow, directional arrows, move-classification badges, and promotion selection.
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
    lastMoveFrom: Int? = null,
    lastMoveTo: Int? = null,
    hintSquare: Int? = null,
    arrows: List<BoardArrow> = emptyList(),
    badge: SquareBadge? = null,
    allowedMoverColor: PieceColor? = null,
    onMoveSelected: (ChessMove) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSquare by remember(board.zobristHash) { mutableStateOf<Int?>(null) }
    var draggingSquare by remember(board.zobristHash) { mutableStateOf<Int?>(null) }
    var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
    var pendingPromotions by remember { mutableStateOf<List<ChessMove>?>(null) }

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

    fun tryDispatchMove(from: Int, to: Int) {
        val matching = legalMoves.filter { it.from == from && it.to == to }
        if (matching.isEmpty()) return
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
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, ApexColors.Border, RoundedCornerShape(8.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(board.zobristHash, flipped, interactive, allowedMoverColor, autoQueen) {
                    detectTapGestures { offset ->
                        if (!canControlSide()) return@detectTapGestures
                        val tappedSq = offsetToSquare(offset, size.width.toFloat()) ?: return@detectTapGestures
                        val currentSel = selectedSquare
                        if (currentSel != null) {
                            val hasMove = legalMoves.any { it.from == currentSel && it.to == tappedSq }
                            if (hasMove) {
                                tryDispatchMove(currentSel, tappedSq)
                                return@detectTapGestures
                            }
                        }
                        val piece = board.pieceAt(tappedSq)
                        selectedSquare = if (piece != null && piece.color == board.sideToMove) {
                            if (currentSel == tappedSq) null else tappedSq
                        } else {
                            null
                        }
                    }
                }
                .pointerInput(board.zobristHash, flipped, interactive, allowedMoverColor, autoQueen) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            if (!canControlSide()) return@detectDragGestures
                            val sq = offsetToSquare(startOffset, size.width.toFloat()) ?: return@detectDragGestures
                            val piece = board.pieceAt(sq)
                            if (piece != null && piece.color == board.sideToMove) {
                                draggingSquare = sq
                                selectedSquare = sq
                                dragPointerOffset = startOffset
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (draggingSquare != null) {
                                change.consume()
                                dragPointerOffset += dragAmount
                            }
                        },
                        onDragEnd = {
                            val from = draggingSquare
                            draggingSquare = null
                            if (from != null) {
                                val target = offsetToSquare(dragPointerOffset, size.width.toFloat())
                                if (target != null && target != from) {
                                    tryDispatchMove(from, target)
                                }
                            }
                        },
                        onDragCancel = {
                            draggingSquare = null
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

            // 1. Squares & Highlights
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

                    if (sq == lastMoveFrom) {
                        drawRect(color = hlFrom.copy(alpha = 0.55f), topLeft = topLeft, size = Size(sqPx, sqPx))
                    } else if (sq == lastMoveTo) {
                        drawRect(color = hlTo.copy(alpha = 0.65f), topLeft = topLeft, size = Size(sqPx, sqPx))
                    }

                    if (sq == selectedSquare) {
                        drawRect(color = Color(0x664ADE80), topLeft = topLeft, size = Size(sqPx, sqPx))
                    }

                    if (sq == hintSquare) {
                        drawRect(color = Color(0x7738BDF8), topLeft = topLeft, size = Size(sqPx, sqPx))
                    }

                    if (sq == inCheckKingSq) {
                        val center = Offset(topLeft.x + sqPx / 2f, topLeft.y + sqPx / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xEEEF4444), Color(0x88DC2626), Color.Transparent),
                                center = center,
                                radius = sqPx * 0.65f
                            ),
                            center = center,
                            radius = sqPx * 0.65f
                        )
                    }
                }
            }

            // 2. Coordinates
            if (showCoordinates) {
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = sqPx * 0.21f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                for (i in 0 until 8) {
                    // Rank label on left edge
                    val rank = if (flipped) i else 7 - i
                    val leftSqIsLight = (((if (flipped) 7 else 0) + rank) and 1) == 1
                    textPaint.color = if (leftSqIsLight) palette.darkSquareHex.toInt() else palette.lightSquareHex.toInt()
                    drawContext.canvas.nativeCanvas.drawText(
                        "${rank + 1}",
                        sqPx * 0.08f,
                        i * sqPx + sqPx * 0.26f,
                        textPaint
                    )

                    // File label on bottom edge
                    val file = if (flipped) 7 - i else i
                    val bottomRank = if (flipped) 7 else 0
                    val bottomSqIsLight = ((file + bottomRank) and 1) == 1
                    textPaint.color = if (bottomSqIsLight) palette.darkSquareHex.toInt() else palette.lightSquareHex.toInt()
                    drawContext.canvas.nativeCanvas.drawText(
                        "${('a'.code + file).toChar()}",
                        (i + 1) * sqPx - sqPx * 0.24f,
                        8 * sqPx - sqPx * 0.09f,
                        textPaint
                    )
                }
            }

            // 3. Legal move indicators
            if (showLegalMoves && legalTargetsForSource.isNotEmpty()) {
                val uniqueTargets = legalTargetsForSource.map { it.to }.distinct()
                for (targetSq in uniqueTargets) {
                    val center = squareCenter(targetSq, flipped, sqPx)
                    val isOccupied = board.pieceAt(targetSq) != null ||
                        legalTargetsForSource.any { it.to == targetSq && it.isEnPassant }
                    if (isOccupied) {
                        drawCircle(
                            color = Color(0x55000000),
                            radius = sqPx * 0.43f,
                            center = center,
                            style = Stroke(width = sqPx * 0.09f)
                        )
                    } else {
                        drawCircle(
                            color = Color(0x48000000),
                            radius = sqPx * 0.16f,
                            center = center
                        )
                    }
                }
            }

            // 4. Static pieces (skip currently dragged square)
            for (sq in 0 until 64) {
                if (sq == draggingSquare) continue
                val piece = board.squares[sq] ?: continue
                val topLeft = squareTopLeft(sq, flipped, sqPx)
                drawPiece(piece, topLeft, sqPx)
            }

            // 5. Coaching / Analysis directional arrows
            for (arrow in arrows) {
                drawBoardArrow(arrow, flipped, sqPx)
            }

            // 6. Move classification badge anchored on destination square corner
            if (badge != null) {
                drawClassificationBadge(badge, flipped, sqPx)
            }

            // 7. Lifted dragged piece following finger
            val draggedSq = draggingSquare
            if (draggedSq != null) {
                val piece = board.squares[draggedSq]
                if (piece != null) {
                    val liftedSize = sqPx * 1.18f
                    drawPiece(
                        piece = piece,
                        topLeft = Offset(
                            dragPointerOffset.x - liftedSize / 2f,
                            dragPointerOffset.y - liftedSize * 0.62f
                        ),
                        sizePx = liftedSize
                    )
                }
            }
        }
    }

    // Promotion choice modal
    val promos = pendingPromotions
    if (promos != null) {
        val moverColor = board.sideToMove
        Dialog(onDismissRequest = { pendingPromotions = null }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.SurfaceElevated)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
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
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ApexColors.SurfaceBright)
                                    .border(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .pointerInput(move) {
                                        detectTapGestures {
                                            pendingPromotions = null
                                            selectedSquare = null
                                            onMoveSelected(move)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(52.dp)) {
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

private fun DrawScope.drawBoardArrow(arrow: BoardArrow, flipped: Boolean, sqPx: Float) {
    val start = squareCenter(arrow.from, flipped, sqPx)
    val end = squareCenter(arrow.to, flipped, sqPx)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < 1f) return

    val color = when (arrow.style) {
        ArrowStyle.BEST_MOVE -> Color(0xCC22C55E)
        ArrowStyle.THREAT -> Color(0xCCEF4444)
        ArrowStyle.HINT -> Color(0xCC38BDF8)
        ArrowStyle.USER -> Color(0xCCF59E0B)
    }

    val angle = atan2(dy.toDouble(), dx.toDouble())
    val headLen = sqPx * 0.36f
    val headHalfWidth = sqPx * 0.23f
    val shaftEnd = Offset(
        end.x - (headLen * 0.72f) * cos(angle).toFloat(),
        end.y - (headLen * 0.72f) * sin(angle).toFloat()
    )

    drawLine(
        color = color,
        start = start,
        end = shaftEnd,
        strokeWidth = sqPx * 0.16f,
        cap = StrokeCap.Round
    )

    val tip = end
    val leftWing = Offset(
        end.x - headLen * cos(angle).toFloat() + headHalfWidth * sin(angle).toFloat(),
        end.y - headLen * sin(angle).toFloat() - headHalfWidth * cos(angle).toFloat()
    )
    val rightWing = Offset(
        end.x - headLen * cos(angle).toFloat() - headHalfWidth * sin(angle).toFloat(),
        end.y - headLen * sin(angle).toFloat() + headHalfWidth * cos(angle).toFloat()
    )
    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(leftWing.x, leftWing.y)
        lineTo(rightWing.x, rightWing.y)
        close()
    }
    drawPath(head, color)
}

private fun DrawScope.drawClassificationBadge(badge: SquareBadge, flipped: Boolean, sqPx: Float) {
    val tl = squareTopLeft(badge.square, flipped, sqPx)
    val radius = sqPx * 0.21f
    val center = Offset(tl.x + sqPx - radius * 0.85f, tl.y + radius * 0.85f)
    val bgColor = Color(badge.classification.colorHex)

    drawCircle(color = Color.White, radius = radius * 1.12f, center = center)
    drawCircle(color = bgColor, radius = radius, center = center)

    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = radius * 1.15f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val textY = center.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(badge.classification.symbol, center.x, textY, paint)
}

/**
 * Animated vertical Stockfish Evaluation Bar showing White vs. Black Expected Points.
 */
@Composable
fun VerticalEvalBar(
    score: EngineScore,
    wdl: WdlScore?,
    isWhiteToMove: Boolean,
    flipped: Boolean,
    modifier: Modifier = Modifier
) {
    val targetWhiteFrac = WinProbability.evalBarWhiteFraction(score, wdl, isWhiteToMove)
    val animatedWhiteFrac by animateFloatAsState(
        targetValue = targetWhiteFrac,
        animationSpec = tween(durationMillis = 320),
        label = "evalBar"
    )

    val label = score.formatDisplay(isWhiteToMove).replace("+", "")
    val whiteAdvantage = targetWhiteFrac >= 0.5f

    Box(
        modifier = modifier
            .width(24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1F242B))
            .border(1.dp, ApexColors.Border, RoundedCornerShape(6.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val whiteHeight = size.height * animatedWhiteFrac
            if (!flipped) {
                // White at bottom
                drawRect(
                    color = Color(0xFFF3F4F6),
                    topLeft = Offset(0f, size.height - whiteHeight),
                    size = Size(size.width, whiteHeight)
                )
            } else {
                // White at top
                drawRect(
                    color = Color(0xFFF3F4F6),
                    topLeft = Offset.Zero,
                    size = Size(size.width, whiteHeight)
                )
            }
            // Midline tick
            drawLine(
                color = Color(0x66888888),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.5f
            )
        }

        val labelAtBottom = (whiteAdvantage && !flipped) || (!whiteAdvantage && flipped)
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = if (whiteAdvantage) Color(0xFF111827) else Color(0xFFF3F4F6),
            maxLines = 1,
            modifier = Modifier
                .align(if (labelAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(vertical = 3.dp)
        )
    }
}

/**
 * Interactive advantage timeline graph for Post-Game Review.
 * Tapping or dragging along the chart jumps straight to that ply.
 */
@Composable
fun AdvantageEvalGraph(
    whiteEpSeries: List<Double>,
    selectedPlyIndex: Int,
    classifications: List<MoveClassification>,
    onSelectPly: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (whiteEpSeries.isEmpty()) return

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF12171B))
            .border(1.dp, ApexColors.Border, RoundedCornerShape(10.dp))
            .pointerInput(whiteEpSeries.size) {
                detectTapGestures { offset ->
                    val idx = ((offset.x / size.width) * (whiteEpSeries.size - 1))
                        .toInt()
                        .coerceIn(0, whiteEpSeries.lastIndex)
                    onSelectPly(idx + 1)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val count = whiteEpSeries.size
        val stepX = if (count > 1) w / (count - 1) else w

        // White advantage fill path (from y = ep down to bottom)
        val fillPath = Path().apply {
            moveTo(0f, h)
            for (i in 0 until count) {
                val x = i * stepX
                val y = (1.0 - whiteEpSeries[i].coerceIn(0.02, 0.98)).toFloat() * h
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(fillPath, color = Color(0xFFE8ECEF))

        // Midline (0.0 equal)
        drawLine(
            color = Color(0x8864748B),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )

        // Curve stroke
        val linePath = Path().apply {
            for (i in 0 until count) {
                val x = i * stepX
                val y = (1.0 - whiteEpSeries[i].coerceIn(0.02, 0.98)).toFloat() * h
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(linePath, color = ApexColors.EmeraldPrimary, style = Stroke(width = 2.5f))

        // Key-moment dots (Blunders, Mistakes, Brilliant, Great)
        for (i in classifications.indices) {
            val c = classifications[i]
            if (c.isKeyError || c == MoveClassification.BRILLIANT || c == MoveClassification.GREAT) {
                val x = i * stepX
                val y = (1.0 - whiteEpSeries[i].coerceIn(0.02, 0.98)).toFloat() * h
                drawCircle(color = Color(c.colorHex), radius = 4.5f, center = Offset(x, y))
            }
        }

        // Current selected ply scrubber line
        if (selectedPlyIndex in 1..count) {
            val sx = (selectedPlyIndex - 1) * stepX
            drawLine(
                color = ApexColors.GoldAccent,
                start = Offset(sx, 0f),
                end = Offset(sx, h),
                strokeWidth = 3f
            )
        }
    }
}
