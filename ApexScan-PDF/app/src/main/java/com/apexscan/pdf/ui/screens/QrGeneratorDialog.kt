package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.pdf.QrContentType
import com.apexscan.pdf.pdf.QrGeneratorEngine
import java.io.File

@Composable
fun QrGeneratorDialog(
    onDismiss: () -> Unit,
    onShareQrFile: (File) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(QrContentType.TEXT) }
    var primaryText by remember { mutableStateOf("") }
    var secondaryText by remember { mutableStateOf("") }
    var tertiaryText by remember { mutableStateOf("") }

    val payload = remember(mode, primaryText, secondaryText, tertiaryText) {
        when (mode) {
            QrContentType.TEXT, QrContentType.URL -> primaryText.trim()
            QrContentType.PHONE -> if (primaryText.isBlank()) "" else "tel:${primaryText.trim()}"
            QrContentType.EMAIL -> if (primaryText.isBlank()) "" else "mailto:${primaryText.trim()}"
            QrContentType.WIFI -> if (primaryText.isBlank()) "" else QrGeneratorEngine.formatWifi(primaryText.trim(), secondaryText)
            QrContentType.VCARD -> if (primaryText.isBlank()) "" else QrGeneratorEngine.formatVCard(primaryText.trim(), secondaryText.trim(), tertiaryText.trim())
        }
    }

    val previewBitmap: Bitmap? = remember(payload) {
        if (payload.isBlank()) null
        else runCatching { QrGeneratorEngine.generateQrBitmap(payload, sizePx = 480) }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
        title = { Text(stringResource(R.string.tool_qr_generate), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = mode == QrContentType.TEXT, onClick = { mode = QrContentType.TEXT }, label = { Text(stringResource(R.string.qr_type_text)) })
                    FilterChip(selected = mode == QrContentType.WIFI, onClick = { mode = QrContentType.WIFI }, label = { Text("Wi-Fi") })
                    FilterChip(selected = mode == QrContentType.PHONE, onClick = { mode = QrContentType.PHONE }, label = { Text(stringResource(R.string.qr_type_phone)) })
                    FilterChip(selected = mode == QrContentType.EMAIL, onClick = { mode = QrContentType.EMAIL }, label = { Text("Email") })
                    FilterChip(selected = mode == QrContentType.VCARD, onClick = { mode = QrContentType.VCARD }, label = { Text("vCard") })
                }

                OutlinedTextField(
                    value = primaryText,
                    onValueChange = { primaryText = it },
                    singleLine = mode != QrContentType.TEXT,
                    label = {
                        Text(
                            when (mode) {
                                QrContentType.WIFI -> stringResource(R.string.qr_wifi_ssid)
                                QrContentType.PHONE -> stringResource(R.string.qr_type_phone)
                                QrContentType.EMAIL -> "Email"
                                QrContentType.VCARD -> stringResource(R.string.qr_vcard_name)
                                else -> stringResource(R.string.qr_input_hint)
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (mode == QrContentType.WIFI || mode == QrContentType.VCARD) {
                    OutlinedTextField(
                        value = secondaryText,
                        onValueChange = { secondaryText = it },
                        singleLine = true,
                        label = { Text(if (mode == QrContentType.WIFI) stringResource(R.string.pdf_password_hint) else stringResource(R.string.qr_type_phone)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (mode == QrContentType.VCARD) {
                    OutlinedTextField(
                        value = tertiaryText,
                        onValueChange = { tertiaryText = it },
                        singleLine = true,
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.size(180.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.background(Color.White).padding(10.dp)) {
                        if (previewBitmap != null) {
                            Image(bitmap = previewBitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(160.dp))
                        } else {
                            Text(
                                stringResource(R.string.qr_preview_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = payload.isNotBlank(),
                onClick = {
                    val file = runCatching { QrGeneratorEngine.saveQrPng(context, payload) }.getOrNull()
                    if (file != null) onShareQrFile(file)
                }
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_share))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
