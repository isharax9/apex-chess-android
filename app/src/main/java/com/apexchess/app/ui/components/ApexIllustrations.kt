package com.apexchess.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glossy 3D emerald Rapid stopwatch with animated second-hand sweep & specular lens reflection.
 */
@Composable
fun RapidStopwatchIllustration(
    size: Dp = 44.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "rapidClock")
    val handAngle by transition.animateFloat(
        initialValue = -22f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rapidHand"
    )
    val effectiveAngle = if (animated) handAngle else 12f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.57f
        val outerR = w * 0.37f

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.22f, h * 0.88f),
            size = Size(w * 0.56f, h * 0.10f)
        )

        // Side trigger button
        rotate(degrees = 38f, pivot = Offset(cx, cy)) {
            drawRoundRect(
                color = Color(0xFF6B9E38),
                topLeft = Offset(cx - w * 0.05f, cy - outerR - h * 0.10f),
                size = Size(w * 0.10f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.03f)
            )
        }

        // Top stem + crown
        drawRect(
            color = Color(0xFF5D8A2F),
            topLeft = Offset(cx - w * 0.06f, h * 0.11f),
            size = Size(w * 0.12f, h * 0.12f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFA6DA63), Color(0xFF629232))),
            topLeft = Offset(cx - w * 0.13f, h * 0.06f),
            size = Size(w * 0.26f, h * 0.085f),
            cornerRadius = CornerRadius(w * 0.04f)
        )

        // Outer green metallic bezel with depth
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF9AD456), Color(0xFF72A73D), Color(0xFF4F7B27))
            ),
            radius = outerR,
            center = Offset(cx, cy)
        )

        // Crisp inner watch dial
        val dialR = outerR * 0.74f
        drawCircle(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7E8E3))),
            radius = dialR,
            center = Offset(cx, cy)
        )

        // Subtle green quadrant tint
        drawArc(
            color = Color(0xFF81B64C).copy(alpha = 0.18f),
            startAngle = -90f,
            sweepAngle = 115f,
            useCenter = true,
            topLeft = Offset(cx - dialR, cy - dialR),
            size = Size(dialR * 2f, dialR * 2f)
        )

        // Animated clock hand
        rotate(degrees = effectiveAngle, pivot = Offset(cx, cy)) {
            val hand = Path().apply {
                moveTo(cx - w * 0.035f, cy + w * 0.02f)
                lineTo(cx, cy - dialR * 0.78f)
                lineTo(cx + w * 0.035f, cy + w * 0.02f)
                close()
            }
            drawPath(hand, color = Color(0xFF3A3835))
        }
        drawCircle(color = Color(0xFF4A7823), radius = w * 0.06f, center = Offset(cx, cy))

        // Glossy top-left specular crescent
        drawArc(
            color = Color.White.copy(alpha = 0.36f),
            startAngle = 205f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(cx - outerR * 0.88f, cy - outerR * 0.88f),
            size = Size(outerR * 1.76f, outerR * 1.76f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Glowing 3D golden Blitz lightning bolt with animated energy shimmer.
 */
@Composable
fun BlitzLightningIllustration(
    size: Dp = 44.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "blitzGlow")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blitzPulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        if (animated) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD54F).copy(alpha = glowAlpha), Color.Transparent)
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
        }

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.30f),
            topLeft = Offset(w * 0.28f, h * 0.88f),
            size = Size(w * 0.42f, h * 0.09f)
        )

        // 3D beveled amber extrusion offset
        val backBolt = Path().apply {
            moveTo(w * 0.38f, h * 0.11f)
            lineTo(w * 0.72f, h * 0.11f)
            lineTo(w * 0.56f, h * 0.45f)
            lineTo(w * 0.80f, h * 0.45f)
            lineTo(w * 0.33f, h * 0.92f)
            lineTo(w * 0.44f, h * 0.56f)
            lineTo(w * 0.24f, h * 0.56f)
            close()
        }
        drawPath(backBolt, color = Color(0xFFC97B0C))

        // Main luminous golden bolt
        val bolt = Path().apply {
            moveTo(w * 0.35f, h * 0.09f)
            lineTo(w * 0.69f, h * 0.09f)
            lineTo(w * 0.53f, h * 0.43f)
            lineTo(w * 0.77f, h * 0.43f)
            lineTo(w * 0.30f, h * 0.89f)
            lineTo(w * 0.41f, h * 0.54f)
            lineTo(w * 0.21f, h * 0.54f)
            close()
        }
        drawPath(
            bolt,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF176), Color(0xFFFFC107), Color(0xFFE68A00))
            )
        )
        // Bright specular edge
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(w * 0.39f, h * 0.14f),
            end = Offset(w * 0.28f, h * 0.49f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Angled golden metallic Bullet illustration with lively speed trails.
 */
@Composable
fun BulletShellIllustration(
    size: Dp = 44.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "bulletMotion")
    val drift by transition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bulletDrift"
    )
    val d = if (animated) drift else 0f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Speed motion streaks trailing bottom-left
        drawLine(
            brush = Brush.linearGradient(listOf(Color.Transparent, Color(0xFFBDB9B2).copy(alpha = 0.65f))),
            start = Offset(w * 0.10f, h * 0.84f),
            end = Offset(w * 0.32f, h * 0.64f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(Color.Transparent, Color(0xFFBDB9B2).copy(alpha = 0.45f))),
            start = Offset(w * 0.22f, h * 0.90f),
            end = Offset(w * 0.40f, h * 0.72f),
            strokeWidth = w * 0.038f,
            cap = StrokeCap.Round
        )

        rotate(degrees = 44f, pivot = Offset(w * 0.54f + d, h * 0.46f - d)) {
            val bx = w * 0.54f + d
            val by = h * 0.46f - d
            val bw = w * 0.34f
            val bh = h * 0.54f

            // Bullet ogive body
            val shell = Path().apply {
                moveTo(bx - bw * 0.5f, by + bh * 0.35f)
                lineTo(bx - bw * 0.5f, by - bh * 0.10f)
                cubicTo(bx - bw * 0.48f, by - bh * 0.48f, bx - bw * 0.14f, by - bh * 0.64f, bx, by - bh * 0.66f)
                cubicTo(bx + bw * 0.14f, by - bh * 0.64f, bx + bw * 0.48f, by - bh * 0.48f, bx + bw * 0.5f, by - bh * 0.10f)
                lineTo(bx + bw * 0.5f, by + bh * 0.35f)
                close()
            }
            drawPath(
                shell,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFC98718), Color(0xFFFFD54F), Color(0xFFFFEE93), Color(0xFFD6931B)),
                    startX = bx - bw * 0.5f,
                    endX = bx + bw * 0.5f
                )
            )
            // Brass crimp band
            drawRect(
                color = Color(0xFFAD6D0F),
                topLeft = Offset(bx - bw * 0.5f, by + bh * 0.14f),
                size = Size(bw, bh * 0.08f)
            )
            // Specular highlight stripe
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(bx - bw * 0.12f, by - bh * 0.42f),
                end = Offset(bx - bw * 0.12f, by + bh * 0.24f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Glossy 3D Daily Puzzle green calendar pad with white interlocking puzzle piece cutout.
 */
@Composable
fun DailyPuzzleCalendarIllustration(
    size: Dp = 58.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft cast shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.16f, h * 0.84f),
            size = Size(w * 0.68f, h * 0.12f)
        )

        // Bottom white stacked calendar page thickness
        drawRoundRect(
            color = Color(0xFFDDE3D4),
            topLeft = Offset(w * 0.15f, h * 0.27f),
            size = Size(w * 0.70f, h * 0.61f),
            cornerRadius = CornerRadius(w * 0.13f)
        )

        // Main green 3D cover
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF93CA52), Color(0xFF6B9E35))),
            topLeft = Offset(w * 0.15f, h * 0.21f),
            size = Size(w * 0.70f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.12f)
        )

        // Top glossy header bar
        drawRoundRect(
            color = Color(0xFF568327),
            topLeft = Offset(w * 0.15f, h * 0.21f),
            size = Size(w * 0.70f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.12f)
        )

        // Binder clips
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFE9ECE6), Color(0xFF9EA598))),
            topLeft = Offset(w * 0.29f, h * 0.13f),
            size = Size(w * 0.11f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFE9ECE6), Color(0xFF9EA598))),
            topLeft = Offset(w * 0.60f, h * 0.13f),
            size = Size(w * 0.11f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.05f)
        )

        // Crisp white interlocking puzzle cutout in center
        val puzzle = Path().apply {
            moveTo(w * 0.34f, h * 0.45f)
            lineTo(w * 0.45f, h * 0.45f)
            cubicTo(w * 0.45f, h * 0.35f, w * 0.57f, h * 0.35f, w * 0.57f, h * 0.45f)
            lineTo(w * 0.66f, h * 0.45f)
            lineTo(w * 0.66f, h * 0.54f)
            cubicTo(w * 0.75f, h * 0.54f, w * 0.75f, h * 0.66f, w * 0.66f, h * 0.66f)
            lineTo(w * 0.66f, h * 0.74f)
            lineTo(w * 0.34f, h * 0.74f)
            lineTo(w * 0.34f, h * 0.64f)
            cubicTo(w * 0.42f, h * 0.64f, w * 0.42f, h * 0.54f, w * 0.34f, h * 0.54f)
            close()
        }
        drawPath(puzzle, color = Color(0xFFF7FAF3))
    }
}

