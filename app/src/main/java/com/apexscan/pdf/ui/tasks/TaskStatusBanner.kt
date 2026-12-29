package com.apexscan.pdf.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.ui.TaskUiState
import com.apexscan.pdf.ui.components.DesignSystemTokens
import com.apexscan.pdf.ui.theme.liquidGlassFill

/**
 * Observes immutable TaskUiState from ApexScanViewModel to display active background progress.
 */
@Composable
fun TaskStatusBanner(
    taskState: TaskUiState,
    isDark: Boolean,
    accent: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    if (!taskState.isBusy) return
    Surface(
        shape = RoundedCornerShape(DesignSystemTokens.RadiusMd),
        color = liquidGlassFill(isDark),
        border = BorderStroke(DesignSystemTokens.CardBorderWidth, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DesignSystemTokens.SpaceMd, vertical = DesignSystemTokens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignSystemTokens.SpaceSm)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
            Text(
                text = taskState.activeLabel.ifBlank { "…" },
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
