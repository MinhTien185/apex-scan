# ApexScan PDF (Android) — v5.10.0

**English** | **Tiếng Việt**

Modern Android PDF document scanner and offline PDF toolkit built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **CameraX 1.4.1**. Features real-time scanning with live coaching, multi-paper adaptive filters, 21+ offline PDF tools, 7 interchangeable PDF viewer themes, **ApexIcons** task-matched animations, 13 selectable launcher icons, **Open PDF with ApexScan**, and **GitHub Secrets** CI/CD signing.

---

## Có gì mới / What's New (v5.10.0 / build 59)

- **Upgraded Pure-Kotlin Scan Algorithms (`DocumentEnhancementMath.kt`)**: Sauvola adaptive binarization using dual integral images ($O(1)$ per pixel), local background illumination division with per-pixel anti-clip gain field (preserves red stamps & colored ink), and two-stage horizontal projection-profile deskew estimation with guard rails.

- **Task-Matched Loading Animations (Animation theo đúng tác vụ)**: Processing overlay and `TaskStatusBanner` display the live animated `ApexIcon` of the active task (`PDF_IMAGES`, `COMPRESS`, `SPLIT`, `OCR`, `WORD`, `EXCEL`, `SIGN`, etc.) instead of a generic spinner, while respecting Android's system Reduced Motion setting (`ANIMATOR_DURATION_SCALE`).
- **Synced ApexIcons Across All 7 Viewers**: Unified `ApexIcons` mapping inside `Adobe`, `CamScanner`, `Drive`, `OneDrive`, `QuickLook`, `Word`, and `WPS` viewers (`ViewerApexIcons.kt`), with lively synchronized animations in both `AnimatedToolIcon` and `ToolGridSheet`.
- **Open PDF with ApexScan**: Registered `ACTION_VIEW` intent filter for `application/pdf` (`content://` & `file://`) with `singleTop` handling, safe local import into app storage, page counting, and SHA-256 checksum calculation.
- **Crash-Free Sharing & External Open**: Extracted `ExternalFileBridge.kt` to guard `FileProvider` URIs, attach `ClipData.newRawUri`, set `FLAG_GRANT_READ_URI_PERMISSION`, sanitize filenames (blocking path traversal while preserving Vietnamese Unicode), and show user-friendly Snackbar errors.
- **Backup & Preferences Contract**: Single source of truth `PreferencesContract.SETTINGS_PREF_FILE = "apexscan_settings_v2"`, synced cleanly with `backup_rules.xml` and `data_extraction_rules.xml` plus `DocumentRepository.pruneMissingDocuments()`.
- **WebP Asset Optimization**: Converted all 13 `1024×1024` preview logos in `res/drawable/` to crisp `512×512` WebP (**14.27 MB → 0.33 MB**, saving **13.94 MB / 97.7%**). All 26 adaptive icon layers (`drawable-nodpi/`) and 130 launcher mipmaps (`mipmap-*`) stay PNG for full compatibility.
- **Centralized State & Modular UI**: Unified busy/error state through `ApexScanViewModel.taskState` (`StateFlow<TaskUiState>`), mounted `TaskStatusBanner`, and extracted 6 modal dialogs into `ui/components/ToolActionDialogs.kt`.

---

## Key Features / Tính năng nổi bật

- **Smart Camera Scan**: CameraX live viewfinder with real-time boundary detection, **Auto-Capture / Manual Capture**, and live coaching hints (`ScanQualityAdvisor`).
- **Multi-Paper Adaptive Filters**: Original, Magic Color, Colored Paper (preserves pastel/yellow/blue/pink tint), Crisp B&W, Grayscale, and Warm Paper.
- **Perspective & Fold Flattening**: Multi-axis skew correction, Gaussian crease flattening, and paper-tone border fill.
- **21+ Offline PDF Tools**: Merge, Split, Split Book Spread, Compress, Organize Pages (`PdfPageOrganizerScreen`), True Redaction (`PdfProToolkit`), OCR Text Extraction, Document Intelligence (8 VI/EN categories), Sign PDF & Drag/Slider Placement (`PdfPlacementScreen`), Full & Split (Giáp-lai) Stamps, Logo Watermark, Text Watermark, Remove Stamp, Timestamp, Restore Photo, ID Card to PDF, QR Scanner & Generator, Lock PDF, Print, Export Word/Excel, PDF to Images / Long Image.
- **Document Manager & Backup**: Folders, favorites, trash/restore with undo, batch actions, search/filter (`DocumentQueryEngine`), CSV/Markdown library export (`LibraryBackupManager`).
- **13 Launcher Icons**: Default, Dark, Liquid Light, Liquid Dark, Lunar New Year, New Year, Noel, Halloween, Cyan, Violet, Gold, Green, and Pink.
- **Bilingual UI (EN / VI)**: Complete runtime toggle between English and Vietnamese (`344` / `344` synced string resources).

