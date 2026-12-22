#!/usr/bin/env bash
# Buat kunci penandatangan Zia SEKALI, lalu simpan sebagai GitHub Secrets.
# Jalankan di komputer Anda (butuh JDK + gh CLI yang sudah login). Jangan commit file .keystore.
set -euo pipefail
REPO="${1:-ferryswasonoai-eng/Audiotrans-man}"
PASS="$(openssl rand -base64 24 | tr -d '=+/')"
KS="$(mktemp -d)/zia.keystore"
keytool -genkeypair -keystore "$KS" -storepass "$PASS" -keypass "$PASS" -alias zia \
  -keyalg RSA -keysize 2048 -validity 36500 -dname "CN=Zia English Course"
base64 -w0 "$KS" | gh secret set ZIA_KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$PASS" | gh secret set ZIA_KEYSTORE_PASSWORD --repo "$REPO"
echo "Selesai. Simpan cadangan kunci ini di tempat aman: $KS (password ada di GitHub Secrets saja)."
echo "Tanpa cadangan, kunci yang hilang berarti semua HP harus uninstall sebelum bisa update lagi."
