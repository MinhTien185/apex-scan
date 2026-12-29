package com.apexscan.pdf.pdf

/**
 * Offline, privacy-preserving Intelligence engine (ApexScan 4.4 P2).
 * Classifies scanned Vietnamese/English documents, suggests clean titles,
 * extracts key structured fields, and creates extractive quick summaries.
 */
enum class DocumentCategory(val suggestedFolderVi: String, val suggestedFolderEn: String) {
    INVOICE("Hóa đơn", "Invoices"),
    RECEIPT("Biên lai", "Receipts"),
    CONTRACT("Hợp đồng", "Contracts"),
    ID_CARD("Giấy tờ tùy thân", "ID Cards"),
    ACADEMIC("Học tập", "Academic"),
    MEDICAL("Y tế", "Medical"),
    BANKING("Ngân hàng", "Banking"),
    GENERAL("Tài liệu", "Documents")
}

data class DocumentKeyFields(
    val dates: List<String>,
    val amounts: List<String>,
    val emails: List<String>,
    val phones: List<String>
)

data class DocumentInsight(
    val category: DocumentCategory,
    val suggestedTitle: String,
    val keyFields: DocumentKeyFields,
    val summaryLines: List<String>
)

object DocumentIntelligenceEngine {

    private val categoryKeywords: Map<DocumentCategory, List<String>> = mapOf(
        DocumentCategory.INVOICE to listOf(
            "hoa don", "hóa đơn", "gtgt", "vat", "invoice", "tax invoice", "bill to", "so hoa don", "số hóa đơn", "tong tien thanh toan", "tổng tiền thanh toán"
        ),
        DocumentCategory.RECEIPT to listOf(
            "bien lai", "biên lai", "phieu thu", "phiếu thu", "receipt", "cashier", "thank you for your purchase", "cam on quy khach", "cảm ơn quý khách", "pos"
        ),
        DocumentCategory.CONTRACT to listOf(
            "hop dong", "hợp đồng", "agreement", "contract", "ben a", "bên a", "ben b", "bên b", "dieu khoan", "điều khoản", "terms and conditions", "thoa thuan", "thỏa thuận"
        ),
        DocumentCategory.ID_CARD to listOf(
            "can cuoc", "căn cước", "cccd", "cmnd", "chung minh nhan dan", "passport", "ho chieu", "hộ chiếu", "driver license", "bang lai", "bằng lái", "identity card"
        ),
        DocumentCategory.ACADEMIC to listOf(
            "bang diem", "bảng điểm", "transcript", "de thi", "đề thi", "giao trinh", "giáo trình", "bai tap", "bài tập", "thesis", "luan van", "luận văn", "university", "dai hoc", "đại học"
        ),
        DocumentCategory.MEDICAL to listOf(
            "don thuoc", "đơn thuốc", "prescription", "xet nghiem", "xét nghiệm", "benh vien", "bệnh viện", "hospital", "clinic", "chan doan", "chẩn đoán", "diagnosis"
        ),
        DocumentCategory.BANKING to listOf(
            "sao ke", "sao kê", "bank statement", "chuyen khoan", "chuyển khoản", "so du", "số dư", "balance", "iban", "swift", "tai khoan", "tài khoản"
        )
    )

    private val dateRegex = Regex("""\b(\d{1,2}[/-]\d{1,2}[/-]\d{2,4}|\d{4}-\d{2}-\d{2})\b""")
    private val amountRegex = Regex("""(?i)(\$\s?\d{1,3}(?:,\d{3})*(?:\.\d{2})?|\d{1,3}(?:[.,]\d{3})+\s?(?:đ|vnd|usd|eur|₫))""")
    private val emailRegex = Regex("""[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}""")
    private val phoneRegex = Regex("""(?<!\d)(?:\+84|0)\d{8,10}(?!\d)""")

    fun classify(rawText: String): DocumentCategory {
        val normalized = rawText.lowercase()
        var bestCategory = DocumentCategory.GENERAL
        var bestScore = 0
        for ((cat, keywords) in categoryKeywords) {
            val score = keywords.count { kw -> normalized.contains(kw) }
            if (score > bestScore) {
                bestScore = score
                bestCategory = cat
            }
        }
        return bestCategory
    }

    fun extractKeyFields(rawText: String): DocumentKeyFields {
        val compactPhones = phoneRegex.findAll(rawText.replace(" ", "").replace("-", ""))
            .map { it.value }
            .distinct()
            .take(5)
            .toList()
        return DocumentKeyFields(
            dates = dateRegex.findAll(rawText).map { it.value }.distinct().take(5).toList(),
            amounts = amountRegex.findAll(rawText).map { it.value.trim() }.distinct().take(5).toList(),
            emails = emailRegex.findAll(rawText).map { it.value }.distinct().take(5).toList(),
            phones = compactPhones
        )
    }

    fun buildQuickSummary(rawText: String, maxLines: Int = 3): List<String> {
        if (maxLines <= 0) return emptyList()
        return rawText
            .lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 12 }
            .distinct()
            .take(maxLines)
            .map { if (it.length > 120) it.take(117) + "…" else it }
    }

    fun suggestTitle(
        rawText: String,
        category: DocumentCategory = classify(rawText),
        dateStamp: String = "",
        useVietnamese: Boolean = true
    ): String {
        val heading = rawText
            .lines()
            .map { it.trim() }
            .firstOrNull { it.length in 5..60 }
            ?.replace(Regex("[^\\p{L}\\p{N} _-]"), "")
            ?.trim()
            ?.take(42)
            .orEmpty()

        val label = if (useVietnamese) category.suggestedFolderVi else category.suggestedFolderEn
        val base = if (heading.isNotEmpty()) "$label - $heading" else label
        return if (dateStamp.isNotBlank()) "${base}_$dateStamp" else base
    }

    fun analyze(
        rawText: String,
        dateStamp: String = "",
        useVietnamese: Boolean = true
    ): DocumentInsight {
        val cat = classify(rawText)
        return DocumentInsight(
            category = cat,
            suggestedTitle = suggestTitle(rawText, cat, dateStamp, useVietnamese),
            keyFields = extractKeyFields(rawText),
            summaryLines = buildQuickSummary(rawText)
        )
    }
}
