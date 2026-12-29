package com.apexscan.pdf

import com.apexscan.pdf.core.AppErrorCode
import com.apexscan.pdf.core.AppResult
import com.apexscan.pdf.core.mapThrowableToAppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CancellationException

class AppResultUnitTest {

    @Test
    fun mapThrowable_mapsCommonExceptionsToTypedCodes() {
        assertEquals(AppErrorCode.CANCELLED, mapThrowableToAppError(CancellationException("cancelled")).code)
        assertEquals(AppErrorCode.PERMISSION_DENIED, mapThrowableToAppError(SecurityException("denied")).code)
        assertEquals(AppErrorCode.OUT_OF_MEMORY, mapThrowableToAppError(OutOfMemoryError("oom")).code)
        assertEquals(AppErrorCode.INVALID_INPUT, mapThrowableToAppError(IllegalArgumentException("bad")).code)
        assertEquals(AppErrorCode.STORAGE_FULL, mapThrowableToAppError(IOException("No space left on device")).code)
        assertEquals(AppErrorCode.PDF_CORRUPTED, mapThrowableToAppError(IOException("Invalid PDF header")).code)
        assertEquals(AppErrorCode.IO_ERROR, mapThrowableToAppError(IOException("read failed")).code)
        assertEquals(AppErrorCode.UNKNOWN, mapThrowableToAppError(IllegalStateException("other")).code)
    }

    @Test
    fun appResult_holdsTypedStates() {
        val loading: AppResult<String> = AppResult.Loading(progress = 0.5f, label = "Export")
        val success: AppResult<String> = AppResult.Success("ok.pdf")
        val failure: AppResult<String> = AppResult.Failure(mapThrowableToAppError(IOException("boom")))

        assertTrue(loading is AppResult.Loading && loading.progress == 0.5f)
        assertTrue(success is AppResult.Success && success.data == "ok.pdf")
        assertTrue(failure is AppResult.Failure && failure.error.code == AppErrorCode.IO_ERROR)
    }
}
