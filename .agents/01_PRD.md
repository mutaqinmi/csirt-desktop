# PRD – CyberRespond (UAS PBO 2026, Tema D11)

Versi 2 (scope disederhanakan, 1 Des 2026). Sumber kebenaran persyaratan. Perubahan wajib diselaraskan ke diagram dan laporan.

## 1. Ringkasan produk
**Tema soal (D11):** "Mengembangkan aplikasi simulasi penanganan insiden keamanan siber yang mencakup laporan insiden, kategori ancaman, tingkat risiko, penugasan analis, tindakan penanganan, dan riwayat penyelesaian."
**Produk:** CyberRespond, aplikasi desktop Java. Pelapor mengirim laporan insiden, sistem menghitung risiko otomatis dan memprioritaskan antrean, Petugas SOC menugaskan analis yang sesuai, mencatat tindakan, mengeskalasi bila perlu, lalu menyelesaikan insiden. Semua perubahan tercatat sebagai riwayat.
**Tujuan nyata proyek:** memenuhi soal UAS (OOA, OOD, OOP) dengan aplikasi yang berjalan stabil untuk demo video 5 menit, bukan aplikasi produksi.

## 2. Persyaratan wajib dari soal
- OOA: analisis masalah, aktor, aturan bisnis, min. 8 FR dan 3 NFR, Use Case Diagram, min. 3 Use Case Scenario, Conceptual Class Diagram. (Selesai.)
- OOD: Design Class Diagram min. 6 kelas, atribut/method/visibility/relasi, min. 3 Sequence Diagram, min. 2 Activity Diagram, rancangan antarmuka, mekanisme penyimpanan. (Selesai.)
- OOP: aplikasi berjalan; menerapkan Class, Object, Constructor, Encapsulation, Inheritance, Polymorphism, Abstraction, Association/Aggregation/Composition, Exception Handling, Collection, logika bisnis/simulasi; **min. 10 skenario pengujian.**
- Luaran: Laporan PDF (BAB I–VI, daftar pustaka, lampiran tautan repo dan pembagian tugas), Slide PPTX 10–15 halaman, video demo maks. 5 menit (tautan YouTube/Drive).
- Pengumpulan: `UASPBO_KelasA_Tema11_NIM1_NIM2_NIM3.rar` berisi `01_Laporan_Project.pdf`, `02_Slide_Presentasi.pptx`, `03_Link_Video.txt`.

## 3. Scope
**Masuk:** lapor insiden (4 kategori), validasi, skor dan tingkat risiko, antrean prioritas, penugasan otomatis, tindakan penanganan beserta rekomendasi, eskalasi manual, penyelesaian, riwayat, penyimpanan permanen.
**Sengaja keluar:** login/autentikasi, SLA dan jam simulasi, eskalasi otomatis, dashboard statistik, status DITUTUP, integrasi SIEM/IDS/email/tiket.

## 4. Alur status (BR-10)
| Dari | Boleh ke |
|---|---|
| BARU | DITRIAGE |
| DITRIAGE | DITUGASKAN |
| DITUGASKAN | DALAM_PENANGANAN, DIESKALASI |
| DALAM_PENANGANAN | SELESAI, DIESKALASI |
| DIESKALASI | DITUGASKAN |
| SELESAI | (akhir) |

Analis Junior hanya boleh RENDAH dan SEDANG; Analis Senior semua tingkat. `TingkatRisiko.naik()` pada KRITIS tetap KRITIS.

## 5. Rekomendasi tindakan per kategori (usulan implementasi `rekomendasiTindakan()`)
| Kategori | Rekomendasi |
|---|---|
| Malware | ISOLASI_PERANGKAT, ANALISIS_FORENSIK, PULIHKAN_BACKUP |
| Phishing | RESET_KREDENSIAL, NOTIFIKASI_PENGGUNA, BLOKIR_IP |
| DDoS | AKTIFKAN_RATE_LIMIT, BLOKIR_IP, PATCH_SISTEM |
| Kebocoran Data | RESET_KREDENSIAL, ANALISIS_FORENSIK, NOTIFIKASI_PENGGUNA |

### 2.1 Analisis Permasalahan dan Tujuan
**Permasalahan.** Pada banyak organisasi, laporan insiden keamanan siber (malware, phishing, DDoS, kebocoran data) masuk lewat kanal tidak terstruktur (chat, email, lisan). Akibatnya: (1) tingkat keseriusan insiden dinilai subjektif, (2) insiden kritis dapat tertahan di belakang insiden sepele, (3) penugasan analis tidak mempertimbangkan keahlian dan beban kerja, dan (4) tidak ada catatan tindakan dan riwayat penyelesaian yang dapat ditelusuri.

**Tujuan pengembangan.** Membangun simulator penanganan insiden keamanan siber yang mampu:
1. Menerima laporan insiden terstruktur dan mengklasifikasikannya per kategori ancaman.
2. Menghitung skor dan tingkat risiko secara otomatis.
3. Memprioritaskan antrean dan menugaskan analis yang sesuai.
4. Mencatat tindakan penanganan dan riwayat status secara lengkap.
5. Menyediakan eskalasi agar insiden yang tidak dapat ditangani dialihkan ke analis yang berwenang.

### 2.2 Pemangku Kepentingan, Aktor, dan Batas Sistem
| Aktor | Peran |
|---|---|
| Pelapor | Karyawan atau pengguna organisasi yang menemukan insiden, melaporkannya, dan memantau status laporannya |
| Petugas SOC | Operator Security Operations Center yang mengelola antrean, menugaskan analis, mencatat tindakan penanganan, mengeskalasi, dan menyelesaikan insiden |

**Analis Keamanan** (Junior atau Senior) bukan aktor yang mengoperasikan aplikasi. Analis adalah objek domain yang ditugaskan menangani insiden dan tercatat sebagai penanggung jawab insiden.

