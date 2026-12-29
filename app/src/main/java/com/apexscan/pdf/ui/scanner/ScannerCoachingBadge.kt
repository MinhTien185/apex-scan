package com.apexscan.pdf.ui.scanner

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.apexscan.pdf.ui.components.DesignSystemTokens

/**
 * Reusable high-contrast coaching status pill for camera viewfinder overlays.
 */
@Composable
fun ScannerCoachingBadge(
    text: String,
    tint: Color,
    isReady: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(DesignSystemTokens.RadiusXl),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = tint,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isReady) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = DesignSystemTokens.SpaceLg, vertical = DesignSystemTokens.SpaceSm)
        )
    }
}
