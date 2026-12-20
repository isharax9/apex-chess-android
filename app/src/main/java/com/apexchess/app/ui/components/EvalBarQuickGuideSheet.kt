package com.apexchess.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.ui.theme.ApexColors

/**
 * Plain-English illustrated Quick Guide Sheet explaining how the Evaluation Bar works
 * for everyday players, complete with live rendered visual bar examples & piece values.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvalBarQuickGuideSheet(
    onStartInteractiveLesson: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF23211E),
        contentColor = ApexColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(ApexColors.SkyGreat.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = ApexColors.SkyGreat,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "How the Eval Bar Works",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "A 30-second visual guide to who is winning and by how much",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextSecondary
                    )
                }
            }

            Text(
                text = "Think of the Eval Bar like a live tug-of-war meter powered by Apex AI. The white side represents White's chances, and the dark side represents Black's chances.",
                style = MaterialTheme.typography.bodyMedium,
                color = ApexColors.TextPrimary
            )

            // Visual Example 1: Equal
            EvalExampleCard(
                badge = "0.00 · Dead Even",
                badgeColor = ApexColors.TextSecondary,
                score = EngineScore(isMate = false, value = 0),
                explanation = "Half white, half dark. Neither side has an advantage yet—the game is completely balanced."
            )

            // Visual Example 2: White Ahead (+3.2)
            EvalExampleCard(
                badge = "+3.20 · White is Ahead",
                badgeColor = ApexColors.EmeraldPrimary,
                score = EngineScore(isMate = false, value = 320),
                explanation = "A plus (+) sign means White is winning. Every +1.0 equals about 1 extra Pawn—so +3.2 is like being up a full Knight or Bishop!"
            )

            // Visual Example 3: Black Ahead (-5.0)
            EvalExampleCard(
                badge = "-5.00 · Black is Ahead",
                badgeColor = ApexColors.GoldAccent,
                score = EngineScore(isMate = false, value = -500),
                explanation = "A minus (-) sign means Black is winning, and the dark bar grows larger. -5.0 is roughly equal to Black having an extra Rook."
            )

            // Visual Example 4: Forced Mate (M2)
            EvalExampleCard(
                badge = "M2 · Forced Checkmate in 2!",
                badgeColor = ApexColors.CrimsonBlunder,
                score = EngineScore(isMate = true, value = 2),
                explanation = "'M' stands for Mate. The bar fills 100% because one side can force checkmate in 2 moves—even if they have fewer pieces!"
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Everyday Piece Value Cheat Strip
            Text(
                text = "Quick Score Reference (In Pawns)",
                style = MaterialTheme.typography.labelLarge,
                color = ApexColors.TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val values = listOf("♙ Pawn" to "1 pt", "♘/♗ Minor" to "3 pts", "♖ Rook" to "5 pts", "♕ Queen" to "9 pts")
                for ((piece, pts) in values) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1A1816),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(piece, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(pts, style = MaterialTheme.typography.labelSmall, color = ApexColors.EmeraldPrimary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Everyday Tip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ApexColors.SkyGreat.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ApexColors.SkyGreat.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: Even if material is equal, better king safety or active pieces can push the bar to +1.5 or +2.0! Watch for sudden big swings—that means someone just made a Blunder or missed a tactic.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (onStartInteractiveLesson != null) {
                Tactile3DButton(
                    onClick = {
                        onDismiss()
                        onStartInteractiveLesson()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Try Interactive Eval Bar Lesson", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            } else {
                Tactile3DButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                ) {
                    Text("Got It!", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun EvalExampleCard(
    badge: String,
    badgeColor: Color,
    score: EngineScore,
    explanation: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1A1816),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelLarge,
                color = badgeColor,
                fontWeight = FontWeight.ExtraBold
            )
            HorizontalEvalBar(
                score = score,
                wdl = null,
                isWhiteToMove = true
            )
            Text(
                text = explanation,
                style = MaterialTheme.typography.labelSmall,
                color = ApexColors.TextSecondary
            )
        }
    }
}
