package com.apexscan.pdf.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.apexscan.pdf.ui.theme.liquidGlassFill

/**
 * Compact reusable dashboard summary KPI card.
 */
@Composable
fun DashboardSummaryCard(
    docCountLabel: String,
    pageCountLabel: String,
    isDark: Boolean,
    accent: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(DesignSystemTokens.RadiusLg),
        color = liquidGlassFill(isDark),
        border = BorderStroke(DesignSystemTokens.CardBorderWidth, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(DesignSystemTokens.SpaceLg),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(docCountLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
            }
            Column {
                Text(pageCountLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