/**
 * Expressive 3D sculpted Rook-Bot mascot with glowing animated visor for "Play Bots".
 */
@Composable
fun PlayBotMascotIllustration(
    size: Dp = 58.dp,
    accentColor: Color = Color(0xFF81B64C),
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "botVisor")
    val visorPulse by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "botVisorPulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(w * 0.18f, h * 0.85f),
            size = Size(w * 0.64f, h * 0.11f)
        )

        // Rook battlements (3 crowns)
        val stoneGrad = Brush.verticalGradient(listOf(Color(0xFFD6C9B4), Color(0xFFA7947A), Color(0xFF7D6B54)))
        drawRoundRect(stoneGrad, Offset(w * 0.21f, h * 0.14f), Size(w * 0.15f, h * 0.16f), CornerRadius(w * 0.04f))
        drawRoundRect(stoneGrad, Offset(w * 0.425f, h * 0.14f), Size(w * 0.15f, h * 0.16f), CornerRadius(w * 0.04f))
        drawRoundRect(stoneGrad, Offset(w * 0.64f, h * 0.14f), Size(w * 0.15f, h * 0.16f), CornerRadius(w * 0.04f))

        // Main Rook-Bot torso
        drawRoundRect(
            brush = stoneGrad,
            topLeft = Offset(w * 0.21f, h * 0.24f),
            size = Size(w * 0.58f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.10f)
        )

        // Dark visor faceplate
        drawRoundRect(
            color = Color(0xFF23211E),
            topLeft = Offset(w * 0.28f, h * 0.38f),
            size = Size(w * 0.44f, h * 0.24f),
            cornerRadius = CornerRadius(w * 0.08f)
        )

        // Glowing expressive AI eyes
        drawCircle(
            color = accentColor.copy(alpha = visorPulse),
            radius = w * 0.065f,
            center = Offset(w * 0.41f, h * 0.50f)
        )
        drawCircle(
            color = accentColor.copy(alpha = visorPulse),
            radius = w * 0.065f,
            center = Offset(w * 0.59f, h * 0.50f)
        )
        // Eye specular dots
        drawCircle(Color.White.copy(alpha = 0.85f), w * 0.022f, Offset(w * 0.395f, h * 0.485f))
        drawCircle(Color.White.copy(alpha = 0.85f), w * 0.022f, Offset(w * 0.575f, h * 0.485f))

        // Base plinth
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFBBA990), Color(0xFF6B5A45))),
            topLeft = Offset(w * 0.16f, h * 0.76f),
            size = Size(w * 0.68f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.07f)
        )
    }
}

