package com.apexchess.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.window.Dialog
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

data class QuickReviewPreview(
    val isLoading: Boolean = true,
    val bestCount: Int = 0,
    val excellentCount: Int = 0,
    val errorCount: Int = 0,
    val accuracyPercent: Double? = null,
    val coachTakeaway: String = "Scanning your moves with Official Stockfish..."
)

/**
 * Tactile matte-dark Game Over popup modal centered over the finished board,
 * featuring an instant on-device Stockfish quick-review summary (Best / Excellent / Mistakes),
 * Elo delta pill, and prominent matte-green ★ Game Review CTA (100% free & unlimited).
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
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ApexColors.Border, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            color = ApexColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (!eloDeltaLabel.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ApexColors.SurfaceBright
                            ) {
                                Text(
                                    text = eloDeltaLabel,
                                    style = ApexTextStyles.TabularMove,
                                    color = ApexColors.EmeraldPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = ApexColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                }

                // Coach Takeaway Speech Bubble
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ApexColors.GoldAccent.copy(alpha = 0.2f))
                            .border(1.5.dp, ApexColors.GoldAccent, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("SF", style = MaterialTheme.typography.titleMedium, color = ApexColors.GoldAccent, fontWeight = FontWeight.ExtraBold)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ApexColors.EvalBarWhite,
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
                                color = Color(0xFF262421),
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

                // Primary Full-Width Matte Green ★ Game Review CTA
                Button(
                    onClick = onOpenGameReview,
                    enabled = canOpenReview,
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (quickReview.accuracyPercent != null) {
                            String.format("Game Review (%.1f%%)", quickReview.accuracyPercent)
                        } else {
                            "Game Review"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Secondary New Game & Rematch Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNewGame,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceBright),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("New Game", color = ApexColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceBright),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Rematch", color = ApexColors.TextPrimary, fontWeight = FontWeight.SemiBold)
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Text(symbol, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
            }
            Text(count, style = ApexTextStyles.TabularStat, color = ApexColors.TextPrimary)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
    }
}
