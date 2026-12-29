package com.apexscan.pdf.pdf

import java.util.UUID

/**
 * Immutable plan item describing one output page in the PDF Page Organizer (ApexScan 4.2 P1).
 */
data class PagePlanItem(
    val sourceIndex: Int,
    val rotationDegrees: Int = 0,
    val id: String = UUID.randomUUID().toString()
)

object PagePlanEngine {

    fun initialPlan(pageCount: Int): List<PagePlanItem> {
        if (pageCount <= 0) return emptyList()
        return (0 until pageCount).map { PagePlanItem(sourceIndex = it) }
    }

    fun normalizeRotation(deg: Int): Int {
        val m = deg % 360
        return if (m < 0) m + 360 else m
    }

    fun move(plan: List<PagePlanItem>, fromIndex: Int, toIndex: Int): List<PagePlanItem> {
        if (fromIndex !in plan.indices || toIndex !in plan.indices || fromIndex == toIndex) {
            return plan
        }
        val mutable = plan.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun rotate(plan: List<PagePlanItem>, index: Int, deltaDegrees: Int = 90): List<PagePlanItem> {
        if (index !in plan.indices) return plan
        return plan.mapIndexed { i, item ->
            if (i == index) {
                item.copy(rotationDegrees = normalizeRotation(item.rotationDegrees + deltaDegrees))
            } else {
                item
            }
        }
    }

    fun duplicate(plan: List<PagePlanItem>, index: Int): List<PagePlanItem> {
        if (index !in plan.indices) return plan
        val mutable = plan.toMutableList()
        val src = mutable[index]
        mutable.add(index + 1, PagePlanItem(sourceIndex = src.sourceIndex, rotationDegrees = src.rotationDegrees))
        return mutable
    }

    fun remove(plan: List<PagePlanItem>, index: Int): List<PagePlanItem> {
        if (index !in plan.indices || plan.size <= 1) return plan
        return plan.toMutableList().also { it.removeAt(index) }
    }
}
