package com.apexscan.pdf.ui.screens

import android.net.Uri
import androidx.compose.runtime.Composable
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.PdfViewerStyle
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.ui.screens.viewer.AdobeViewer
import com.apexscan.pdf.ui.screens.viewer.CamScannerViewer
import com.apexscan.pdf.ui.screens.viewer.DriveViewer
import com.apexscan.pdf.ui.screens.viewer.OneDriveViewer
import com.apexscan.pdf.ui.screens.viewer.QuickLookViewer
import com.apexscan.pdf.ui.screens.viewer.ViewerHost
import com.apexscan.pdf.ui.screens.viewer.WordViewer
import com.apexscan.pdf.ui.screens.viewer.WpsViewer

/** Điều phối: mỗi kiểu xem trước có giao diện riêng trong thư mục viewer/. */
@Composable
fun PdfPreviewScreen(
    document: ScanDocument,
    viewerStyle: PdfViewerStyle = PdfViewerStyle.IOS_QUICK_LOOK,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onQuickEdit: (PdfToolType, Uri) -> Unit
) {
    ViewerHost(document, onBack, onShare, onOpenExternal, onQuickEdit) { session ->
        when (viewerStyle) {
            PdfViewerStyle.IOS_QUICK_LOOK -> QuickLookViewer(session)
            PdfViewerStyle.GOOGLE_DRIVE -> DriveViewer(session)
            PdfViewerStyle.CAMSCANNER -> CamScannerViewer(session)
            PdfViewerStyle.MICROSOFT_WORD -> WordViewer(session)
            PdfViewerStyle.ADOBE_ACROBAT -> AdobeViewer(session)
            PdfViewerStyle.WPS_OFFICE -> WpsViewer(session)
            PdfViewerStyle.ONEDRIVE -> OneDriveViewer(session)
        }
    }
}
