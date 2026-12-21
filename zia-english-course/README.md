# Zia English Course

Aplikasi Android belajar bahasa Inggris untuk pemula (level A1), terinspirasi format kursus BBC Learning English. Seluruh materi ditulis sendiri (bukan salinan konten BBC).

## 5 Step

| Step | Topik | Tata bahasa |
|---|---|---|
| 1 | Greetings & Introductions | Sapaan, *my name is* |
| 2 | Numbers & Days | Angka, hari, jam |
| 3 | Me & My Family | *am / is / are* |
| 4 | Daily Routine | Present Simple (*I go, she goes, doesn't*) |
| 5 | Food & Shopping | *I'd like…*, *How much is it?* |

Setiap step: **Vocabulary** (kartu + suara) → **Dialogue** (shadowing) → **Quiz** 5 soal. Lulus bila ≥ 3 benar; step berikutnya terbuka. Skor tersimpan di perangkat.

## Teknologi
Kotlin, Jetpack Compose (Material 3), Android TextToSpeech (aksen UK, tanpa file audio, tanpa internet), SharedPreferences. minSdk 24.

## Build
- CI: GitHub Actions `Build Zia English Course APK` → artifact `ZiaEnglishCourse-debug`; di `main` juga dipublikasikan sebagai release **Zia English Course (latest)** (`ZiaEnglishCourse.apk`).
- Lokal: `cd zia-english-course && gradle assembleDebug` (JDK 17, Android SDK 34).
- Suara butuh mesin TTS di HP (Google Text-to-Speech) dengan data bahasa English (UK).

## Tambah step
Tambahkan objek `Lesson` di `app/src/main/java/com/ferry/zia/Data.kt`.
