# CLAUDE.md – Proyek UAS PBO "CyberRespond" (Tema D11)

Proyek kuliah kelompok (3 orang, Kelas A, Informatika Unsil): aplikasi **Java** simulator penanganan insiden keamanan siber. Mata kuliah PBO, dosen Rohmat Gunawan, M.T. **Deadline 6 Desember 2026 pukul 23:50.**
Pengguna (Azka) bekerja cepat dan praktis; tim sudah mahir tetapi waktu mepet dan ada tugas lain. **Scope sengaja kecil. Jangan menambah fitur.**

## Mulai dari sini
1. Baca `./.agents/03_STATUS_TODO_KEPUTUSAN.md` (status, daftar kerja, keputusan terbuka).
2. Baca `./.agents/01_PRD.md` saat butuh persyaratan atau aturan bisnis.
3. Baca `./.agents/02_SPEK_DESAIN_UNTUK_KODING.md` hanya saat menulis kode.
4. Berkas yang dilampirkan manual oleh pengguna: laporan Word BAB I–III dan zip diagram PlantUML (sumber kebenaran untuk diagram dan laporan).

## Keputusan terkunci (jangan diubah sepihak)
- Java, aplikasi desktop, penyimpanan SQLite via JDBC.
- 2 aktor: Pelapor dan Petugas SOC. Analis (Junior/Senior) hanya objek domain. Tanpa login, tanpa SLA/jam simulasi, tanpa dashboard.
- 9 FR, 4 NFR, 10 aturan bisnis (BR-01..BR-10); status berakhir di SELESAI.
- Diagram memakai PlantUML (PlantText), sudah final: 20 gambar di laporan.

## Aturan kerja
- Konsistensi: kode harus sama dengan Design Class Diagram. Jika kode perlu menyimpang, perbarui diagram dan laporan juga, dan catat di 03.
- Hemat token: jangan baca ulang berkas besar tanpa perlu, edit bagian yang berubah saja, tanpa narasi panjang, kerjakan sekali jalan.
- Bahasa Indonesia. Format file dokumen akademik: Times New Roman, teks hitam, tabel putih polos tanpa warna, kertas A4, margin 4-3-3-3 cm, spasi 1,5.
- Pengguna lebih suka berkas utuh siap pakai daripada potongan patch.
- Referensi dan data pada laporan harus dapat diverifikasi; jangan mengarang sumber.
