# Zia English Course

Aplikasi Android belajar bahasa Inggris untuk pemula (A1 → B2), terinspirasi format kursus BBC Learning English. Seluruh materi ditulis sendiri (bukan salinan konten BBC).

## Fitur

### 35 Step kursus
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
| 11 | Shopping & Clothes | *Can I try it on?*, ukuran, diskon |
| 12 | Food & Restaurant | *I would like…*, memesan, tagihan |
| 13 | Directions & Transport | *turn left/right*, *next to* |
| 14 | Right Now (-ing) | Present Continuous |
| 15 | Habits & Frequency | *always, usually, sometimes, never* |
| 16 | Comparisons | *-er than*, *the best*, *as … as* |
| 17 | Travel & Airport | Paspor, bagasi, penerbangan |
| 18 | At the Hotel | Reservasi, *check in / out* |
| 19 | Phone Calls & Messages | *Hold on*, *call back*, *text* |
| 20 | Jobs & Workplace | Kantor, rapat, *deadline* |
| 21 | Can, Must, Should | Modal: kemampuan, keharusan, saran |
| 22 | Have You Ever...? | Present Perfect dasar |
| 23 | Feelings & Opinions | *I think*, *I agree / disagree* |
| 24 | Home & Neighbourhood | *there is / there are*, ruangan |
| 25 | Invitations & Plans | *Would you like to…?*, menerima/menolak |
| 26 | Conditionals 1 & 2 | *if + present / if + past*, *unless*, *wish* |
| 27 | Third Conditional & Regrets | *if + had + V3*, *should have* |
| 28 | Passive Voice | *is/was/has been + V3* |
| 29 | Reported Speech | *said that…*, mundur satu tingkat waktu |
| 30 | Relative Clauses | *who, which, that, whose, where* |
| 31 | Phrasal Verbs at Work | *carry out, look into, follow up* |
| 32 | Formal Emails | salam/penutup resmi, *I am writing to* |
| 33 | Meetings & Minutes | agenda, kuorum, *motion*, notulen |
| 34 | Presentations & Trends | *increase, peak, in conclusion* |
| 35 | Opinions & Polite Disagreement | *I see your point, but…*, kompromi |

Tiap step: **Vocabulary** (kartu + suara) → **Dialogue** (shadowing) → **Quiz** 5 soal. Lulus bila ≥ 3 benar; step berikutnya terbuka.

### Stories & Radio
- **Interactive Stories**: cerita dengan karakter kucing/anjing (Mimi, Bruno, Luna, Max, Mr. Pug). Suara tiap karakter berbeda (pitch kucing tinggi, anjing rendah). Ada pilihan yang mengubah jalan cerita, lalu latihan pemahaman bacaan.
- **Zia FM Radio**: segmen siaran (berita pagi, memasak, wawancara). Teks disembunyikan secara default untuk latihan mendengarkan, ada mode putar pelan, lalu soal mendengarkan.

### Talk with AI (suara)
Ngobrol dengan Mimi (guru sabar), Bruno (teman santai), atau Max (role-play pelayan kafe). Kesalahan grammar dikoreksi lewat baris 💡 *Tip*.

- **Mic siaga (hands-free)**: setelah izin mikrofon diberikan, app langsung mendengarkan setiap giliran pengguna, tanpa menekan tombol. Mic berhenti saat AI berpikir/bicara dan saat layar ditutup. Ketuk ✋ untuk memotong AI, 🎤 untuk mematikan mic.
- **Suara natural**: model Kokoro v1.0 berjalan di HP, dengan suara yang sama seperti pemeran Audiotransman: Mimi = Sarah (`af_heart`), Bruno = Mike (`am_michael`), Max = George (`bm_george`). Paket ±113 MB diunduh sekali dari pre-release `zia-voice` (dibuat workflow `voice-zia.yml`). Tanpa paket itu, app memakai TTS bawaan Android.
- Lisensi: sherpa-onnx dan Kokoro Apache-2.0; pustaka native sherpa-onnx memuat espeak-ng (GPL-3.0). Tinjau kewajiban GPL sebelum mendistribusikan app secara tertutup/komersial.

- Tidak perlu API key di HP. App memanggil **proxy Cloudflare Worker** (`worker/`) yang menyimpan key Gemini sebagai secret dan membatasi laju per perangkat, per IP, dan global agar kuota gratis tidak habis. Percakapan dikirim ke Google Gemini lewat proxy itu.
- Model utama `gemini-flash-lite-latest` (cepat) dengan cadangan `gemini-flash-latest`, diatur lewat variabel `GEMINI_MODEL` dan `GEMINI_FALLBACK` di Worker. Balasan biasanya 2–12 detik (tergantung beban Gemini). Ketersediaan paket gratis Gemini bergantung model dan bisa berubah; cek https://ai.google.dev/gemini-api/docs/pricing.

#### Deploy proxy (sekali)
1. Buat key di https://aistudio.google.com (Get API key).
2. `cd worker && npx wrangler deploy` lalu `npx wrangler secret put GEMINI_API_KEY` (tempel key). Jangan commit key.
3. Alamat Worker dipakai di `PROXY_URL` (`Talk.kt`). Tanpa secret, Worker membalas 503 dan app menampilkan "Server AI belum diaktifkan".

### Update dari dalam app
Home menampilkan satu tombol **Perbarui** di bar atas hanya bila ada versi baru di Release `zia-latest`. App mengunduh APK dan membuka installer Android; progres belajar tetap karena APK selalu ditandatangani dengan kunci yang sama.
- Pertama kali, Android meminta izin "pasang aplikasi dari sumber ini" untuk Zia.
- **Syarat sekali jalan:** kunci penandatangan harus ada di GitHub Secrets (`ZIA_KEYSTORE_BASE64`, `ZIA_KEYSTORE_PASSWORD`). Jalankan `scripts/make-signing-key.sh` di komputer Anda. Kunci **tidak** disimpan di repo. Tanpa secret ini CI memakai kunci acak dan installer Android akan menolak update ("konflik dengan versi terpasang").
- Instalasi dari versi lama (kunci berbeda) ke versi pertama yang memakai kunci tetap butuh **uninstall sekali**. Setelahnya cukup tekan Perbarui.

## Tampilan & font
Seluruh teks memakai **Montserrat** (Google Fonts, SIL Open Font License, `licenses/Montserrat-OFL.txt`; bobot 500/600/700/800, subset Latin ±35 KB per file; berkas di `app/src/main/res/font/`). Gaya visual: beranda bertema langit biru (`Sky.kt`) dan komponen tombol/kartu/progres bergaya gamified (`Duo.kt`).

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
