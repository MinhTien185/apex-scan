package com.apexscan.pdf.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.CompressPreset
import com.apexscan.pdf.data.LogoPlacement
import kotlin.math.roundToInt

@Composable
fun LogoWatermarkOptionsDialog(
    onDismiss: () -> Unit,
    onApply: (placement: LogoPlacement, alpha: Int, scaleFraction: Float) -> Unit
) {
    var placement by remember { mutableStateOf(LogoPlacement.CENTER) }
    var opacity by remember { mutableFloatStateOf(0.35f) }
    var scaleFrac by remember { mutableFloatStateOf(0.38f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.logo_style_dialog_title)) },
        text = {
            Column {
                LogoPlacement.entries.chunked(2).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEach { p ->
                            FilterChip(
                                selected = placement == p,
                                onClick = { placement = p },
                                label = { Text(stringResource(p.labelRes)) },
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.logo_opacity_label, (opacity * 100).roundToInt()))
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.1f..0.9f)
                Text(stringResource(R.string.logo_size_label, (scaleFrac * 100).roundToInt()))
                Slider(value = scaleFrac, onValueChange = { scaleFrac = it }, valueRange = 0.16f..0.68f)
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(placement, (opacity * 255).roundToInt(), scaleFrac) }) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun SplitPdfDialog(
    pageCount: Int,
    onDismiss: () -> Unit,
    onApply: (rangeText: String) -> Unit
) {
    var rangeText by remember { mutableStateOf("1-${pageCount.coerceAtLeast(1)}") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.split_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.split_page_info, pageCount))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = rangeText,
                    onValueChange = { rangeText = it },
                    label = { Text(stringResource(R.string.split_range_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(rangeText) }) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun CompressPdfDialog(
    onDismiss: () -> Unit,
    onApply: (preset: CompressPreset) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(CompressPreset.BALANCED) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.compress_dialog_title)) },
        text = {
            Column {
                listOf(
                    CompressPreset.HIGH to R.string.compress_level_light,
                    CompressPreset.BALANCED to R.string.compress_level_balanced,
                    CompressPreset.COMPACT to R.string.compress_level_strong
                ).forEach { (preset, labelRes) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { selectedPreset = preset }.padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = selectedPreset == preset, onClick = { selectedPreset = preset })
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(labelRes))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(selectedPreset) }) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun WatermarkPdfDialog(
    onDismiss: () -> Unit,
    onApply: (stampText: String) -> Unit
) {
    val defaultStamp = stringResource(R.string.watermark_default)
    var stampText by remember { mutableStateOf(defaultStamp) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.watermark_dialog_title)) },
        text = {
            OutlinedTextField(
                value = stampText,
                onValueChange = { stampText = it },
                label = { Text(stringResource(R.string.watermark_text_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onApply(stampText) }) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun LockPdfDialog(
    onDismiss: () -> Unit,
    onApply: (password: String) -> Unit
) {
    var passwordText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lock_dialog_title)) },
        text = {
            OutlinedTextField(
                value = passwordText,
                onValueChange = { passwordText = it },
                label = { Text(stringResource(R.string.lock_password_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(enabled = passwordText.isNotBlank(), onClick = { onApply(passwordText) }) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun TextResultDialog(
    title: String,
    initialBody: String,
    onDismiss: () -> Unit,
    onCopy: (text: String) -> Unit
) {
    var body by remember(initialBody) { mutableStateOf(initialBody) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier.fillMaxWidth().height(200.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = { onCopy(body) }) { Text(stringResource(R.string.copy_text)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
