package com.apexchess.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

data class QuickReviewPreview(
    val isLoading: Boolean = true,
    val bestCount: Int = 0,
    val excellentCount: Int = 0,
    val errorCount: Int = 0,
    val accuracyPercent: Double? = null,
    val coachTakeaway: String = "Scanning your moves with Apex AI..."
)

/**
 * Tactile depth-of-field Game Over modal centered over the finished board,
 * featuring the illustrated Coach portrait, instant on-device Apex AI quick-review summary,
 * live Elo delta pill, and 3D beveled green ★ Game Review CTA.
 */
@Composable
fun GameOverModal(
    headline: String,
    subtitle: String,
    eloDeltaLabel: String?,
    quickReview: QuickReviewPreview,
    canOpenReview: Boolean,
    onSharePgn: () -> Unit,
    onDismiss: () -> Unit,
    onOpenGameReview: () -> Unit,
    onNewGame: () -> Unit,
    onRematch: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        DepthCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            accentGlow = ApexColors.EmeraldPrimary
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row: Share | Title & Termination | Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onSharePgn, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Share, "Copy PGN", tint = ApexColors.TextSecondary, modifier = Modifier.size(19.dp))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 22.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (!eloDeltaLabel.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ApexColors.EmeraldPrimary.copy(alpha = 0.16f),
                                modifier = Modifier.border(0.8.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            ) {
                                Text(
                                    text = eloDeltaLabel,
                                    style = ApexTextStyles.TabularMove,
                                    color = ApexColors.EmeraldPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = ApexColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                }

                // Illustrated Coach Takeaway Speech Bubble
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoachAvatarIllustration(size = 54.dp)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF5F4F0),
                        shadowElevation = 4.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = quickReview.coachTakeaway,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF22201D),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (quickReview.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ApexColors.EmeraldDeep
                                )
                            }
                        }
                    }
                }

                // Instant Move Quality Counts Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickCountPill(
                        symbol = "★",
                        count = if (quickReview.isLoading) "–" else "${quickReview.bestCount}",
                        label = "Best",
                        color = Color(0xFF81B64C)
                    )
                    QuickCountPill(
                        symbol = "✓",
                        count = if (quickReview.isLoading) "–" else "${quickReview.excellentCount}",
                        label = "Excellent",
                        color = Color(0xFF96BC4B)
                    )
                    QuickCountPill(
                        symbol = "×",
                        count = if (quickReview.isLoading) "–" else "${quickReview.errorCount}",
                        label = "Errors",
                        color = Color(0xFFCA3431)
                    )
                }

                // Primary Full-Width Tactile 3D Matte Green ★ Game Review CTA
                Tactile3DButton(
                    onClick = onOpenGameReview,
                    enabled = canOpenReview,
                    modifier = Modifier.fillMaxWidth(),
                    height = 54.dp,
                    cornerRadius = 12.dp
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (quickReview.accuracyPercent != null) {
                            String.format("Game Review (%.1f%%)", quickReview.accuracyPercent)
                        } else {
                            "Game Review"
                        },
                        fontSize = 18.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Secondary Tactile 3D New Game & Rematch Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileSecondaryButton(
                        onClick = onNewGame,
                        height = 46.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("New Game", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TactileSecondaryButton(
                        onClick = onRematch,
                        height = 46.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Rematch", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCountPill(
    symbol: String,
    count: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Text(symbol, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
            }
            Text(count, style = ApexTextStyles.TabularStat, fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}