---

## Architecture / Cấu trúc dự án

```text
app/src/main/java/com/apexscan/pdf/
├── core/          # AppResult, AppErrorCode, error taxonomy
├── domain/        # documents, scanner, pdf, ocr, backup use cases
├── data/          # DocumentRepository, AppSettingsStore, local/ExternalFileBridge, preferences/PreferencesContract
├── image/         # ScanQualityAdvisor, filters & warping
├── pdf/           # PdfToolkit, PdfExtendedToolkit, PdfProToolkit, DocumentIntelligenceEngine
└── ui/
    ├── navigation/
    ├── dashboard/
    ├── documents/
    ├── scanner/
    ├── pdf/       # organizer, editor, viewer (7 themes + ApexIcons), export
    ├── tools/
    ├── tasks/     # TaskStatusBanner (StateFlow<TaskUiState>)
    ├── settings/
    └── components/# ApexIcons, AnimatedToolIcon, AnimatedNavIcon, ToolActionDialogs, DesignSystemTokens
```

---

## Security & Signing / Bảo mật & Ký số

- **No committed secrets**: `*.jks`, `*.keystore`, `keystore.properties`, and `keystore_b64.txt` are git-ignored and excluded from source ZIPs. See `keystore.properties.example` for local setup.
- **Separated Debug/Release signing**: `debug` builds always use the standard debug key; `release` builds use `fixedRelease` only when signing credentials are provided via **GitHub Secrets** or local `keystore.properties`.
- **GitHub Secrets required for signed Release CI**:
  - `KEYSTORE_BASE64`
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
- **Backup allowlist**: Only UI preferences (`apexscan_settings_v2.xml`) are included in Android Cloud Backup & Device Transfer; documents, notes, signatures, and caches stay local.

---

## Testing & CI/CD

- **11 JVM unit test files** under `app/src/test/java/com/apexscan/pdf/` covering `DocumentQueryEngine`, `ProPdfEngines`, `ScanQualityAdvisor`, `DocumentIntelligenceEngine`, `LibraryBackupManager`, `ArchitectureUseCases`, `PreferencesBackupContractTest`, `ExternalFileBridgeAndRestoreTest`, and more.
- **GitHub Actions (`.github/workflows/build-apk.yml`)**: Automatically runs after `"Unzip and Update"` (or manual `workflow_dispatch`), removes any legacy duplicate logo PNGs if WebP exists, runs `testDebugUnitTest` and `assembleRelease`, verifies SHA-256 signature with `apksigner`, logs APK size into `$GITHUB_STEP_SUMMARY`, and organizes outputs under `releases/v<version>/`.

### v5.10.0 Offline Document Enhancement Algorithms
- **HSV Wrap-Around Red/Blue Stamp Removal + CMYK Black-Channel Preservation**: Isolates red (`H ∈ [0°..24°] ∪ [328°..360°]`) and blue (`H ∈ [182°..262°]`) seals with 1-px halo suppression while preserving dark printed text overlapped by translucent stamps via `K = 1 - max(R,G,B)/255`, plus adaptive **Otsu** watermark cutoff.
- **Percentile Contrast Stretch (1%–99%) & Gamma Lift**: Outlier-resistant histogram clipping in `restorePhotoToGallery` so dead/hot pixels never ruin photo restoration.
- **Signature Extraction (Otsu + 3×3 Morphological Closing)**: Pure-Kotlin transparent background remover bridging broken pen strokes.