**Termasuk dalam sistem:** pelaporan, triase risiko, antrean prioritas, penugasan, pencatatan tindakan, eskalasi, penyelesaian, dan riwayat insiden.
**Di luar sistem:** autentikasi pengguna (login), deteksi insiden otomatis dari perangkat jaringan nyata (SIEM/IDS), pengiriman email atau SMS nyata, dan integrasi tiket eksternal. Seluruh insiden diinput manual dan penanganan bersifat simulasi.

### 2.3 Asumsi dan Batasan
1. Aplikasi single-instance (satu aplikasi, satu database lokal); tidak ada akses bersamaan dari banyak komputer.
2. Data awal (seed) berisi daftar Analis Junior dan Analis Senior.
3. Peran dipilih langsung pada antarmuka (tab Pelapor atau tab Petugas SOC) tanpa login.
4. Empat kategori ancaman didukung: Malware, Phishing, DDoS, Kebocoran Data. Kategori baru dapat ditambah dengan membuat subkelas baru.
5. "Tindakan penanganan" bersifat pencatatan simulasi (mis. memblokir IP hanya dicatat, tidak benar-benar mengubah jaringan).

### 2.4 Aturan Bisnis
| Kode | Aturan |
|---|---|
| BR-01 | Setiap laporan wajib memiliki judul, deskripsi, kategori, nilai dampak (1–5), nilai kemungkinan (1–5), dan detail sesuai kategori. |
| BR-02 | Skor dasar = dampak × kemungkinan × 4 (rentang 4–100). Tiap kategori menambah skor tambahan (lihat tabel di bawah), skor maksimum 100. |
| BR-03 | Tingkat risiko dari skor: 0–24 RENDAH; 25–49 SEDANG; 50–74 TINGGI; 75–100 KRITIS. |
| BR-04 | Antrean diurutkan: tingkat risiko tertinggi, lalu skor tertinggi, lalu waktu lapor paling awal. |
| BR-05 | Insiden TINGGI/KRITIS hanya boleh ditugaskan ke Analis Senior. Insiden SEDANG/RENDAH diprioritaskan ke analis dengan beban paling ringan, Junior lebih dahulu. |
| BR-06 | Kapasitas maksimum tugas aktif: Analis Junior 2, Analis Senior 4. Analis penuh tidak boleh menerima tugas baru. |
| BR-07 | Eskalasi menaikkan tingkat risiko satu level (maksimum KRITIS), melepas analis, dan mengembalikan insiden ke antrean untuk ditugaskan ulang. |
| BR-08 | Insiden hanya dapat diselesaikan bila minimal satu tindakan penanganan tercatat, atas nama analis penanggung jawab. |
| BR-09 | Setiap perubahan status dan tindakan dicatat sebagai riwayat dan tidak dapat diubah atau dihapus. |
| BR-10 | Perpindahan status hanya melalui alur sah: BARU → DITRIAGE → DITUGASKAN → DALAM_PENANGANAN → SELESAI, dengan cabang DIESKALASI. |

**Skor tambahan per kategori (BR-02):**

| Kategori | Kondisi | Tambahan |
|---|---|---|
| Malware | Ransomware | +15 |
| Malware | Perangkat terinfeksi ≥ 5 | +10 |
| Phishing | Kredensial sudah terkirim | +15 |
| DDoS | Durasi ≥ 60 menit | +10 |
| DDoS | Trafik puncak ≥ 1000 Mbps | +5 |
| Kebocoran Data | Mengandung data sensitif | +20 |
| Kebocoran Data | Record bocor ≥ 1000 | +10 |

### 2.5 Kebutuhan Fungsional
| Kode | Kebutuhan Fungsional |
|---|---|
| FR-01 | Pelapor dapat mengirim laporan insiden (kategori, judul, deskripsi, dampak, kemungkinan, detail khusus kategori); sistem memvalidasi kolom wajib dan rentang nilai. |
| FR-02 | Sistem menghitung skor dan tingkat risiko otomatis (triase) sesuai kategori insiden. |
| FR-03 | Petugas SOC dapat melihat antrean insiden berdasarkan prioritas dan memfilternya menurut status dan tingkat risiko. |
| FR-04 | Petugas SOC dapat menugaskan insiden berikutnya; sistem memilih analis sesuai tingkat risiko, level, dan beban kerja. |
| FR-05 | Petugas SOC dapat memulai penanganan dan mencatat tindakan penanganan; sistem menampilkan rekomendasi tindakan sesuai kategori. |
| FR-06 | Petugas SOC dapat mengeskalasi insiden dengan alasan tertentu. |
| FR-07 | Petugas SOC dapat menyelesaikan insiden dengan ringkasan penyelesaian. |
| FR-08 | Pengguna dapat melihat riwayat (timeline) insiden; Pelapor dapat memantau status laporannya. |
| FR-09 | Seluruh data (analis, insiden, tindakan, riwayat) disimpan permanen. |

### 2.6 Kebutuhan Nonfungsional
| Kode | Kategori | Kebutuhan |
|---|---|---|
| NFR-01 | Performa | Operasi utama (lapor, tugaskan, cari) merespons ≤ 2 detik untuk hingga 1.000 insiden. |
| NFR-02 | Usability | Fungsi utama tiap peran dapat dicapai maksimal 3 klik; pesan kesalahan validasi jelas dan spesifik. |
| NFR-03 | Portabilitas | Berjalan di JDK 17+ tanpa instalasi server database terpisah. |
| NFR-04 | Maintainability / Extensibility | Struktur berlapis (UI–layanan–model–repository); kategori ancaman baru ditambahkan tanpa mengubah kode inti (Open/Closed). |

