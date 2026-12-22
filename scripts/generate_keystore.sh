#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_PATH="${1:-app/signing/apexscan-fixed.jks}"
KEY_ALIAS="${2:-apexscan}"
KEYSTORE_PASS="${3:-ApexScan2026!}"
DNAME="${4:-CN=ApexScan PDF, OU=Mobile Engineering, O=ApexScan, L=Hanoi, S=Hanoi, C=VN}"

mkdir -p "$(dirname "$KEYSTORE_PATH")" signing

keytool -genkeypair -v   -keystore "$KEYSTORE_PATH"   -storetype JKS   -alias "$KEY_ALIAS"   -keyalg RSA   -keysize 2048   -sigalg SHA256withRSA   -validity 10000   -storepass "$KEYSTORE_PASS"   -keypass "$KEYSTORE_PASS"   -dname "$DNAME"

keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$KEYSTORE_PASS" -alias "$KEY_ALIAS"   > signing/SHA256_FINGERPRINT.txt

echo "Generated keystore at: $KEYSTORE_PATH"
grep -E "Alias name:|Signature algorithm name:|SHA256:" signing/SHA256_FINGERPRINT.txt
