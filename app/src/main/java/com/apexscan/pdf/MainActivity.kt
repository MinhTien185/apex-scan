package com.apexscan.pdf

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.apexscan.pdf.ui.ApexScanApp
import com.apexscan.pdf.ui.theme.ApexScanTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ApexScanTheme {
                ApexScanApp()
            }
        }
    }
}
