# Keputusan desain Zia

Ringkasan percakapan pengembangan, Desember 2026. Isinya keputusan dan alasannya, bukan transkrip.

## Produk
| Keputusan | Alasan |
|---|---|
| Alur step: Vocabulary → Dialogue → Quiz, lulus ≥ 3 dari 5 untuk membuka step berikutnya | Permintaan awal: kursus pemula bergaya BBC Learning English. Materi ditulis sendiri, tidak menyalin BBC |
| 130 step: 1–35 (A1–B2), 36–70 (B2), 71–100 (C1), 101–130 (bahasa Inggris korporasi) | Kursus diminta diperluas bertahap: 5 → 10 → 25 → 35 → 130. Tingkat CEFR adalah penilaian penulis materi, bukan uji resmi |
| Mulai Step 26, soal punya 4 pilihan | Diminta satu tingkat lebih sulit |
| Beranda terbuka di step yang sedang dikerjakan | Menggulir 130 kartu tidak praktis |
| Karakter kucing/anjing; ikon kucing tanpa teks | Permintaan produk |

## Tampilan
| Keputusan | Alasan |
|---|---|
| Beranda bertema langit biru (`Sky.kt`); layar lain gamified (`Duo.kt`) | Mengikuti dua referensi visual dari pemilik produk |
| Font Montserrat untuk semua teks | Dipilih dari referensi terakhir; menggantikan Nunito dan Quicksand. Lisensi SIL OFL |
| Transkrip menggulir mengikuti audio | Diminta untuk Talk, Dialogue, dan Radio |

## Talk with AI
| Keputusan | Alasan |
|---|---|
| Gemini lewat Cloudflare Worker, bukan key di app | Key di APK bisa diekstrak. Worker juga membatasi laju agar kuota gratis tidak habis |
| Model utama `gemini-flash-lite-latest`, cadangan `gemini-flash-latest`, batas 20 detik per percobaan | Model utama sebelumnya pernah menggantung atau membalas 503 |
| Suara Kokoro v1.0 di HP | Suara TTS Android dinilai kurang natural dan diminta sama dengan Audiotransman. Perbandingan akustik: Sarah = `af_heart`, Mike = `am_michael`, Emma = `bf_emma`, George = `bm_george` |
| Tidak memakai Gemini TTS | Kuota gratisnya dilaporkan pengguna hanya ±10 permintaan per hari (forum, bukan angka resmi) |
| Tidak memakai Deepgram Aura di Workers AI | Suaranya berbeda dari Audiotransman, dan jatah gratis hariannya terbatas |
| Paket suara diunduh terpisah (±113 MB) | Supaya setiap pembaruan APK tidak ikut membawa model |
| `SpeechRecognizer`, bukan dialog `RecognizerIntent` | Mic harus siaga tanpa menekan tombol. Risiko: bunyi "bip" berulang di sebagian HP |

## Distribusi
| Keputusan | Alasan |
|---|---|
| APK debug lewat GitHub Releases, bukan Play Store | Pemakaian terbatas; pembaruan dilakukan dari dalam app |
| CI tetap berjalan dengan kunci acak bila secret tidak valid | Diminta agar build tidak terhambat. Akibatnya app harus di-uninstall sebelum memasang versi baru |
| AAR sherpa-onnx diunduh saat build dan dicek SHA-256 | Tidak tersedia sebagai dependensi Gradle biasa; berkasnya terlalu besar untuk di-commit |
