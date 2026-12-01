# Status, Daftar Kerja, dan Keputusan – CyberRespond

Terakhir diperbarui: 1 Des 2026. **Deadline 6 Des 2026 pukul 23:50** (target kirim 6 Des sore). Perbarui file ini setiap ada kemajuan.

## 1. Status luaran
| Luaran | Status |
|---|---|
| Laporan BAB I–III (Word, 42 hlm) + daftar pustaka | Selesai (dilampirkan manual oleh pengguna) |
| 20 diagram PlantUML (PNG + .puml) | Selesai (dilampirkan manual) |
| Kode Java (OOP) | Parsial: model, layanan, repository SQLite/JDBC, dan alur UI operasional telah terhubung |
| UI Swing | Terhubung ke layanan dan SQLite; kompilasi serta test runner lulus, uji manual desktop belum |
| BAB IV (OOP), BAB V (Pengujian), BAB VI (Kesimpulan), Lampiran | Belum |
| 10+ skenario pengujian dijalankan | Belum (draf di bagian 3) |
| Slide 10–15 hlm | Belum |
| Video demo maks. 5 menit | Belum |
| Paket `.rar` | Belum |

## 2. Urutan kerja yang disarankan
| Hari | Pekerjaan |
|---|---|
| 1–2 Des | Kode inti: model, exception, repository (SQLite), service (`InsidenManager`, `InsidenFactory`, `LayananPenugasan`); uji lewat `main` sederhana |
| 3 Des | UI (satu jendela, dua tab, tiga panel) |
| 4 Des | Jalankan 10+ skenario pengujian; tulis BAB IV dan V (dengan tangkapan layar dan potongan kode) |
| 5 Des | BAB VI, lampiran (tautan GitHub, pembagian tugas), slide, rekam video |
| 6 Des | Cek akhir, ekspor PDF, kemas `.rar`, kirim sebelum 23:50 |

## 3. Draf skenario pengujian (min. 10)
| ID | Skenario | Hasil diharapkan |
|---|---|---|
| TC-01 | Lapor Malware ransomware, dampak 5, kemungkinan 4 | Skor 95, KRITIS, status DITRIAGE, masuk antrean |
| TC-02 | Lapor dengan dampak 6 atau judul kosong | Ditolak, pesan kesalahan jelas |
| TC-03 | Lapor Phishing kredensial terkirim, dampak 3, kemungkinan 3 | Skor 51, TINGGI |
| TC-04 | Beberapa insiden berbeda risiko dilaporkan | Antrean berurut sesuai BR-04 |
| TC-05 | Tugaskan insiden KRITIS | Diberikan ke Analis Senior |
| TC-06 | Tugaskan insiden SEDANG | Diberikan ke Junior dengan beban paling ringan |
| TC-07 | Semua analis berwenang sudah penuh | Pesan "Analis tidak tersedia", insiden tetap di antrean |
| TC-08 | Mulai penanganan lalu catat 2 tindakan | Status DALAM_PENANGANAN, tindakan tercatat, riwayat bertambah |
| TC-09 | Selesaikan insiden tanpa tindakan | Ditolak (BR-08) |
| TC-10 | Eskalasi insiden yang sedang ditangani | Status DIESKALASI, risiko naik satu level, analis dilepas, kembali ke antrean |
| TC-11 | Eskalasi insiden berstatus SELESAI | Ditolak (transisi tidak sah) |
| TC-12 | Tutup dan buka ulang aplikasi | Data insiden, tindakan, dan riwayat tetap ada |

## 4. Isi bab yang belum ditulis
- **BAB IV – OOP:** struktur project, penerapan tiap konsep PBO dengan potongan kode nyata (Class/Object/Constructor, Encapsulation, Inheritance, Polymorphism, Abstraction, Association/Aggregation/Composition, Exception, Collection, logika bisnis), tangkapan layar UI, catatan perbedaan kode terhadap rancangan bila ada.
- **BAB V – Pengujian dan Pembahasan:** tabel (ID, skenario, input, hasil diharapkan, hasil aktual, status) dan pembahasan.
- **BAB VI – Kesimpulan dan Saran.**
- **Lampiran:** tautan repository GitHub dan tabel pembagian tugas 3 anggota.
- Gaya mengikuti BAB I–III: Times New Roman 12, spasi 1,5, A4 margin 4-3-3-3 cm, tabel putih polos dengan garis hitam, keterangan "Gambar N." di bawah gambar dan "Tabel N." di atas tabel, kutipan gaya APA (Penulis dkk., tahun).
- Slide: deskripsi masalah, hasil OOA, hasil OOD, implementasi OOP, tampilan aplikasi, hasil pengujian, pembagian tugas, kesimpulan. Video: identitas kelompok dan judul, masalah dan solusi, penerapan konsep PBO, demo fungsi, kesimpulan.

