package com.apexscan.pdf.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import com.apexscan.pdf.data.ScannedPage

/**
 * Holds active scanning session pages across configuration changes and screen recreation
 * so users never lose captured pages mid-scan.
 */
class ApexScanViewModel : ViewModel() {
    val sessionPages = mutableStateListOf<ScannedPage>()
}
