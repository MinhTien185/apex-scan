package com.apexscan.pdf.domain.pdf

import com.apexscan.pdf.pdf.PagePlanEngine
import com.apexscan.pdf.pdf.PagePlanItem
import com.apexscan.pdf.pdf.RedactionRect

/**
 * Domain-layer helpers for lossless page organization and redaction validation.
 */
object PdfUseCases {

    fun initialPlan(pageCount: Int): List<PagePlanItem> = PagePlanEngine.initialPlan(pageCount)

    fun movePage(plan: List<PagePlanItem>, from: Int, to: Int): List<PagePlanItem> =
        PagePlanEngine.move(plan, from, to)

    fun rotatePage(plan: List<PagePlanItem>, index: Int, deltaDegrees: Int = 90): List<PagePlanItem> =
        PagePlanEngine.rotate(plan, index, deltaDegrees)

    fun duplicatePage(plan: List<PagePlanItem>, index: Int): List<PagePlanItem> =
        PagePlanEngine.duplicate(plan, index)

    fun removePage(plan: List<PagePlanItem>, index: Int): List<PagePlanItem> =
        PagePlanEngine.remove(plan, index)

    fun filterValidRedactions(redactions: List<RedactionRect>, pageCount: Int): List<RedactionRect> {
        if (pageCount <= 0) return emptyList()
        return redactions.filter { r ->
            r.pageIndex in 0 until pageCount &&
                r.widthNorm > 0.005f &&
                r.heightNorm > 0.005f
        }
    }
}