/**
 * Friendly illustrated Chess Coach bust portrait (glasses, warm smile, beard, sweater)
 * used in Coach speech bubbles, Game Over modal, Puzzles, Learn, and Coach Mode.
 */
@Composable
fun CoachAvatarIllustration(
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle emerald halo backing
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF567D35).copy(alpha = 0.35f), Color.Transparent)),
            radius = w * 0.50f,
            center = Offset(w * 0.50f, h * 0.52f)
        )

        // Shoulders / sweater
        val shoulders = Path().apply {
            moveTo(w * 0.12f, h * 0.96f)
            quadraticTo(w * 0.16f, h * 0.70f, w * 0.50f, h * 0.68f)
            quadraticTo(w * 0.84f, h * 0.70f, w * 0.88f, h * 0.96f)
            close()
        }
        drawPath(
            shoulders,
            brush = Brush.verticalGradient(listOf(Color(0xFF476478), Color(0xFF2D4352)))
        )

        // White collar V
        val collar = Path().apply {
            moveTo(w * 0.36f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.84f)
            lineTo(w * 0.64f, h * 0.70f)
            close()
        }
        drawPath(collar, Color(0xFFECEBE8))

        // Neck
        drawRoundRect(
            color = Color(0xFFD8A886),
            topLeft = Offset(w * 0.41f, h * 0.58f),
            size = Size(w * 0.18f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.06f)
        )

        // Ears
        drawCircle(Color(0xFFE0B18E), w * 0.065f, Offset(w * 0.27f, h * 0.44f))
        drawCircle(Color(0xFFE0B18E), w * 0.065f, Offset(w * 0.73f, h * 0.44f))

        // Head
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFF3C6A4), Color(0xFFDCA682))),
            topLeft = Offset(w * 0.28f, h * 0.16f),
            size = Size(w * 0.44f, h * 0.50f)
        )

        // Hair cap
        val hair = Path().apply {
            moveTo(w * 0.27f, h * 0.36f)
            cubicTo(w * 0.25f, h * 0.14f, w * 0.42f, h * 0.08f, w * 0.52f, h * 0.10f)
            cubicTo(w * 0.68f, h * 0.10f, w * 0.75f, h * 0.20f, w * 0.73f, h * 0.36f)
            quadraticTo(w * 0.66f, h * 0.22f, w * 0.50f, h * 0.23f)
            quadraticTo(w * 0.35f, h * 0.23f, w * 0.27f, h * 0.36f)
            close()
        }
        drawPath(hair, color = Color(0xFF5A3F2B))

        // Warm beard
        val beard = Path().apply {
            moveTo(w * 0.29f, h * 0.46f)
            quadraticTo(w * 0.29f, h * 0.67f, w * 0.50f, h * 0.68f)
            quadraticTo(w * 0.71f, h * 0.67f, w * 0.71f, h * 0.46f)
            quadraticTo(w * 0.65f, h * 0.56f, w * 0.50f, h * 0.56f)
            quadraticTo(w * 0.35f, h * 0.56f, w * 0.29f, h * 0.46f)
            close()
        }
        drawPath(beard, color = Color(0xFF5A3F2B))

        // Friendly smile
        drawArc(
            color = Color(0xFFF9F7F3),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = true,
            topLeft = Offset(w * 0.41f, h * 0.50f),
            size = Size(w * 0.18f, h * 0.09f)
        )

        // Glasses frames & lenses
        val glassStroke = Stroke(width = w * 0.032f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.31f, h * 0.35f),
            size = Size(w * 0.16f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.03f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.53f, h * 0.35f),
            size = Size(w * 0.16f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.03f)
        )
        drawRoundRect(Color(0xFF2B241E), Offset(w * 0.31f, h * 0.35f), Size(w * 0.16f, h * 0.11f), CornerRadius(w * 0.03f), style = glassStroke)
        drawRoundRect(Color(0xFF2B241E), Offset(w * 0.53f, h * 0.35f), Size(w * 0.16f, h * 0.11f), CornerRadius(w * 0.03f), style = glassStroke)
        drawLine(Color(0xFF2B241E), Offset(w * 0.47f, h * 0.40f), Offset(w * 0.53f, h * 0.40f), strokeWidth = w * 0.03f)

        // Eyes
        drawCircle(Color(0xFF261E18), w * 0.028f, Offset(w * 0.39f, h * 0.405f))
        drawCircle(Color(0xFF261E18), w * 0.028f, Offset(w * 0.61f, h * 0.405f))
    }
}

