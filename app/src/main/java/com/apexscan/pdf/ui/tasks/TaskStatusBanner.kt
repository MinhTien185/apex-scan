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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.ui.TaskUiState
import com.apexscan.pdf.ui.components.ApexIcon
import com.apexscan.pdf.ui.components.ApexIconId
import com.apexscan.pdf.ui.components.DesignSystemTokens
import com.apexscan.pdf.ui.theme.liquidGlassFill

/**
 * Observes immutable TaskUiState from ApexScanViewModel to display active background progress
 * and dismissible task errors in a single centralized banner.
 */
@Composable
fun TaskStatusBanner(
    taskState: TaskUiState,
    isDark: Boolean,
    accent: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onDismissError: () -> Unit = {}
) {
    val err = taskState.error
    if (!taskState.isBusy && err == null) return
    Surface(
        shape = RoundedCornerShape(DesignSystemTokens.RadiusMd),
        color = if (err != null) MaterialTheme.colorScheme.errorContainer else liquidGlassFill(isDark),
        border = BorderStroke(
            DesignSystemTokens.CardBorderWidth,
            if (err != null) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else borderColor
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DesignSystemTokens.SpaceMd, vertical = DesignSystemTokens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignSystemTokens.SpaceSm)
        ) {
            if (taskState.isBusy) {
                ApexIcon(id = taskState.activeIcon ?: ApexIconId.VIEW_PDF, contentDescription = null, modifier = Modifier.size(26.dp), tile = true, tint = Color.White, animate = true)
                Text(
                    text = taskState.activeLabel.ifBlank { stringResource(R.string.app_name) + "…" },
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
            } else if (err != null) {
                Text(
                    text = err.message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismissError) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}
