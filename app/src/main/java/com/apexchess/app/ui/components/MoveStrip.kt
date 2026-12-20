package com.apexchess.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

/**
 * Slim single-row horizontally scrollable SAN move strip with tabular numerals
 * and optional Figurine Algebraic Notation (♘e7+, ♔c8, ♕d8#).
 */
@Composable
fun CompactMoveStrip(
    sanMoves: List<String>,
    selectedPly: Int,
    openingLabel: String?,
    useFigurineNotation: Boolean = true,
    onSelectPly: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(sanMoves.size, selectedPly) {
        if (sanMoves.isNotEmpty()) {
            val targetIdx = (selectedPly - 1).coerceIn(0, sanMoves.lastIndex)
            listState.animateScrollToItem(targetIdx)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(ApexColors.Surface)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sanMoves.isEmpty()) {
            Text(
                text = openingLabel ?: "Make a move to begin",
                style = ApexTextStyles.TabularMove,
                color = ApexColors.TextMuted,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        } else {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(sanMoves) { idx, san ->
                    val ply = idx + 1
                    val isSelected = selectedPly == ply
                    val isWhiteMove = idx % 2 == 0
                    val displaySan = if (useFigurineNotation) {
                        SanFormatter.toFigurineSan(san, isWhiteMove)
                    } else san

                    if (isWhiteMove) {
                        Text(
                            text = "${idx / 2 + 1}.",
                            style = ApexTextStyles.TabularMove,
                            color = ApexColors.TextMuted,
                            modifier = Modifier.padding(start = if (idx == 0) 2.dp else 6.dp, end = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) ApexColors.SurfaceBright else ApexColors.Surface,
                        modifier = Modifier.clickable { onSelectPly(ply) }
                    ) {
                        Text(
                            text = displaySan,
                            style = ApexTextStyles.TabularMove,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) ApexColors.TextPrimary else ApexColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
