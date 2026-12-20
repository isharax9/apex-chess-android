package com.apexchess.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

/**
 * Compact matte-dark player strip anchored immediately above/below the chessboard.
 * Displays avatar, name + Elo badge, captured pieces + net material advantage (+3),
 * and a right-aligned tabular-numeral clock or subtle non-blocking pulsing thinking indicator.
 */
@Composable
fun PlayerStrip(
    name: String,
    avatarInitials: String,
    avatarAccent: Color,
    eloBadge: String?,
    pieceColor: PieceColor,
    capturedFromOpponent: List<PieceType>,
    materialAdvantage: Int,
    clockMs: Long?,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    avatarContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Avatar + Name/Elo + Captured Material
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (avatarContent != null) {
                avatarContent()
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(avatarAccent.copy(alpha = 0.20f))
                        .border(
                            width = if (isActiveTurn) 1.5.dp else 1.dp,
                            color = if (isActiveTurn) ApexColors.EmeraldPrimary else ApexColors.Border,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarInitials,
                        style = MaterialTheme.typography.labelLarge,
                        color = avatarAccent,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!eloBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ApexColors.Surface
                        ) {
                            Text(
                                text = eloBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isThinking) {
                        PulsingThinkingDots()
                    }
                }

                // Captured pieces & net material advantage (+3)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val pieceGlyphs = capturedFromOpponent.joinToString("") { capturedGlyph(it) }
                    if (pieceGlyphs.isNotEmpty()) {
                        Text(
                            text = pieceGlyphs,
                            fontSize = 12.sp,
                            color = ApexColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (materialAdvantage > 0) {
                        Text(
                            text = "+$materialAdvantage",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (pieceGlyphs.isEmpty()) {
                        Text(
                            text = if (pieceColor == PieceColor.WHITE) "White" else "Black",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.TextMuted
                        )
                    }
                }
            }
        }

        // Right: Tabular Clock OR Subtle Turn Indicator
        if (clockMs != null) {
            val isLowTime = clockMs < 30_000L
            val bg = when {
                isLowTime && isActiveTurn -> ApexColors.CrimsonBlunder
                isActiveTurn && pieceColor == PieceColor.WHITE -> ApexColors.EvalBarWhite
                isActiveTurn -> ApexColors.SurfaceBright
                else -> ApexColors.Surface
            }
            val fg = when {
                isLowTime && isActiveTurn -> Color.White
                isActiveTurn && pieceColor == PieceColor.WHITE -> Color(0xFF262421)
                isActiveTurn -> ApexColors.TextPrimary
                else -> ApexColors.TextMuted
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = bg
            ) {
                Text(
                    text = formatTabularClock(clockMs),
                    style = ApexTextStyles.TabularClock,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        } else if (isActiveTurn) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ApexColors.EmeraldPrimary)
            )
        }
    }
}

@Composable
private fun PulsingThinkingDots() {
    val transition = rememberInfiniteTransition(label = "sfThinking")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 2.dp)
            .alpha(alpha)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(ApexColors.EmeraldPrimary)
        )
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.7f))
        )
    }
}

private fun capturedGlyph(type: PieceType): String = when (type) {
    PieceType.QUEEN -> "♛"
    PieceType.ROOK -> "♜"
    PieceType.BISHOP -> "♝"
    PieceType.KNIGHT -> "♞"
    PieceType.PAWN -> "♟"
    PieceType.KING -> ""
}

private fun formatTabularClock(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSec = clamped / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (clamped < 10_000L) {
        val tenths = (clamped % 1000L) / 100L
        String.format("%d:%02d.%d", mins, secs, tenths)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}