/**
 * 3D Beveled Puzzle Rank Emblem (Wood / Stone / Bronze / Silver / Gold / Master).
 */
@Composable
fun PuzzleRankEmblemIllustration(
    accentColor: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.20f, h * 0.84f),
            size = Size(w * 0.60f, h * 0.10f)
        )

        val piece = Path().apply {
            moveTo(w * 0.20f, h * 0.26f)
            lineTo(w * 0.40f, h * 0.26f)
            cubicTo(w * 0.40f, h * 0.10f, w * 0.60f, h * 0.10f, w * 0.60f, h * 0.26f)
            lineTo(w * 0.78f, h * 0.26f)
            lineTo(w * 0.78f, h * 0.45f)
            cubicTo(w * 0.94f, h * 0.45f, w * 0.94f, h * 0.65f, w * 0.78f, h * 0.65f)
            lineTo(w * 0.78f, h * 0.82f)
            lineTo(w * 0.58f, h * 0.82f)
            cubicTo(w * 0.58f, h * 0.68f, w * 0.42f, h * 0.68f, w * 0.42f, h * 0.82f)
            lineTo(w * 0.20f, h * 0.82f)
            lineTo(w * 0.20f, h * 0.63f)
            cubicTo(w * 0.32f, h * 0.63f, w * 0.32f, h * 0.47f, w * 0.20f, h * 0.47f)
            close()
        }

        // Depth shadow extrusion
        drawPath(piece, color = Color.Black.copy(alpha = 0.40f), style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
        drawPath(
            piece,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 1f),
                    accentColor.copy(alpha = 0.72f)
                )
            )
        )
        drawPath(
            piece,
            color = Color.White.copy(alpha = 0.35f),
            style = Stroke(width = w * 0.032f, join = StrokeJoin.Round)
        )
    }
}

