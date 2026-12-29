# ApexScan PDF (Android)

**English** | **Tiếng Việt**

Modern, high-contrast Android PDF document scanner built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **CameraX 1.4.1**. Supports direct camera scanning with **Auto-Capture** stability detection, **Manual Capture**, multi-photo **Gallery Import**, adaptive filters tailored for **colored/pastel/aged/white paper**, **SHA-256 fixed-key APK signing**, and **English / Vietnamese** runtime switching.

---

## Key Features / Tính năng nổi bật

- **Direct Camera Scan (Quét cam trực tiếp)**: Live CameraX viewfinder with real-time document boundary detection and corner guide overlay.
- **Auto-Capture & Manual Capture (Tự chụp & Chụp thủ công)**: Frame stability & sharpness analyzer automatically captures when the document is held steady, with one-tap toggle to manual shutter.
- **Import Existing Photos (Chọn ảnh có sẵn)**: Android Photo Picker supports selecting multiple images from gallery into a single PDF.
- **Multi-Paper Adaptive Filters (Hỗ trợ đa dạng loại giấy màu sắc)**:
  - **Original / Ảnh gốc**
  - **Magic Color / Màu thông minh** (shadow removal + ink vibrancy boost)
  - **Colored Paper / Giấy màu** (preserves pastel/blue/yellow/pink paper tint while sharpening ink)
  - **Crisp B&W / Trắng đen nét** (adaptive local thresholding for white printed documents)
  - **Grayscale / Thang xám**
  - **Warm Paper / Giấy cũ** (gentle denoising for aged/yellowed pages)
- **PDF Export + SHA-256 Integrity**: Exports clean multi-page A4 PDFs via `PdfDocument`, prints real SHA-256 checksum, and shares via `FileProvider`.
- **Bilingual UI (Giao diện Anh / Việt)**: Complete `values/strings.xml` and `values-vi/strings.xml` with in-app toggle button.
- **Automated GitHub Actions CI/CD**: Auto-builds signed APKs, verifies SHA-256 certificate via `apksigner`, unzips & organizes outputs into `releases/v<version>/`, commits organized folders back to the repo, uploads artifacts, and creates GitHub Releases on tag push.

---

## Fixed SHA-256 Signing / Chữ ký cố định SHA-256

- Keystore: `app/signing/apexscan-fixed.jks`
- Algorithm: `SHA256withRSA` (2048-bit RSA, v1/v2/v3 signing enabled)
- Alias: `apexscan`
- SHA-256 Fingerprint: see `signing/SHA256_FINGERPRINT.txt`
  ```
  58:47:02:93:6C:C0:EC:38:50:3C:DC:52:12:2F:08:F7:87:04:E7:13:8E:AD:E5:A8:5E:9F:A1:37:22:97:E6:41
  ```

> **Security Tip / Lưu ý bảo mật:** Before making a GitHub repository public, move the keystore into **GitHub Secrets** (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) and remove the sample password from `keystore.properties`. The workflow automatically prefers GitHub Secrets when configured.

---

## Push to a New GitHub Repository / Đưa dự án lên GitHub

```bash
# 1. Unzip ApexScan-PDF-Android.zip and enter the folder
cd ApexScan-PDF

# 2. Initialize git repository
git init
git add .
git commit -m "feat: initial ApexScan PDF Android project with SHA-256 CI workflow"

# 3. Create new GitHub repo (using GitHub CLI) and push
gh repo create apexscan-pdf --public --source=. --remote=origin --push

# 4. Trigger a versioned release build
git tag v1.0.0
git push origin v1.0.0
```

After pushing, GitHub Actions will automatically:
1. Build `assembleRelease` & `assembleDebug` with your fixed SHA-256 signature.
2. Verify the APK signature using `apksigner`.
3. Unzip & organize files into:
   ```
   releases/v<version>/
   ├── apk/                # Signed release & debug APKs
   ├── checksums/          # SHA256SUMS.txt
   ├── metadata/           # SIGNING_SHA256.txt, APKSIGNER_VERIFY.txt, APK_STRUCTURE.txt, release-info.json
   └── unpacked_contents/  # Extracted manifest/, dex/, meta_inf/, resources/
   ```
4. Upload downloadable artifacts and commit the organized `releases/` folder to your repo.

## Roadmap 4.0–4.5 Completed
- **v4.0.0 (build 43) — P0 Foundation**: Android backup rules, standardized `AppResult`/`AppError`, immutable `TaskUiState` ViewModel, modularized `HomeBottomNav` & `HomeComponents`, JUnit 4 unit tests in CI.
- **v4.1.0 (build 44) — P1 Document Manager**: Folders, favorites, trash/restore, sorting, grid/list layout toggle, multi-select batch action bar (`DocumentQueryEngine`, `DocumentManagerBar`).
- **v4.2.0 (build 45) — P1 Pro PDF**: Lossless PDFBox page organizer (`PdfPageOrganizerScreen`), `UndoRedoStack`, true pixel-level redaction, invisible searchable OCR text layer (`PdfProToolkit`).
- **v4.3.0 (build 46) — P1 Smart Scan**: Pure JVM live coaching advisor (`ScanQualityAdvisor`) for framing area, skew angle, focus sharpness, and capture readiness in `CameraScanScreen`.
- **v4.4.0 (build 47) — P2 Intelligence**: Offline VI/EN classifier (8 categories), smart filename suggestions, key-field extraction, and extractive quick summaries (`DocumentIntelligenceEngine`).
- **v4.5.0 (build 48) — P2 Ecosystem**: Portable RFC-4180 CSV & Markdown library catalog export and identity-deduplicating merge (`LibraryBackupManager`).

## v5.0.0 (build 49) — Security, Wiring & Clean Architecture
- **Phase 1 (Security & Stability)**: Removed committed `.jks` and plaintext `keystore.properties` (GitHub Secrets-first CI); separated Debug (Android default debug key) and Release (`fixedRelease` only when secrets present) signing; fixed `backup_rules.xml` & `data_extraction_rules.xml` to exclude `documents_index.json` + `.bak` and strictly allowlist `apexscan_settings.xml`; hardened `.gitignore`.
- **Phase 2 (Feature Wiring)**: Connected `ApexScanViewModel` `TaskUiState` and `BackupUseCases` (`exportLibraryBackup` CSV/Markdown share via `FileProvider`) inside `ApexScanApp.kt`; hardened `PdfProToolkit.applyTrueRedactions` against zero-area/out-of-bounds rects; added `ArchitectureUseCasesTest.kt`.
- **Phase 3 (Clean Architecture & UI)**: Established `domain/{documents,scanner,pdf,ocr,backup}`, `data/{repository,local,preferences}`, and `ui/{navigation,dashboard,documents,scanner,pdf/{organizer,editor,viewer,export},tools,tasks,settings,components}` with `DesignSystemTokens.kt`.
