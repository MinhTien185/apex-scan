package com.apexscan.pdf.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import com.apexscan.pdf.core.AppError
import com.apexscan.pdf.core.mapThrowableToAppError
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.ui.components.ApexIconId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Immutable UI state for long-running background PDF/OCR/export tasks.
 */
data class TaskUiState(
    val isBusy: Boolean = false,
    val activeLabel: String = "",
    val activeIcon: ApexIconId? = null,
    val progress: Float? = null,
    val error: AppError? = null
)

/**
 * Holds active scanning session pages and standardized task state across configuration
 * changes and screen recreation so users never lose captured pages or error context.
 */
class ApexScanViewModel : ViewModel() {
    val sessionPages = mutableStateListOf<ScannedPage>()

    private val _taskState = MutableStateFlow(TaskUiState())
    val taskState: StateFlow<TaskUiState> = _taskState.asStateFlow()

    fun startTask(label: String = "", icon: ApexIconId? = null) {
        _taskState.value = TaskUiState(isBusy = true, activeLabel = label, activeIcon = icon, progress = null, error = null)
    }

    fun updateProgress(progress: Float?) {
        _taskState.update { it.copy(progress = progress?.coerceIn(0f, 1f)) }
    }

    fun finishTask() {
        _taskState.value = TaskUiState()
    }

    fun failTask(throwable: Throwable) {
        _taskState.value = TaskUiState(isBusy = false, error = mapThrowableToAppError(throwable))
    }

    fun clearError() {
        _taskState.update { it.copy(error = null) }
    }
}
