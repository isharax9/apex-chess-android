package com.apexchess.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.ui.theme.ApexColors

/**
 * Depth-of-field matte-dark surface card with:
 * - Soft directional vertical studio lighting gradient
 * - Specular top-edge bevel rim highlight
 * - Deep ambient elevation shadow
 * - Tactile spring scale physics on press
 */
@Composable
fun DepthCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    accentGlow: Color? = null,
    highlightedBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "depthCardScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF36332F),
                Color(0xFF2B2926),
                Color(0xFF24221F)
            )
        )
    }
    val rimBrush = remember(highlightedBorder) {
        if (highlightedBorder != null) {
            Brush.verticalGradient(
                colors = listOf(
                    highlightedBorder.copy(alpha = 0.85f),
                    highlightedBorder.copy(alpha = 0.35f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.04f),
                    Color.Black.copy(alpha = 0.30f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 4.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = (accentGlow ?: Color.Black).copy(alpha = if (accentGlow != null) 0.35f else 0.72f)
            )
            .clip(shape)
            .background(surfaceBrush)
            .then(
                if (accentGlow != null) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentGlow.copy(alpha = 0.22f),
                                    accentGlow.copy(alpha = 0.05f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.26f),
                                radius = size.maxDimension * 0.68f
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.26f),
                            radius = size.maxDimension * 0.68f
                        )
                    }
                } else Modifier
            )
            .border(
                width = if (highlightedBorder != null) 1.5.dp else 1.dp,
                brush = rimBrush,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}

/**
 * Tactile 3D extruded primary button (like the iconic matte-green "Play" / "Game Review" buttons)
 * featuring a physical bottom ledge that depresses smoothly on touch + subtle top glass sheen.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    cornerRadius: Dp = 12.dp,
    faceTop: Color = Color(0xFF8EC54E),
    faceBottom: Color = Color(0xFF74A53F),
    ledgeColor: Color = Color(0xFF4F7429),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipDepth by animateDpAsState(
        targetValue = if (pressed || !enabled) 1.dp else 4.dp,
        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
        label = "tactileLip"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveAlpha = if (enabled) 1f else 0.48f

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { alpha = effectiveAlpha }
            .shadow(
                elevation = if (pressed) 2.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.6f),
                spotColor = Color.Black.copy(alpha = 0.7f)
            )
            .clip(shape)
            .background(ledgeColor)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - lipDepth)
                .align(if (pressed) Alignment.BottomCenter else Alignment.TopCenter)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(faceTop, faceBottom)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.Transparent
                        )
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Tactile 3D dark secondary button for Rematch / New Game / View All Games.
 */
@Composable
fun TactileSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    cornerRadius: Dp = 11.dp,
    content: @Composable RowScope.() -> Unit
) {
    Tactile3DButton(
        onClick = onClick,
        modifier = modifier,
        height = height,
        cornerRadius = cornerRadius,
        faceTop = Color(0xFF45423E),
        faceBottom = Color(0xFF36332F),
        ledgeColor = Color(0xFF23211E),
        content = content
    )
}

/**
 * Compact 3D beveled square action button (e.g., green ★ Review badge or green + quick-play button).
 */
@Composable
fun TactileSquareIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 9.dp,
    faceTop: Color = Color(0xFF8EC54E),
    faceBottom: Color = Color(0xFF73A43E),
    ledgeColor: Color = Color(0xFF4E7328),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lip by animateDpAsState(
        targetValue = if (pressed) 1.dp else 3.dp,
        animationSpec = tween(80),
        label = "sqLip"
    )
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f))
            .clip(shape)
            .background(ledgeColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(size - lip)
                .align(if (pressed) Alignment.BottomCenter else Alignment.TopCenter)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(faceTop, faceBottom)))
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)),
                    shape = shape
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Upper Apple / macOS Liquid Glass frosted chrome bar.
 * Content scrolls softly underneath its translucent glass gradient + luminous specular edge.
 */
@Composable
fun LiquidGlassTopBar(
    modifier: Modifier = Modifier,
    tintColor: Color = Color(0xFF201F1C),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tintColor.copy(alpha = 0.94f),
                        tintColor.copy(alpha = 0.84f),
                        tintColor.copy(alpha = 0.72f)
                    )
                )
            )
            .drawBehind {
                // Soft top internal reflection sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.45f
                    )
                )
                // Luminous Liquid Glass bottom hairline refraction edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.05f)
                        )
                    ),
                    start = Offset(0f, size.height - 1f),
                    end = Offset(size.width, size.height - 1f),
                    strokeWidth = 1.4f
                )
            }
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        content = content
    )
}

