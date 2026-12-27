# Audiotrans-man (monorepo)

Dua app Android yang terpisah. Jangan mencampur perubahan keduanya dalam satu pekerjaan.

| App | Folder | Package | Rilis APK |
|---|---|---|---|
| Audiotransman (pemutar audio + transkrip) | `app/`, `catalog/` | `com.ferry.audiotransman` | tag `latest` |
| Zia English Course (kursus bahasa Inggris) | `zia-english-course/` | `com.ferry.zia` | tag `zia-latest` |

Saat mengerjakan Zia, jangan ubah `app/` dan `catalog/`, kecuali diminta. Detail Zia: `zia-english-course/CLAUDE.md`.

## Dokumen
- `README.md`: Audiotransman, termasuk cara menambah episode.
- `zia-english-course/README.md`: fitur Zia, daftar step, deploy proxy AI, kunci penandatangan.
- `docs/zia/keputusan.md`: keputusan desain dan alasannya. Baca sebelum mengganti pendekatan.
- `docs/zia/status.md`: kondisi terakhir, masalah terbuka, dan langkah berikutnya. Perbarui setelah pekerjaan selesai.

## Cara kerja
- Jawab dalam Bahasa Indonesia, singkat, langsung ke inti. Klaim faktual disertai sumber; yang belum diuji dikatakan belum diuji.
- Kerjakan di branch `claude/...`. Buka PR hanya bila diminta; merge ke `main` hanya bila diminta secara eksplisit, karena merge menerbitkan APK publik.
- **Repo ini publik.** Jangan commit keystore, password, API key, data pribadi, atau isi chat mentah.
- `dl.google.com` biasanya diblokir di sesi cloud sehingga Android SDK tidak tersedia: GitHub Actions adalah satu-satunya bukti build. Tunggu hasilnya sebelum menyatakan selesai.
