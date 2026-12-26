package com.apexscan.pdf.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

enum class QrContentType { TEXT, URL, WIFI, PHONE, EMAIL, VCARD }

object QrGeneratorEngine {
    fun formatWifi(ssid: String, password: String, encryption: String = "WPA"): String =
        "WIFI:T:$encryption;S:${escapeWifi(ssid)};P:${escapeWifi(password)};;"

    fun formatVCard(fullName: String, phone: String, email: String, org: String = ""): String = buildString {
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:$fullName")
        if (org.isNotBlank()) appendLine("ORG:$org")
        if (phone.isNotBlank()) appendLine("TEL:$phone")
        if (email.isNotBlank()) appendLine("EMAIL:$email")
        append("END:VCARD")
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 720,
        foreground: Int = Color.BLACK,
        background: Int = Color.WHITE
    ): Bitmap {
        require(content.isNotBlank()) { "QR content cannot be empty." }
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOffset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) foreground else background
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    fun saveQrPng(context: Context, content: String, fileName: String = "QR_${System.currentTimeMillis() % 100000}.png"): File {
        val dir = File(context.filesDir, "qrcodes").apply { mkdirs() }
        val out = File(dir, fileName)
        val bmp = generateQrBitmap(content)
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return out
    }

    private fun escapeWifi(value: String): String =
        value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")
}
