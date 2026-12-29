package com.apexscan.pdf.core

import java.io.IOException
import java.util.concurrent.CancellationException

/**
 * Standardized error taxonomy for ApexScan PDF 4.0 P0 foundation.
 * Keeps engine/repository failures typed so UI can present consistent localized messages.
 */
enum class AppErrorCode {
    INVALID_INPUT,
    IO_ERROR,
    PERMISSION_DENIED,
    PDF_CORRUPTED,
    OUT_OF_MEMORY,
    STORAGE_FULL,
    CANCELLED,
    UNKNOWN
}

sealed interface AppError {
    val code: AppErrorCode
    val message: String
    val cause: Throwable?

    data class Typed(
        override val code: AppErrorCode,
        override val message: String,
        override val cause: Throwable? = null
    ) : AppError
}

sealed interface AppResult<out T> {
    data object Idle : AppResult<Nothing>
    data class Loading(val progress: Float? = null, val label: String = "") : AppResult<Nothing>
    data class Success<out T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

fun mapThrowableToAppError(throwable: Throwable): AppError {
    val rawMessage = throwable.localizedMessage ?: throwable.message ?: "Unexpected error"
    val lower = rawMessage.lowercase()
    val code = when {
        throwable is CancellationException -> AppErrorCode.CANCELLED
        throwable is SecurityException -> AppErrorCode.PERMISSION_DENIED
        throwable is OutOfMemoryError -> AppErrorCode.OUT_OF_MEMORY
        throwable is IllegalArgumentException -> AppErrorCode.INVALID_INPUT
        throwable is IOException && ("enospc" in lower || "no space" in lower || "storage full" in lower) -> AppErrorCode.STORAGE_FULL
        throwable is IOException && ("pdf" in lower && ("corrupt" in lower || "invalid" in lower || "damaged" in lower)) -> AppErrorCode.PDF_CORRUPTED
        throwable is IOException -> AppErrorCode.IO_ERROR
        else -> AppErrorCode.UNKNOWN
    }
    return AppError.Typed(code = code, message = rawMessage, cause = throwable)
}
