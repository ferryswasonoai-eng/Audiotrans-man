# Zia English Course

Kotlin + Jetpack Compose (Material 3), minSdk 24, target/compile 34, AGP 8.5.2, Kotlin 2.0.20, JDK 17, Gradle 8.9 (tanpa wrapper).

## Peta kode (`app/src/main/java/com/ferry/zia/`)
| Berkas | Isi |
|---|---|
| `MainActivity.kt` | Rute berbasis string: `home`, `lesson:N`, `stories`, `story:ID`, `radio:ID`, `talk` |
| `Data.kt`, `Data036.kt` … `Data112.kt` | Materi step. `lessons` di `Data.kt` menggabungkan semua bagian |
| `LessonUI.kt`, `Quiz.kt` | Vocabulary / Dialogue / Quiz |
| `Stories.kt` | Cerita interaktif, radio, dan daftar karakter (`charOf`) |
| `Talk.kt` | Talk with AI: persona, prompt, giliran bicara |
| `HandsFree.kt` | Mic siaga: `SpeechRecognizer` yang dimulai ulang terus |
| `NaturalVoice.kt` | Suara Kokoro di HP (sherpa-onnx) dan unduhan paketnya |
| `Speaker.kt` | TTS bawaan Android (Lesson, Stories, Radio, dan cadangan Talk) |
| `Update.kt` | Pembaruan dari dalam app lewat `version.json` |
| `Progress.kt` | Skor dan pengaturan (SharedPreferences) |
| `Ui.kt`, `Duo.kt`, `Sky.kt` | Tema dan font Montserrat; komponen gamified; tema langit biru beranda |

`worker/` berisi Cloudflare Worker, proxy ke Gemini.

## Aturan yang tidak boleh dilanggar
- **Step hanya ditambahkan di akhir.** Progres disimpan per nomor step (`score_N`); menyisipkan atau menomori ulang merusak progres pengguna.
- **Maksimal ±19 step per berkas data.** Satu `listOf` yang terlalu besar melewati batas 64 KB per metode JVM. Pakai skill `zia-add-lessons`.
- **sherpa-onnx tetap di 1.x.** Seri 2.x tidak lagi menyertakan espeak-ng, sehingga kata di luar kamus gagal dibaca.
- **Model Kokoro hanya diakses dari thread `kokoro`** di `NaturalVoice` (muat, hasilkan, lepas).
- **Mic mati saat AI berpikir atau bicara**, supaya suara AI tidak ikut terekam, dan saat layar ditinggalkan.
- **Key Gemini hanya ada di Worker** sebagai secret. Jangan pernah menaruhnya di app, repo, atau log.
- **Satu tombol pembaruan saja**: "Perbarui" di bar atas beranda; `UpdateBanner` hanya teks.
- Semua teks memakai `ZiaFont` (Montserrat). Jangan menambah font lain.

## CI
| Workflow | Pemicu | Hasil |
|---|---|---|
| `build-zia.yml` | push yang menyentuh `zia-english-course/**` | APK sebagai artifact; di `main` juga rilis `zia-latest` + `version.json` |
| `screens-zia.yml` | push ke `claude/zia-preview-**` | Uji data + tangkapan layar ke pre-release `zia-preview` |
| `voice-zia.yml` | perubahan berkas workflow itu | Paket suara ke pre-release `zia-voice` |

- `versionCode` = 100 + nomor run; `versionName` = `1.1.<run>`.
- Nama branch `claude/zia-preview-<topik>` menjalankan build sekaligus tangkapan layar.
- Perubahan dokumen di folder ini ikut memicu build, dan di `main` menerbitkan APK baru.

## Yang tidak bisa dibuktikan CI
Suara, mikrofon, kecepatan Kokoro, dan pemasangan APK perlu dicoba di HP. Robolectric tidak punya mesin TTS maupun pengenal suara.
