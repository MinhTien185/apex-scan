package com.apexscan.pdf.pdf

/**
 * Structured OCR entity extractor inspired by camera-scan's DocumentDataExtractor.
 * Localized for Vietnam (+84 / VND / dd/MM/yyyy) and international documents.
 */
data class ExtractedEntities(
    val emails: List<String>,
    val phones: List<String>,
    val dates: List<String>,
    val amounts: List<String>,
    val urls: List<String>
) {
    fun isEmpty(): Boolean =
        emails.isEmpty() && phones.isEmpty() && dates.isEmpty() && amounts.isEmpty() && urls.isEmpty()

    fun formatSummary(isVietnamese: Boolean): String {
        if (isEmpty()) return ""
        val sb = StringBuilder()
        sb.append(if (isVietnamese) "\n\n─── Thông tin trích xuất tự động ───" else "\n\n─── Auto-Extracted Entities ───")
        if (emails.isNotEmpty()) sb.append("\n• Email: ").append(emails.joinToString(", "))
        if (phones.isNotEmpty()) sb.append(if (isVietnamese) "\n• SĐT: " else "\n• Phone: ").append(phones.joinToString(", "))
        if (dates.isNotEmpty()) sb.append(if (isVietnamese) "\n• Ngày: " else "\n• Date: ").append(dates.joinToString(", "))
        if (amounts.isNotEmpty()) sb.append(if (isVietnamese) "\n• Số tiền: " else "\n• Amount: ").append(amounts.joinToString(", "))
        if (urls.isNotEmpty()) sb.append("\n• Link: ").append(urls.joinToString(", "))
        return sb.toString()
    }
}

object SmartOcrExtractor {
    private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val PHONE_REGEX = Regex("""(?<!\d)(?:\+84|84|0)[0-9() .-]{8,13}(?!\d)""")
    private val DATE_REGEX = Regex("""\b(?:[0-3]?\d[./-][01]?\d[./-](?:19|20)?\d{2}|(?:19|20)\d{2}[./-][01]?\d[./-][0-3]?\d)\b""")
    private val AMOUNT_REGEX = Regex("""(?i)(?:(?:VND|VNĐ|USD|EUR|GBP|Rp|IDR|[$€£₫])\s?\d[\d.,]*|\d[\d.,]*\s?(?:VND|VNĐ|đồng|₫|đ|k|tr|triệu|tỷ)\b)""")
    private val URL_REGEX = Regex("""https?://[^\s<>"']+""")

    fun extract(text: String): ExtractedEntities {
        if (text.isBlank()) {
            return ExtractedEntities(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        }
        return ExtractedEntities(
            emails = collectUnique(text, EMAIL_REGEX),
            phones = collectUnique(text, PHONE_REGEX),
            dates = collectUnique(text, DATE_REGEX),
            amounts = collectUnique(text, AMOUNT_REGEX),
            urls = collectUnique(text, URL_REGEX)
        )
    }

    private fun collectUnique(text: String, regex: Regex, limit: Int = 20): List<String> {
        val out = LinkedHashSet<String>()
        for (m in regex.findAll(text)) {
            val v = m.value.trim().trimEnd('.', ',', ';')
            if (v.isNotBlank()) out.add(v)
            if (out.size >= limit) break
        }
        return out.toList()
    }
}