/**
 * Rich 3D Graduation Cap with golden tassel for Learn header and cards.
 */
@Composable
fun LearnCapIllustration(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawOval(
            color = Color.Black.copy(alpha = 0.30f),
            topLeft = Offset(w * 0.20f, h * 0.82f),
            size = Size(w * 0.60f, h * 0.10f)
        )

        // Cap base dome
        val base = Path().apply {
            moveTo(w * 0.25f, h * 0.48f)
            lineTo(w * 0.25f, h * 0.68f)
            quadraticTo(w * 0.50f, h * 0.82f, w * 0.75f, h * 0.68f)
            lineTo(w * 0.75f, h * 0.48f)
            close()
        }
        drawPath(base, brush = Brush.verticalGradient(listOf(Color(0xFF2E86C1), Color(0xFF1B527A))))

        // Top mortarboard diamond
        val top = Path().apply {
            moveTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.92f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.08f, h * 0.38f)
            close()
        }
        drawPath(top, brush = Brush.linearGradient(listOf(Color(0xFF5DADE2), Color(0xFF2874A6))))
        drawPath(top, color = Color.White.copy(alpha = 0.32f), style = Stroke(width = w * 0.025f))

        // Golden tassel
        drawLine(Color(0xFFF4D03F), Offset(w * 0.50f, h * 0.38f), Offset(w * 0.84f, h * 0.45f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawLine(Color(0xFFF4D03F), Offset(w * 0.84f, h * 0.45f), Offset(w * 0.84f, h * 0.74f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFF39C12), w * 0.055f, Offset(w * 0.84f, h * 0.77f))
    }
}

/**
 * Radiant Emerald 3D Review Star badge.
 */
@Composable
fun ReviewStarIllustration(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.50f

        drawCircle(
            brush = Brush.verticalGradient(listOf(Color(0xFF93CA52), Color(0xFF649630))),
            radius = w * 0.42f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = w * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.035f)
        )
        val star = Path().apply {
            val outer = w * 0.26f
            val inner = w * 0.11f
            for (i in 0 until 10) {
                val angle = Math.toRadians((i * 36.0) - 90.0)
                val r = if (i % 2 == 0) outer else inner
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(star, color = Color.White)
    }
}

/**
 * Lively multi-layer flickering Streak Flame icon (warm gold/orange when active, cool slate when 0).
 */
