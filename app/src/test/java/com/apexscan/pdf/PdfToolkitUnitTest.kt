package com.apexscan.pdf

import com.apexscan.pdf.pdf.PdfToolkit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfToolkitUnitTest {

    @Test
    fun parsePageRange_singleAndRanges_returnsUniqueZeroBasedInOrder() {
        val result = PdfToolkit.parsePageRange("1, 3-5, 3, 2", maxPages = 10)
        assertEquals(listOf(0, 2, 3, 4, 1), result)
    }

    @Test
    fun parsePageRange_reversedRange_isIgnored() {
        val result = PdfToolkit.parsePageRange("5-3", maxPages = 6)
        assertTrue(result.isEmpty())
    }

    @Test
    fun parsePageRange_outOfBounds_clampsAndIgnoresInvalid() {
        val result = PdfToolkit.parsePageRange("0, 99, abc, 2-4", maxPages = 5)
        assertEquals(listOf(1, 2, 3), result)
    }

    @Test
    fun parsePageRange_emptyOrZeroMaxPages_returnsEmptyList() {
        assertTrue(PdfToolkit.parsePageRange("", maxPages = 5).isEmpty())
        assertTrue(PdfToolkit.parsePageRange("   ", maxPages = 5).isEmpty())
        assertTrue(PdfToolkit.parsePageRange("1-3", maxPages = 0).isEmpty())
    }

    @Test
    fun formatFileSize_formatsBytesKbMb() {
        assertEquals("512 B", PdfToolkit.formatFileSize(512L))
        assertEquals("2.0 KB", PdfToolkit.formatFileSize(2048L))
        assertEquals("2.00 MB", PdfToolkit.formatFileSize(2L * 1024L * 1024L))
    }
}
