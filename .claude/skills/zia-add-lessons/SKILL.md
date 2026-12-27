---
name: zia-add-lessons
description: Menambah step/modul/soal baru ke Zia English Course. Pakai saat diminta menambah materi, modul, step, atau soal kursus.
---

# Menambah step Zia

1. Tulis materi ringkas ke berkas teks sementara (jangan di-commit). Satu step:

   ```
   # 🧳|Judul Inggris|Tujuan singkat dalam Bahasa Indonesia
   v word|arti|Example sentence.          (tepat 8 baris)
   z Kalimat Zia                          (dialog: minimal 5 baris, z = Zia, b = Ben)
   b Kalimat Ben
   q Pertanyaan ___.|benar|salah|salah|salah   (tepat 5 baris; jawaban benar selalu ditulis pertama)
   ```

   Karakter `|` hanya untuk pemisah. Skrip mengacak posisi jawaban.

2. Tinjau setiap soal: hanya **satu** pilihan yang benar secara tata bahasa dan makna. Pengecoh yang juga bisa diterima harus diganti. Jangan memakai judul yang sudah ada.

3. Jalankan dari akar repo:

   ```
   python3 zia-english-course/scripts/add_lessons.py <berkas.txt>
   ```

   Nomor step dilanjutkan otomatis. Skrip membuat `DataNNN.kt` (maksimal 19 step per berkas), menyambungkannya di `Data.kt`, dan memperbarui tabel README. Bila ada yang salah, skrip berhenti sebelum menulis apa pun.

4. Push ke branch `claude/zia-preview-<topik>`. `LessonsTest` dan build harus hijau.

5. Perbarui `docs/zia/status.md`. Sampaikan bahwa materi belum ditinjau guru bahasa Inggris.