@Composable
fun StreakFlameIllustration(
    active: Boolean,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "flameFlicker")
    val sway by transition.animateFloat(
        initialValue = -0.04f,
        targetValue = 0.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameSway"
    )
    val s = if (active) sway else 0f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        if (active) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFA726).copy(alpha = 0.35f), Color.Transparent)),
                radius = w * 0.56f,
                center = Offset(w * 0.50f, h * 0.56f)
            )
        }

        val outerFlame = Path().apply {
            moveTo(w * (0.50f + s), h * 0.08f)
            cubicTo(w * 0.80f, h * 0.32f, w * 0.88f, h * 0.62f, w * 0.74f, h * 0.82f)
            quadraticTo(w * 0.50f, h * 0.98f, w * 0.26f, h * 0.82f)
            cubicTo(w * 0.12f, h * 0.62f, w * 0.24f, h * 0.34f, w * (0.50f + s), h * 0.08f)
            close()
        }
        drawPath(
            outerFlame,
            brush = if (active) {
                Brush.verticalGradient(listOf(Color(0xFFFFEE58), Color(0xFFFF9800), Color(0xFFE65100)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFF8C8984), Color(0xFF5D5B57)))
            }
        )

        val innerCore = Path().apply {
            moveTo(w * (0.50f - s * 0.5f), h * 0.40f)
            cubicTo(w * 0.66f, h * 0.56f, w * 0.68f, h * 0.74f, w * 0.50f, h * 0.86f)
            cubicTo(w * 0.32f, h * 0.74f, w * 0.34f, h * 0.56f, w * (0.50f - s * 0.5f), h * 0.40f)
            close()
        }
        drawPath(
            innerCore,
            color = if (active) Color(0xFFFFF8DC) else Color(0xFF72706C)
        )
    }
}

/**
 * Embossed 3D Metallic Award Medal with ribbon tails, metallic rim, specular top sheen,
 * and rich thematic centerpiece.
 */
@Composable
fun AwardMedalIllustration(
    accentColor: Color,
    unlocked: Boolean,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val baseColor = if (unlocked) accentColor else Color(0xFF6B6864)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.46f
        val r = w * 0.36f

        // Ribbon tails beneath medal
        val leftRibbon = Path().apply {
            moveTo(cx - r * 0.55f, cy + r * 0.55f)
            lineTo(cx - r * 0.82f, h * 0.94f)
            lineTo(cx - r * 0.36f, h * 0.84f)
            lineTo(cx - r * 0.08f, h * 0.94f)
            lineTo(cx - r * 0.08f, cy + r * 0.60f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(cx + r * 0.55f, cy + r * 0.55f)
            lineTo(cx + r * 0.82f, h * 0.94f)
            lineTo(cx + r * 0.36f, h * 0.84f)
            lineTo(cx + r * 0.08f, h * 0.94f)
            lineTo(cx + r * 0.08f, cy + r * 0.60f)
            close()
        }
        drawPath(leftRibbon, color = baseColor.copy(alpha = if (unlocked) 0.72f else 0.38f))
        drawPath(rightRibbon, color = baseColor.copy(alpha = if (unlocked) 0.58f else 0.30f))

        // Ambient glow behind unlocked medal
        if (unlocked) {
            drawCircle(
                brush = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.42f), Color.Transparent)),
                radius = r * 1.45f,
                center = Offset(cx, cy)
            )
        }

        // Ground shadow under medallion
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = r,
            center = Offset(cx, cy + h * 0.045f)
        )

        // Outer metallic rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), baseColor, Color(0xFF1F1D1A)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Inner enameled face
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    baseColor.copy(alpha = 0.96f),
                    baseColor.copy(alpha = 0.64f)
                )
            ),
            radius = r * 0.80f,
            center = Offset(cx, cy)
        )

        // Center star crest
        val star = Path().apply {
            val outer = r * 0.46f
            val inner = r * 0.20f
            for (i in 0 until 10) {
                val angle = Math.toRadians((i * 36.0) - 90.0)
                val rad = if (i % 2 == 0) outer else inner
                val px = cx + (rad * cos(angle)).toFloat()
                val py = cy + (rad * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(star, color = Color.White.copy(alpha = if (unlocked) 0.94f else 0.35f))

        // Glossy specular top highlight arc
        drawArc(
            color = Color.White.copy(alpha = if (unlocked) 0.45f else 0.16f),
            startAngle = 205f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
            size = Size(r * 1.44f, r * 1.44f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        )
    }
}