/**
 * Bottom translucent dark glass fade container for floating CTAs (Play / Solve Puzzles / Next Lesson)
 * sitting just above the Liquid Glass bottom navigation bar.
 */
@Composable
fun LiquidGlassCtaBackdrop(
    modifier: Modifier = Modifier,
    tintColor: Color = Color(0xFF1F1E1B),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        tintColor.copy(alpha = 0.72f),
                        tintColor.copy(alpha = 0.92f)
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        content = content
    )
}

enum class LiquidNavTab(val route: String, val label: String) {
    HOME("home", "Home"),
    PUZZLES("puzzles", "Puzzles"),
    LEARN("learn", "Learn"),
    REVIEW("review_hub", "Review"),
    MORE("more", "More")
}

/**
 * Apple / macOS Liquid Glass Bottom Navigation Bar with:
 * - Translucent dark frosted glass body + luminous specular refraction rim
 * - Smooth spring-animated sliding Liquid Glass lens under the active tab
 * - Pure crisp white selected icon & label with soft ambient backlight bloom (zero boxy Material pills)
 * - Bespoke filled vector chess silhouettes for Home (Pawn), Puzzles (Puzzle Piece),
 *   Learn (Graduation Cap), Review (Radiant Star Lens), and More (3-Bar Menu).
 */
