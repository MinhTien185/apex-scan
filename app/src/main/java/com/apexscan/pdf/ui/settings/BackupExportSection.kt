package com.apexscan.pdf.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.apexscan.pdf.R
import com.apexscan.pdf.ui.components.DesignSystemTokens

/**
 * Settings section exposing LibraryBackupManager CSV & Markdown exports.
 */
@Composable
fun BackupExportSection(
    onExportCsv: () -> Unit,
    onExportMarkdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DesignSystemTokens.SpaceSm)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DesignSystemTokens.SpaceSm)) {
            OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.eco_export_csv))
            }
            OutlinedButton(onClick = onExportMarkdown, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.eco_export_markdown))
            }
        }
    }
}
