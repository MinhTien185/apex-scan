#!/usr/bin/env bash
set -euo pipefail
OUT_PATH="${1:-app/signing/release.jks}"
ALIAS="${2:-apexscan}"
if [ -z "${KEYSTORE_PASSWORD:-}" ]; then
  echo "ERROR: Set KEYSTORE_PASSWORD env var (never hardcode passwords)." >&2
  exit 1
fi
mkdir -p "$(dirname "$OUT_PATH")"
keytool -genkeypair -v \
  -keystore "$OUT_PATH" \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storepass "$KEYSTORE_PASSWORD" \
  -keypass "${KEY_PASSWORD:-$KEYSTORE_PASSWORD}" \
  -dname "CN=ApexScan PDF, OU=Mobile, O=ApexScan, L=Vietnam, S=VN, C=VN"
