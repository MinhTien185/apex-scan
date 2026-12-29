package com.apexscan.pdf.ui.pdf.organizer

import com.apexscan.pdf.pdf.PagePlanItem

/**
 * Immutable UI state contract for PDF Page Organizer screen.
 */
data class OrganizerUiState(
    val plan: List<PagePlanItem> = emptyList(),
    val isLoading: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val errorMessage: String? = null
)
