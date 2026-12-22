#!/usr/bin/env bash
set -euo pipefail

VERSION="${1:-1.0.0}"
OUT_DIR="releases/v${VERSION}"
TMP_EXTRACT="/tmp/apexscan_unzip_$$"

rm -rf "$OUT_DIR" "$TMP_EXTRACT"
mkdir -p "$OUT_DIR/apk" "$OUT_DIR/checksums" "$OUT_DIR/metadata" "$OUT_DIR/unpacked_contents" "$TMP_EXTRACT"

# Copy built APKs
find app/build/outputs/apk -type f -name "*.apk" | while read -r apk; do
  cp "$apk" "$OUT_DIR/apk/"
done

# Generate SHA-256 checksums for each APK
(
  cd "$OUT_DIR/apk"
  sha256sum *.apk > "../checksums/SHA256SUMS.txt"
)

# Copy certificate fingerprint metadata if present
if [ -f "signing/SHA256_FINGERPRINT.txt" ]; then
  cp "signing/SHA256_FINGERPRINT.txt" "$OUT_DIR/metadata/SIGNING_SHA256.txt"
fi

# Unzip the primary release APK (if present) to inspect & archive structured assets
RELEASE_APK=$(find "$OUT_DIR/apk" -type f -name "*release*.apk" | head -n 1 || true)
if [ -n "$RELEASE_APK" ]; then
  unzip -q -o "$RELEASE_APK" -d "$TMP_EXTRACT"
  mkdir -p "$OUT_DIR/unpacked_contents/manifest"            "$OUT_DIR/unpacked_contents/dex"            "$OUT_DIR/unpacked_contents/resources"            "$OUT_DIR/unpacked_contents/meta_inf"
  [ -f "$TMP_EXTRACT/AndroidManifest.xml" ] && cp "$TMP_EXTRACT/AndroidManifest.xml" "$OUT_DIR/unpacked_contents/manifest/"
  find "$TMP_EXTRACT" -maxdepth 1 -name "*.dex" -exec cp {} "$OUT_DIR/unpacked_contents/dex/" \;
  [ -d "$TMP_EXTRACT/META-INF" ] && cp -r "$TMP_EXTRACT/META-INF/." "$OUT_DIR/unpacked_contents/meta_inf/"
  [ -d "$TMP_EXTRACT/res" ] && find "$TMP_EXTRACT/res" -maxdepth 2 -type f | head -n 50 | while read -r rf; do
    rel="${rf#$TMP_EXTRACT/res/}"
    mkdir -p "$OUT_DIR/unpacked_contents/resources/$(dirname "$rel")"
    cp "$rf" "$OUT_DIR/unpacked_contents/resources/$rel"
  done
  ls -lh "$TMP_EXTRACT" > "$OUT_DIR/metadata/APK_STRUCTURE.txt"
fi

# Build a clean summary manifest JSON
cat > "$OUT_DIR/metadata/release-info.json" <<EOF
{
  "app": "ApexScan PDF",
  "package": "com.apexscan.pdf",
  "version": "${VERSION}",
  "signature_algorithm": "SHA256withRSA",
  "built_at_utc": "$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
}
EOF

rm -rf "$TMP_EXTRACT"
echo "Organized release files into: $OUT_DIR"
find "$OUT_DIR" -maxdepth 3 -type f | sort
