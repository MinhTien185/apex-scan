package com.apexscan.pdf.ui.documents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.apexscan.pdf.R
import com.apexscan.pdf.pdf.DocumentInsight
import com.apexscan.pdf.ui.components.DesignSystemTokens

/**
 * Modal dialog displaying offline DocumentIntelligenceEngine classification,
 * suggested filename, detected key fields, and quick summary lines.
 */
@Composable
fun DocumentInsightDialog(
    insight: DocumentInsight,
    useVietnamese: Boolean,
    onDismiss: () -> Unit
) {
    val categoryName = if (useVietnamese) insight.category.suggestedFolderVi else insight.category.suggestedFolderEn
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.intel_summary_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DesignSystemTokens.SpaceSm)
            ) {
                Text(
                    stringResource(R.string.intel_category_label, categoryName),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    stringResource(R.string.intel_suggested_title, insight.suggestedTitle),
                    style = MaterialTheme.typography.bodySmall
                )
                val fields = insight.keyFields
                val fieldLines = buildList {
                    if (fields.dates.isNotEmpty()) add("📅 " + fields.dates.joinToString(", "))
                    if (fields.amounts.isNotEmpty()) add("💰 " + fields.amounts.joinToString(", "))
                    if (fields.emails.isNotEmpty()) add("✉️ " + fields.emails.joinToString(", "))
                    if (fields.phones.isNotEmpty()) add("📞 " + fields.phones.joinToString(", "))
                }
                if (fieldLines.isNotEmpty()) {
                    Text(
                        stringResource(R.string.intel_fields_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    fieldLines.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (insight.summaryLines.isNotEmpty()) {
                    insight.summaryLines.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
