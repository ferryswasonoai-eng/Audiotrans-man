# Zia English Course

Aplikasi Android belajar bahasa Inggris untuk pemula (A1 → A2), terinspirasi format kursus BBC Learning English. Seluruh materi ditulis sendiri (bukan salinan konten BBC).

## Fitur

### 10 Step kursus
| Step | Topik | Tata bahasa |
|---|---|---|
| 1 | Greetings & Introductions | Sapaan, *my name is* |
| 2 | Numbers & Days | Angka, hari, jam |
| 3 | Me & My Family | *am / is / are* |
| 4 | Daily Routine | Present Simple |
| 5 | Food & Shopping | *I'd like…*, *How much is it?* |
| 6 | Around Town | Arah jalan, *next to* |
| 7 | Health & Body | *have a headache*, *has a fever* |
| 8 | Hobbies & Free Time | *like + V-ing* |
| 9 | Yesterday | Past Simple (*went, ate, didn't*) |
| 10 | Weather & Plans | *will*, *going to* |

Tiap step: **Vocabulary** (kartu + suara) → **Dialogue** (shadowing) → **Quiz** 5 soal. Lulus bila ≥ 3 benar; step berikutnya terbuka.

### Stories & Radio
- **Interactive Stories**: cerita dengan karakter kucing/anjing (Mimi, Bruno, Luna, Max, Mr. Pug). Suara tiap karakter berbeda (pitch kucing tinggi, anjing rendah). Ada pilihan yang mengubah jalan cerita, lalu latihan pemahaman bacaan.
- **Zia FM Radio**: segmen siaran (berita pagi, memasak, wawancara). Teks disembunyikan secara default untuk latihan mendengarkan, ada mode putar pelan, lalu soal mendengarkan.

### Talk with AI (suara)
Ngobrol dengan Mimi (guru sabar), Bruno (teman santai), atau Max (role-play pelayan kafe). Bicara lewat mikrofon (pengenal suara Google bawaan Android) atau ketik; balasan dibacakan dengan suara karakter, kesalahan grammar dikoreksi lewat baris 💡 *Tip*.

- Tidak perlu API key di HP. App memanggil **proxy Cloudflare Worker** (`worker/`) yang menyimpan key Gemini sebagai secret dan membatasi laju per perangkat, per IP, dan global agar kuota gratis tidak habis. Percakapan dikirim ke Google Gemini lewat proxy itu.
- Model utama `gemini-flash-lite-latest` (cepat) dengan cadangan `gemini-flash-latest`, diatur lewat variabel `GEMINI_MODEL` dan `GEMINI_FALLBACK` di Worker. Balasan biasanya 2–12 detik (tergantung beban Gemini). Ketersediaan paket gratis Gemini bergantung model dan bisa berubah; cek https://ai.google.dev/gemini-api/docs/pricing.

#### Deploy proxy (sekali)
1. Buat key di https://aistudio.google.com (Get API key).
2. `cd worker && npx wrangler deploy` lalu `npx wrangler secret put GEMINI_API_KEY` (tempel key). Jangan commit key.
3. Alamat Worker dipakai di `PROXY_URL` (`Talk.kt`). Tanpa secret, Worker membalas 503 dan app menampilkan "Server AI belum diaktifkan".

### Update dari dalam app
Home menampilkan banner **Perbarui sekarang** bila ada versi baru di Release `zia-latest`. App mengunduh APK dan membuka installer Android; progres belajar tetap karena APK selalu ditandatangani dengan kunci yang sama.
- Pertama kali, Android meminta izin "pasang aplikasi dari sumber ini" untuk Zia.
- **Syarat sekali jalan:** kunci penandatangan harus ada di GitHub Secrets (`ZIA_KEYSTORE_BASE64`, `ZIA_KEYSTORE_PASSWORD`). Jalankan `scripts/make-signing-key.sh` di komputer Anda. Kunci **tidak** disimpan di repo. Tanpa secret ini CI memakai kunci acak dan installer Android akan menolak update ("konflik dengan versi terpasang").
- Instalasi dari versi lama (kunci berbeda) ke versi pertama yang memakai kunci tetap butuh **uninstall sekali**. Setelahnya cukup tekan Perbarui.

## Tampilan & font
Gaya visual terinspirasi aplikasi belajar bahasa gamified (tombol 3D tebal, kartu berbingkai, progres bulat, panel hasil kuis hijau/merah; komponen di `Duo.kt`). Seluruh teks memakai **Nunito** (SIL Open Font License, `licenses/Nunito-OFL.txt`) dengan bobot tebal, mirip gaya Feather Bold Duolingo. Feather adalah font proprietari Duolingo sehingga tidak dibundel; Nunito dipilih sebagai padanan bergaya bulat-geometris yang boleh didistribusikan. File font: `app/src/main/res/font/` (subset Latin, ±35 KB per bobot).

**Transkrip ikut audio:** Radio dan Dialogue di tiap step menyorot baris yang sedang dibacakan dan menggulir otomatis mengikutinya; Stories dan Talk menggulir ke pesan terbaru.

## Teknologi
Kotlin, Jetpack Compose (Material 3), Android TextToSpeech (aksen UK), RecognizerIntent, SharedPreferences, HttpURLConnection, Cloudflare Workers (proxy Gemini). minSdk 24.

## Build
- CI: GitHub Actions `Build Zia English Course APK` → artifact `ZiaEnglishCourse-debug`; di `main` juga dipublikasikan sebagai release **Zia English Course (latest)** (`ZiaEnglishCourse.apk` + `version.json`). `versionCode` = 100 + nomor run.
- Lokal: `cd zia-english-course && gradle assembleDebug` (JDK 17, Android SDK 34).
- Suara butuh mesin TTS di HP (Google Text-to-Speech) dengan data bahasa English (UK).

## Tambah materi
- Step: tambahkan `Lesson` di `Data.kt`.
- Cerita / radio: tambahkan `Story` / `RadioShow` di `Stories.kt`.