## 5. Keputusan
**Sudah final:** lihat `CLAUDE.md` dan `01_PRD.md` (scope, aktor, aturan bisnis, SQLite, tanpa login/SLA/dashboard).
**Masih terbuka:**
- Pustaka UI: diputuskan **Swing standar tanpa dependensi tambahan, UI ditulis lewat kode**, mengikuti kerangka NetBeans yang sudah ada.
- IDE dan build: rekomendasi IntelliJ IDEA Community + Maven; NetBeans tetap boleh.
- Pembagian tugas tiga anggota belum ditentukan (dibutuhkan untuk lampiran dan slide).
- Nama dan NPM anggota 2 dan 3 untuk halaman judul laporan dan nama file `.rar`. Anggota 1: Muhammad Azka Fakhri Fairuz, NPM 257006111019.

**Keputusan UI (1 Des 2026):** memakai Swing standar tanpa dependensi tambahan, sesuai kerangka NetBeans yang sudah ada. UI kini terhubung ke manager dan database; uji manual desktop masih perlu dilakukan.

## 6. Hal yang belum diverifikasi (cek sebelum kumpul)
- Daftar pustaka: entri buku (Larman 2004, Booch dkk. 2007, Fowler 2004, Gamma dkk. 1994) dan tautan PlantUML ditulis dari pengetahuan, belum dicek ke sumbernya. NIST SP 800-61 Rev. 3 dan data BSSN (lewat Bisnis.com) sudah dicek.
- Entri "Gunawan (2026)" untuk materi kuliah mengasumsikan penulisnya dosen pengampu; sesuaikan jika berbeda.
- Daftar isi, daftar tabel, daftar gambar di Word perlu diperbarui saat dibuka (pilih Yes atau Ctrl+A lalu F9) sebelum ekspor PDF.
- Halaman judul laporan masih berisi placeholder logo dan nama/NPM anggota 2 dan 3.

## 7. Catatan perubahan terhadap rancangan
- Kode model domain menambahkan constructor spesifik subkelas insiden dan getter data domain untuk kebutuhan layanan, repository, serta UI. Diagram kelas di `02_SPEK_DESAIN_UNTUK_KODING.md` telah diselaraskan; diagram dan laporan Word BAB III yang dilampirkan manual perlu disamakan sebelum pengumpulan.
- Model domain tahap awal selesai: validasi data, skor dan tingkat risiko, transisi status, prioritas insiden, kapasitas/kelayakan analis, tindakan, penyelesaian, dan riwayat.
- Lapisan layanan dasar selesai: factory laporan per kategori, validasi detail, pemilihan analis, dan manager alur.
- Repository SQLite/JDBC selesai: skema dan seed analis, transaksi simpan, pemulihan data dan riwayat, serta append-only untuk tindakan/riwayat. Driver SQLite JDBC 3.54.1.0 disertakan di `lib/`; database default berada di `~/.cyberrespond/cyberrespond.db`.
- Konfigurasi NetBeans menargetkan Java 17 dan menjalankan `Main` sebagai main class.
- Integrasi UI selesai: `Main` menginisialisasi skema dan membuat repository/manager; tab Pelapor menyediakan form kategori dinamis dan daftar laporan; tab Petugas SOC menyediakan antrean/filter/penugasan dan detail untuk mulai, mencatat tindakan, eskalasi, serta penyelesaian. Kegagalan startup database dicatat dan ditampilkan.
- Verifikasi: kompilasi seluruh sumber dengan `javac --release 17`; `DomainModelTest` lulus 39, `ServiceLayerTest` lulus 31, dan `JdbcPersistenceTest` lulus 16 pemeriksaan. Ant tetap belum tersedia di lingkungan.
- UI belum dijalankan secara interaktif di desktop; lanjutkan dengan skenario manual TC-01–TC-12. Diagram desain internal UI telah disesuaikan dengan kelas dan operasi aktual; salinan PlantUML/laporan BAB III yang dilampirkan manual tetap perlu diperbarui agar konsisten.
