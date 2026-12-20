package com.apexchess.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.WinProbability
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

/**
 * Slim matte vertical evaluation bar designed to sit flush against the left edge of the chessboard.
 * Smoothly animates toward White or Black from Stockfish's cp/M# output with zero-jitter tabular numerals.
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
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "evalBar"
    )

    val whiteScore = score.toWhitePerspective(isWhiteToMove)
    val label = if (whiteScore.isMate) {
        "M${kotlin.math.abs(whiteScore.value)}"
    } else {
        val absPawns = kotlin.math.abs(whiteScore.value) / 100.0
        if (absPawns >= 10.0) String.format("%.0f", absPawns)
        else String.format("%.1f", absPawns)
    }
    val whiteAdvantage = targetWhiteFrac >= 0.5f

    Box(
        modifier = modifier
            .width(20.dp)
            .background(ApexColors.EvalBarBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val whiteHeight = size.height * animatedWhiteFrac
            if (!flipped) {
                drawRect(
                    color = ApexColors.EvalBarWhite,
                    topLeft = Offset(0f, size.height - whiteHeight),
                    size = Size(size.width, whiteHeight)
                )
            } else {
                drawRect(
                    color = ApexColors.EvalBarWhite,
                    topLeft = Offset.Zero,
                    size = Size(size.width, whiteHeight)
                )
            }
            // Subtle center equilibrium notch
            drawLine(
                color = Color(0x557D7B76),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.2f
            )
        }

        val labelAtBottom = (whiteAdvantage && !flipped) || (!whiteAdvantage && flipped)
        Text(
            text = label,
            style = ApexTextStyles.TabularEval,
            color = if (whiteAdvantage) Color(0xFF262421) else ApexColors.EvalBarWhite,
            maxLines = 1,
            modifier = Modifier
                .align(if (labelAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(vertical = 3.dp)
        )
    }
}

/**
 * Interactive advantage timeline graph for Post-Game Review.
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
            .clip(RoundedCornerShape(8.dp))
            .background(ApexColors.EvalBarBlack)
            .border(1.dp, ApexColors.Border, RoundedCornerShape(8.dp))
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
        drawPath(fillPath, color = ApexColors.EvalBarWhite)

        drawLine(
            color = Color(0x887D7B76),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )

        val linePath = Path().apply {
            for (i in 0 until count) {
                val x = i * stepX
                val y = (1.0 - whiteEpSeries[i].coerceIn(0.02, 0.98)).toFloat() * h
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(linePath, color = ApexColors.EmeraldPrimary, style = Stroke(width = 2.2f))

        for (i in classifications.indices) {
            val c = classifications[i]
            if (c.isKeyError || c == MoveClassification.BRILLIANT || c == MoveClassification.GREAT) {
                val x = i * stepX
                val y = (1.0 - whiteEpSeries[i].coerceIn(0.02, 0.98)).toFloat() * h
                drawCircle(color = Color(c.colorHex), radius = 4.2f, center = Offset(x, y))
            }
        }

        if (selectedPlyIndex in 1..count) {
            val sx = (selectedPlyIndex - 1) * stepX
            drawLine(
                color = ApexColors.GoldAccent,
                start = Offset(sx, 0f),
                end = Offset(sx, h),
                strokeWidth = 2.8f
            )
        }
    }
}
