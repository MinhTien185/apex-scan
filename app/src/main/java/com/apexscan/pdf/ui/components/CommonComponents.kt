package com.apexscan.pdf.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun LanguageSwitchPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false
) {
    val contentCol = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val borderCol = if (onDarkSurface) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
    val bgCol = if (onDarkSurface) Color.White.copy(alpha = 0.14f) else Color.Transparent

    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderCol),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = bgCol,
            contentColor = contentCol
        ),
        modifier = modifier.defaultMinSize(minHeight = 36.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = contentCol
        )
    }
}
