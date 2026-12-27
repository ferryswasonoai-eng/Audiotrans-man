# Status Zia

Terakhir diperbarui: 27 Desember 2026.

## Kondisi
- `main`: v1.1.47, 35 step, suara Kokoro, mic siaga.
- Branch `claude/zia-preview-130-179824165022669`: 130 step, beranda terbuka di step aktif, dan dokumen proyek ini. Build sukses, belum di-merge.

## Masalah terbuka
1. **Kunci penandatangan belum valid.** Secret `ZIA_KEYSTORE_BASE64` hanya berisi 21 karakter, padahal harus base64 dari keystore (satu baris sangat panjang).
   - Akibat: CI memakai kunci acak, tombol Perbarui tidak bisa menimpa versi terpasang, dan uninstall menghapus progres serta paket suara.
   - Perbaikan (oleh pemilik repo): jalankan `zia-english-course/scripts/make-signing-key.sh` di GitHub Codespaces atau komputer, lalu pastikan kedua secret terisi. Simpan cadangan keystore dan password di luar repo.
   - Bukti selesai: log build memuat "Kunci penandatangan tetap dipakai."
2. **PR #11 masih terbuka**, padahal isinya sudah masuk lewat PR #12. Bisa ditutup tanpa merge.

## Belum diuji di HP
- Jeda sebelum suara Kokoro terdengar, terutama di HP kelas bawah.
- Bunyi "bip" berulang dari pengenal suara saat mic siaga.
- Kemungkinan suara AI tertangkap mic lewat speaker.

## Belum ditinjau
- Materi 130 step belum ditinjau guru bahasa Inggris.
- Istilah korporasi di Step 101–130 adalah materi bahasa, bukan rujukan hukum.
- Kewajiban GPL-3.0 dari espeak-ng, bila app akan dijual atau didistribusikan tertutup.

## Ide lanjutan (belum diminta)
- Memakai suara Kokoro juga di Lesson, Stories, dan Radio.
- Membuka kunci per bagian, misalnya langsung ke Step 101 (tata kelola).
- Cadangan progres agar tidak hilang saat uninstall.
