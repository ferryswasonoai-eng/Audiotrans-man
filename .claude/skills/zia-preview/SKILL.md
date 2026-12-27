---
name: zia-preview
description: Melihat tampilan Zia English Course sebagai gambar tanpa HP atau emulator. Pakai saat diminta menampilkan app secara visual, atau setelah mengubah UI Zia.
---

# Pratinjau tampilan Zia

1. Push ke branch `claude/zia-preview-<topik>`; workflow **Zia Screenshots** berjalan otomatis (±2–4 menit).
2. Setelah sukses, unduh dari
   `https://github.com/ferryswasonoai-eng/Audiotrans-man/releases/download/zia-preview/<nama>.png`:
   `01_home`, `02_vocab`, `03_dialogue`, `04_quiz`, `05_quiz_wrong`, `06_quiz_right`, `07_stories`, `08_radio`, `09_talk`, `10_home_step129`, `11_quiz_step129`.
3. Buka gambarnya dan periksa teks terpotong atau tumpang tindih sebelum melapor.

Catatan:
- Pre-release `zia-preview` dipakai bersama semua branch: pastikan run terakhir memang milik commit Anda.
- Tur ada di `app/src/test/java/com/ferry/zia/ScreenshotTest.kt` dan mencari teks seperti "STEP 1", "Stories & Radio", "Talk with AI". Sesuaikan bila label berubah.
- Jam animasi dibekukan; `captureToImage` dan `waitForIdle` akan timeout di sini, jadi pertahankan cara gambar `decorView`.
- Layar Talk selalu menampilkan "Pengenal suara tidak ada" karena Robolectric tidak punya layanan itu. Tombol Perbarui bisa muncul atau tidak, tergantung jaringan.
