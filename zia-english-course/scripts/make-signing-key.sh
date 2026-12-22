#!/usr/bin/env bash
# Buat kunci penandatangan Zia SEKALI, simpan sebagai GitHub Secrets, lalu jalankan ulang build di main.
# Jalankan di komputer Anda (butuh JDK/keytool, openssl, dan gh CLI yang sudah login ke repo ini).
# Pemakaian: ./make-signing-key.sh [owner/repo]
set -euo pipefail

REPO="${1:-ferryswasonoai-eng/Audiotrans-man}"
DIR="$HOME/zia-signing"
KS="$DIR/zia.keystore"

if [ -e "$KS" ]; then
  echo "Sudah ada $KS. Hapus dulu bila benar-benar ingin membuat kunci baru" >&2
  echo "(kunci baru = semua HP harus uninstall Zia sekali sebelum bisa update lagi)." >&2
  exit 1
fi

mkdir -p "$DIR" && chmod 700 "$DIR"
PASS="$(openssl rand -base64 24 | tr -d '=+/')"

keytool -genkeypair -keystore "$KS" -storepass "$PASS" -keypass "$PASS" -alias zia \
  -keyalg RSA -keysize 2048 -validity 36500 -dname "CN=Zia English Course"
chmod 600 "$KS"
printf '%s' "$PASS" > "$DIR/password.txt" && chmod 600 "$DIR/password.txt"

# base64 portabel (Linux & macOS), satu baris
base64 < "$KS" | tr -d '\n' | gh secret set ZIA_KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$PASS" | gh secret set ZIA_KEYSTORE_PASSWORD --repo "$REPO"

# Bangun ulang APK di main (merilis ke zia-latest dengan kunci baru)
gh workflow run build-zia.yml --repo "$REPO" --ref main

echo
echo "Selesai. Secret tersimpan di $REPO dan build di main dijalankan ulang."
echo "CADANGKAN folder $DIR (zia.keystore + password.txt) ke tempat aman."
echo "GitHub tidak bisa menampilkan secret lagi; kunci hilang = semua HP harus uninstall Zia sekali."
