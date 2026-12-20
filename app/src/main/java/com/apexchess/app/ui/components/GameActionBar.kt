package com.apexchess.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.apexchess.app.ui.theme.ApexColors

/**
 * Fixed matte-dark (#262421) bottom action bar with 5 thumb-zone actions (>= 48dp touch targets).
 */
@Composable
fun GameActionBar(
    canHint: Boolean,
    canStepBack: Boolean,
    canStepForward: Boolean,
    hintLabel: String = "Hint",
    backLabel: String = "Back",
    onOptions: () -> Unit,
    onHint: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ApexColors.Surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = ApexColors.Border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionBarItem(
                icon = Icons.Rounded.Tune,
                label = "Options",
                enabled = true,
                onClick = onOptions,
                modifier = Modifier.weight(1f)
            )
            ActionBarItem(
                icon = Icons.Rounded.Lightbulb,
                label = hintLabel,
                enabled = canHint,
                tint = if (canHint) ApexColors.GoldAccent else ApexColors.TextMuted,
                onClick = onHint,
                modifier = Modifier.weight(1f)
            )
            ActionBarItem(
                icon = Icons.AutoMirrored.Rounded.NavigateBefore,
                label = backLabel,
                enabled = canStepBack,
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            ActionBarItem(
                icon = Icons.AutoMirrored.Rounded.NavigateNext,
                label = "Forward",
                enabled = canStepForward,
                onClick = onForward,
                modifier = Modifier.weight(1f)
            )
            ActionBarItem(
                icon = Icons.Rounded.AddCircleOutline,
                label = "New",
                enabled = true,
                tint = ApexColors.EmeraldPrimary,
                onClick = onNewGame,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActionBarItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = ApexColors.TextPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedTint = if (enabled) tint else ApexColors.TextMuted.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = resolvedTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = resolvedTint,
            maxLines = 1
        )
    }
}
