package com.apexchess.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.apexchess.app.core.chess.Piece
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType

/**
 * Original high-DPI vector Staunton chess piece renderer drawn onto a 0..100 normalized coordinate space.
 * Crisp at any screen density (500+ PPI) with subtle drop shadows and contrasting detail lines.
 */
object ChessPieceRenderer {

    private val WhiteFill = Color(0xFFFAF9F5)
    private val WhiteStroke = Color(0xFF1A1E24)
    private val WhiteDetail = Color(0xFF2B313B)

    private val BlackFill = Color(0xFF20252D)
    private val BlackStroke = Color(0xFF0A0D10)
    private val BlackDetail = Color(0xFFD6DCE5)

    private val DropShadow = Color(0x33000000)

    fun DrawScope.drawPiece(
        piece: Piece,
        topLeft: Offset,
        sizePx: Float,
        alpha: Float = 1f
    ) {
        val scale = sizePx / 100f
        val fill = if (piece.color == PieceColor.WHITE) WhiteFill else BlackFill
        val stroke = if (piece.color == PieceColor.WHITE) WhiteStroke else BlackStroke
        val detail = if (piece.color == PieceColor.WHITE) WhiteDetail else BlackDetail

        withTransform({
            translate(left = topLeft.x, top = topLeft.y)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            val outline = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val fine = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Soft ground shadow
            drawOval(
                color = DropShadow.copy(alpha = 0.25f * alpha),
                topLeft = Offset(18f, 83f),
                size = androidx.compose.ui.geometry.Size(64f, 10f)
            )

            when (piece.type) {
                PieceType.PAWN -> drawPawn(fill.copy(alpha = alpha), stroke.copy(alpha = alpha), detail.copy(alpha = alpha), outline, fine)
                PieceType.ROOK -> drawRook(fill.copy(alpha = alpha), stroke.copy(alpha = alpha), detail.copy(alpha = alpha), outline, fine)
                PieceType.KNIGHT -> drawKnight(fill.copy(alpha = alpha), stroke.copy(alpha = alpha), detail.copy(alpha = alpha), outline, fine)
                PieceType.BISHOP -> drawBishop(fill.copy(alpha = alpha), stroke.copy(alpha = alpha), detail.copy(alpha = alpha), outline, fine)
                PieceType.QUEEN -> drawQueen(fill.copy(alpha = alpha), stroke.copy(alpha = alpha), detail.copy(alpha = alpha), outline, fine)
                PieceType.KING -> drawKing(fill.copy(alpha = alpha), stroke.copy(alpha = alpha), detail.copy(alpha = alpha), outline, fine)
            }
        }
    }

    private fun DrawScope.drawPawn(fill: Color, stroke: Color, detail: Color, outline: Stroke, fine: Stroke) {
        val body = Path().apply {
            moveTo(26f, 85f)
            lineTo(74f, 85f)
            cubicTo(74f, 73f, 65f, 68f, 61f, 61f)
            cubicTo(59f, 56f, 58f, 50f, 62f, 46f)
            lineTo(38f, 46f)
            cubicTo(42f, 50f, 41f, 56f, 39f, 61f)
            cubicTo(35f, 68f, 26f, 73f, 26f, 85f)
            close()
        }
        drawPath(body, fill, style = Fill)
        drawPath(body, stroke, style = outline)

        // Collar ring
        val collar = Path().apply {
            moveTo(36f, 46f)
            lineTo(64f, 46f)
            lineTo(61f, 40f)
            lineTo(39f, 40f)
            close()
        }
        drawPath(collar, fill, style = Fill)
        drawPath(collar, stroke, style = outline)

        // Head sphere
        drawCircle(color = fill, radius = 13.5f, center = Offset(50f, 28f))
        drawCircle(color = stroke, radius = 13.5f, center = Offset(50f, 28f), style = outline)

        // Base accent line
        drawLine(detail, Offset(32f, 78f), Offset(68f, 78f), strokeWidth = fine.width, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawRook(fill: Color, stroke: Color, detail: Color, outline: Stroke, fine: Stroke) {
        val path = Path().apply {
            moveTo(22f, 85f)
            lineTo(78f, 85f)
            lineTo(76f, 76f)
            lineTo(67f, 72f)
            lineTo(64f, 39f)
            lineTo(72f, 33f)
            lineTo(72f, 18f)
            lineTo(62f, 18f)
            lineTo(62f, 25f)
            lineTo(55f, 25f)
            lineTo(55f, 18f)
            lineTo(45f, 18f)
            lineTo(45f, 25f)
            lineTo(38f, 25f)
            lineTo(38f, 18f)
            lineTo(28f, 18f)
            lineTo(28f, 33f)
            lineTo(36f, 39f)
            lineTo(33f, 72f)
            lineTo(24f, 76f)
            close()
        }
        drawPath(path, fill, style = Fill)
        drawPath(path, stroke, style = outline)

        drawLine(detail, Offset(36f, 39f), Offset(64f, 39f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawLine(detail, Offset(33f, 72f), Offset(67f, 72f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawLine(detail, Offset(26f, 79f), Offset(74f, 79f), strokeWidth = fine.width, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawKnight(fill: Color, stroke: Color, detail: Color, outline: Stroke, fine: Stroke) {
        val path = Path().apply {
            moveTo(24f, 85f)
            lineTo(76f, 85f)
            lineTo(74f, 75f)
            cubicTo(75f, 53f, 71f, 34f, 59f, 22f)
            lineTo(53f, 14f)
            lineTo(47f, 21f)
            cubicTo(38f, 22f, 31f, 29f, 25f, 41f)
            lineTo(22f, 50f)
            cubicTo(22f, 55f, 27f, 58f, 32f, 55f)
            lineTo(42f, 48f)
            cubicTo(45f, 47f, 47f, 50f, 44f, 55f)
            cubicTo(39f, 62f, 28f, 67f, 26f, 76f)
            close()
        }
        drawPath(path, fill, style = Fill)
        drawPath(path, stroke, style = outline)

        // Eye & nostril
        drawCircle(color = detail, radius = 2.6f, center = Offset(39f, 34f))
        drawCircle(color = detail, radius = 1.6f, center = Offset(27f, 49f))

        // Mane arc
        val mane = Path().apply {
            moveTo(57f, 27f)
            cubicTo(66f, 39f, 68f, 56f, 66f, 72f)
        }
        drawPath(mane, detail, style = fine)
        drawLine(detail, Offset(28f, 78f), Offset(72f, 78f), strokeWidth = fine.width, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawBishop(fill: Color, stroke: Color, detail: Color, outline: Stroke, fine: Stroke) {
        val body = Path().apply {
            moveTo(22f, 85f)
            lineTo(78f, 85f)
            cubicTo(74f, 76f, 64f, 73f, 59f, 67f)
            lineTo(62f, 58f)
            cubicTo(71f, 48f, 69f, 31f, 50f, 19f)
            cubicTo(31f, 31f, 29f, 48f, 38f, 58f)
            lineTo(41f, 67f)
            cubicTo(36f, 73f, 26f, 76f, 22f, 85f)
            close()
        }
        drawPath(body, fill, style = Fill)
        drawPath(body, stroke, style = outline)

        // Top finial
        drawCircle(color = fill, radius = 5.2f, center = Offset(50f, 14f))
        drawCircle(color = stroke, radius = 5.2f, center = Offset(50f, 14f), style = outline)

        // Mitre cross & collar
        drawLine(detail, Offset(50f, 32f), Offset(50f, 48f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawLine(detail, Offset(42f, 40f), Offset(58f, 40f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawLine(detail, Offset(39f, 61f), Offset(61f, 61f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawLine(detail, Offset(30f, 79f), Offset(70f, 79f), strokeWidth = fine.width, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawQueen(fill: Color, stroke: Color, detail: Color, outline: Stroke, fine: Stroke) {
        val crown = Path().apply {
            moveTo(22f, 85f)
            lineTo(78f, 85f)
            lineTo(74f, 72f)
            lineTo(84f, 32f)
            lineTo(66f, 51f)
            lineTo(66f, 24f)
            lineTo(54f, 47f)
            lineTo(50f, 20f)
            lineTo(46f, 47f)
            lineTo(34f, 24f)
            lineTo(34f, 51f)
            lineTo(16f, 32f)
            lineTo(26f, 72f)
            close()
        }
        drawPath(crown, fill, style = Fill)
        drawPath(crown, stroke, style = outline)

        // Crown pearls
        val tips = listOf(
            Offset(16f, 29f),
            Offset(34f, 21f),
            Offset(50f, 17f),
            Offset(66f, 21f),
            Offset(84f, 29f)
        )
        for (tip in tips) {
            drawCircle(color = fill, radius = 4.2f, center = tip)
            drawCircle(color = stroke, radius = 4.2f, center = tip, style = outline)
        }

        drawLine(detail, Offset(28f, 70f), Offset(72f, 70f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawLine(detail, Offset(26f, 78f), Offset(74f, 78f), strokeWidth = fine.width, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawKing(fill: Color, stroke: Color, detail: Color, outline: Stroke, fine: Stroke) {
        // Cross on top
        drawLine(stroke, Offset(50f, 8f), Offset(50f, 27f), strokeWidth = 4.4f, cap = StrokeCap.Round)
        drawLine(stroke, Offset(42f, 15f), Offset(58f, 15f), strokeWidth = 4.4f, cap = StrokeCap.Round)

        // Crown lobes
        val body = Path().apply {
            moveTo(23f, 85f)
            lineTo(77f, 85f)
            lineTo(73f, 70f)
            cubicTo(86f, 56f, 86f, 35f, 67f, 33f)
            cubicTo(59f, 32f, 54f, 36f, 50f, 42f)
            cubicTo(46f, 36f, 41f, 32f, 33f, 33f)
            cubicTo(14f, 35f, 14f, 56f, 27f, 70f)
            close()
        }
        drawPath(body, fill, style = Fill)
        drawPath(body, stroke, style = outline)

        // Center arch & bands
        drawLine(detail, Offset(50f, 42f), Offset(50f, 67f), strokeWidth = fine.width, cap = StrokeCap.Round)
        drawArc(
            color = detail,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(28f, 64f),
            size = androidx.compose.ui.geometry.Size(44f, 12f),
            style = fine
        )
        drawLine(detail, Offset(26f, 78f), Offset(74f, 78f), strokeWidth = fine.width, cap = StrokeCap.Round)
    }
}