@Composable
fun LiquidGlassBottomNavBar(
    currentRoute: String?,
    onSelectTab: (LiquidNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = LiquidNavTab.entries
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1D1C1A).copy(alpha = 0.76f),
                        Color(0xFF171614).copy(alpha = 0.93f)
                    )
                )
            )
            .drawBehind {
                // Top specular glass refraction rim
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    start = Offset(0f, 0.8f),
                    end = Offset(size.width, 0.8f),
                    strokeWidth = 1.6f
                )
                // Inner glass highlight falloff
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )
                )
            }
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val lensOffsetX by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 380f
                ),
                label = "liquidLensX"
            )

            // Sliding Apple Liquid Glass capsule lens behind active tab
            Box(
                modifier = Modifier
                    .offset(x = lensOffsetX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.06f),
                                Color.White.copy(alpha = 0.03f)
                            )
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.07f),
                                Color.White.copy(alpha = 0.16f)
                            )
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (tab in tabs) {
                    val selected = currentRoute == tab.route
                    val tint by animateColorAsState(
                        targetValue = if (selected) Color.White else Color(0xFF93908B),
                        animationSpec = tween(220),
                        label = "navTint_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.09f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = 0.52f,
                            stiffness = 440f
                        ),
                        label = "navScale_${tab.name}"
                    )
                    val interaction = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(24.dp)) {
                                if (selected) {
                                    // Soft luminous backlight bloom behind crisp white active icon
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.24f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.maxDimension * 0.85f
                                    )
                                }
                                drawNavTabIcon(tab, tint, selected)
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawNavTabIcon(tab: LiquidNavTab, color: Color, selected: Boolean) {
    val w = size.width
    val h = size.height
    when (tab) {
        LiquidNavTab.HOME -> {
            // Iconic solid Chess Pawn silhouette
            drawCircle(color = color, radius = w * 0.19f, center = Offset(w * 0.5f, h * 0.24f))
            // Collar
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.30f, h * 0.40f),
                size = Size(w * 0.40f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.05f)
            )
            // Tapered body
            val body = Path().apply {
                moveTo(w * 0.36f, h * 0.49f)
                lineTo(w * 0.64f, h * 0.49f)
                quadraticTo(w * 0.68f, h * 0.68f, w * 0.77f, h * 0.79f)
                lineTo(w * 0.23f, h * 0.79f)
                quadraticTo(w * 0.32f, h * 0.68f, w * 0.36f, h * 0.49f)
                close()
            }
            drawPath(body, color)
            // Base plinth
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.18f, h * 0.77f),
                size = Size(w * 0.64f, h * 0.15f),
                cornerRadius = CornerRadius(w * 0.07f)
            )
        }

        LiquidNavTab.PUZZLES -> {
            // Tilted interlocking puzzle piece silhouette
            val cx = w * 0.50f
            val cy = h * 0.52f
            val p = Path().apply {
                moveTo(w * 0.22f, h * 0.28f)
                lineTo(w * 0.42f, h * 0.28f)
                cubicTo(w * 0.42f, h * 0.12f, w * 0.62f, h * 0.12f, w * 0.62f, h * 0.28f)
                lineTo(w * 0.78f, h * 0.28f)
                lineTo(w * 0.78f, h * 0.46f)
                cubicTo(w * 0.94f, h * 0.46f, w * 0.94f, h * 0.66f, w * 0.78f, h * 0.66f)
                lineTo(w * 0.78f, h * 0.84f)
                lineTo(w * 0.58f, h * 0.84f)
                cubicTo(w * 0.58f, h * 0.70f, w * 0.42f, h * 0.70f, w * 0.42f, h * 0.84f)
                lineTo(w * 0.22f, h * 0.84f)
                lineTo(w * 0.22f, h * 0.64f)
                cubicTo(w * 0.34f, h * 0.64f, w * 0.34f, h * 0.48f, w * 0.22f, h * 0.48f)
                close()
            }
            drawPath(p, color)
            if (selected) {
                drawCircle(Color(0xFF201F1C).copy(alpha = 0.18f), radius = w * 0.06f, center = Offset(cx, cy))
            }
        }

        LiquidNavTab.LEARN -> {
            // Crisp academic graduation cap with tassel
            val mortar = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.94f, h * 0.38f)
                lineTo(w * 0.50f, h * 0.60f)
                lineTo(w * 0.06f, h * 0.38f)
                close()
            }
            drawPath(mortar, color)
            val cap = Path().apply {
                moveTo(w * 0.24f, h * 0.52f)
                lineTo(w * 0.24f, h * 0.71f)
                quadraticTo(w * 0.50f, h * 0.86f, w * 0.76f, h * 0.71f)
                lineTo(w * 0.76f, h * 0.52f)
                lineTo(w * 0.50f, h * 0.65f)
                close()
            }
            drawPath(cap, color)
            // Tassel hanging on right
            drawLine(
                color = color,
                start = Offset(w * 0.86f, h * 0.43f),
                end = Offset(w * 0.86f, h * 0.76f),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round
            )
            drawCircle(color = color, radius = w * 0.06f, center = Offset(w * 0.86f, h * 0.80f))
        }

        LiquidNavTab.REVIEW -> {
            // Radiant Review Star inside clean rounded badge / sparkle
            val star = Path().apply {
                val cx = w * 0.50f
                val cy = h * 0.50f
                val outer = w * 0.44f
                val inner = w * 0.19f
                for (i in 0 until 10) {
                    val angle = Math.toRadians((i * 36.0) - 90.0)
                    val r = if (i % 2 == 0) outer else inner
                    val px = cx + (r * kotlin.math.cos(angle)).toFloat()
                    val py = cy + (r * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(star, color)
            // Small precision accent spark at top-right
            drawCircle(color = color.copy(alpha = 0.85f), radius = w * 0.065f, center = Offset(w * 0.86f, h * 0.20f))
        }

        LiquidNavTab.MORE -> {
            // Clean architectural 3-bar hamburger menu
            val barH = h * 0.13f
            val left = w * 0.14f
            val barW = w * 0.72f
            val radius = CornerRadius(barH / 2f)
            drawRoundRect(color, Offset(left, h * 0.20f), Size(barW, barH), radius)
            drawRoundRect(color, Offset(left, h * 0.44f), Size(barW, barH), radius)
            drawRoundRect(color, Offset(left, h * 0.68f), Size(barW, barH), radius)
        }
    }
}

/**
 * Clean Apex Chess Pawn Mark for Top Glass Header branding.
 */
@Composable
fun ApexBrandMark(modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val grad = Brush.verticalGradient(
            colors = listOf(Color(0xFF9ED45A), Color(0xFF6B9E36))
        )
        drawCircle(brush = grad, radius = w * 0.20f, center = Offset(w * 0.50f, h * 0.22f))
        drawRoundRect(
            brush = grad,
            topLeft = Offset(w * 0.28f, h * 0.39f),
            size = Size(w * 0.44f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
        val body = Path().apply {
            moveTo(w * 0.35f, h * 0.48f)
            lineTo(w * 0.65f, h * 0.48f)
            quadraticTo(w * 0.69f, h * 0.70f, w * 0.79f, h * 0.82f)
            lineTo(w * 0.21f, h * 0.82f)
            quadraticTo(w * 0.31f, h * 0.70f, w * 0.35f, h * 0.48f)
            close()
        }
        drawPath(body, brush = grad)
        drawRoundRect(
            brush = grad,
            topLeft = Offset(w * 0.16f, h * 0.79f),
            size = Size(w * 0.68f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.07f)
        )
        // Specular highlight dot on crown
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = w * 0.055f,
            center = Offset(w * 0.44f, h * 0.17f)
        )
    }
}
