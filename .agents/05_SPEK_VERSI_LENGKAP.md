# 05 — SPEK VERSI LENGKAP CyberRespond (untuk GitHub Copilot)

> Taruh di repo sebagai `docs/05_SPEK_VERSI_LENGKAP.md`. Aturan kerja dan daftar commit ada di `.github/copilot-instructions.md`.
> **Copilot hanya mengerjakan kode dan test. Jangan membuat laporan, diagram, atau dokumentasi apa pun.**
> Dokumen ini MENAMBAH aplikasi yang sudah ada. Semua yang sudah berjalan (lapor, triase, antrean, penugasan, tindakan, eskalasi, selesai, riwayat, SQLite, UI FlatLaf) tetap dipertahankan.

## 0. Aturan keras
1. **Tiga test yang ada (`DomainModelTest`, `ServiceLayerTest`, `JdbcPersistenceTest`) harus tetap lulus tanpa diubah.** Perilaku lama tidak boleh berubah (skor, ukuran riwayat, kapasitas analis, transisi lama, `selesaikan` tetap menghasilkan `SELESAI`). Jika terpaksa mengubah test, hentikan dan catat alasannya.
2. Tanpa login dan tanpa password. Peran dipilih lewat dialog dan bisa diganti dari sidebar.
3. Tidak ada SLA, jam simulasi, atau auto-eskalasi (di luar lingkup; masuk "Saran").
4. Dependensi tetap: sqlite-jdbc dan FlatLaf. Java 17. Tanpa Maven/Gradle.
5. Setiap kelas baru memakai Bahasa Indonesia untuk nama dan komentar, konsisten dengan kode yang ada. Atribut private, akses lewat getter, validasi di konstruktor/setter (Encapsulation).
6. Kerjakan per tahap (bagian 9), jalankan seluruh test setelah tiap tahap, dan **jangan menjalankan git commit/add/push**; commit dilakukan manual oleh pemilik repo, Copilot hanya memberi saran pesan commit per tahap.

## 1. Ringkasan fitur (15 FR)
| ID | Kebutuhan fungsional | Peran |
|---|---|---|
| FR-01 | Membuat laporan insiden (4 kategori, detail per kategori) | Pelapor |
| FR-02 | Triase otomatis: skor dan tingkat risiko | Sistem |
| FR-03 | Antrean prioritas (risiko ↓, skor ↓, waktu ↑) + filter status/risiko | SOC |
| FR-04 | Penugasan analis dengan **strategi yang dapat dipilih** | SOC |
| FR-05 | Mulai penanganan dan catat tindakan | SOC |
| FR-06 | **Playbook**: checklist langkah penanganan per kategori beserta progres | SOC |
| FR-07 | Eskalasi (naik 1 tingkat, analis dilepas, kembali ke antrean) | SOC |
| FR-08 | **Minta informasi tambahan** ke pelapor dan **balasan** pelapor | SOC ↔ Pelapor |
| FR-09 | Selesaikan insiden; pelapor **konfirmasi** (DITUTUP) atau **tolak** (DIBUKA_KEMBALI) | SOC ↔ Pelapor |
| FR-10 | Riwayat penanganan (linimasa) | Keduanya |
| FR-11 | **Notifikasi** perubahan status (untuk pelapor dan SOC) | Keduanya |
| FR-12 | **Tim Analis**: level, spesialisasi, beban kerja, daftar tugas aktif | SOC |
| FR-13 | Laporan Saya: cari laporan berdasarkan nama pelapor, lihat detail | Pelapor |
| FR-14 | **Ekspor** laporan ke CSV (daftar) dan TXT (ringkasan satu insiden) | SOC |
| FR-15 | **Pilih/ganti peran** (Pelapor / Petugas SOC) tanpa login | Keduanya |

NFR-01..04 tetap sesuai `01_PRD.md`. Tambah NFR-05: migrasi skema database tidak boleh menghapus data lama.

## 2. Aturan bisnis baru (lanjutan BR-01..BR-10)
- **BR-11** Hanya Petugas SOC yang boleh meminta informasi; hanya pelapor asal insiden (dicocokkan lewat nama, tidak peka huruf besar/kecil) yang boleh membalas dan memberi konfirmasi.
- **BR-12** Minta info hanya dari `DALAM_PENANGANAN`; analis tetap memegang tugas (beban tidak berkurang) selama `MENUNGGU_INFO`. Balasan mengembalikan status ke `DALAM_PENANGANAN`.
- **BR-13** Konfirmasi hanya dari `SELESAI`. Setuju → `DITUTUP` (status akhir). Tolak (alasan wajib) → `DIBUKA_KEMBALI`, masuk antrean lagi dengan tingkat risiko yang sama, lalu ditugaskan ulang → `DITUGASKAN`.
- **BR-14** Playbook bersifat **penasihat**: tidak memblokir `selesaikan` (aturan BR lama tetap: minimal 1 tindakan). UI memberi peringatan bila langkah wajib belum lengkap.
- **BR-15** Notifikasi dibuat otomatis saat: laporan diterima, ditugaskan, penanganan dimulai, diminta info, dieskalasi, diselesaikan (menunggu konfirmasi), ditutup (ke pelapor); balasan info dan penolakan konfirmasi (ke SOC).
- **BR-16** Strategi penugasan default = `BebanTerendah` (perilaku lama). Aturan keras BR lama (TINGGI/KRITIS hanya Senior, kapasitas Junior 2, Senior 4) berlaku di semua strategi.

## 3. Perubahan model (`cyberrespond.model`)
### 3.1 StatusInsiden — tambah 3 nilai
`MENUNGGU_INFO`, `DITUTUP`, `DIBUKA_KEMBALI`. Tabel transisi akhir di `bolehKe`:
```
BARU            → DITRIAGE
DITRIAGE        → DITUGASKAN
DITUGASKAN      → DALAM_PENANGANAN, DIESKALASI
DALAM_PENANGANAN→ SELESAI, DIESKALASI, MENUNGGU_INFO
MENUNGGU_INFO   → DALAM_PENANGANAN
DIESKALASI      → DITUGASKAN
SELESAI         → DITUTUP, DIBUKA_KEMBALI
DIBUKA_KEMBALI  → DITUGASKAN
DITUTUP         → (tidak ada)
```
`tugaskan` sah dari `DITRIAGE`, `DIESKALASI`, dan `DIBUKA_KEMBALI`. `tambahTindakan` tetap hanya di `DALAM_PENANGANAN`.

### 3.2 Hierarki pengguna (Inheritance + Polymorphism)
- `abstract class Pengguna { int id; String nama; abstract PeranPengguna getPeran(); abstract boolean boleh(Aksi aksi); abstract List<MenuUtama> menuTersedia(); }`
- `Pelapor extends Pengguna` — pertahankan konstruktor `Pelapor(int id, String nama, String departemen)` dan getter lama.
- `PetugasSOC extends Pengguna` — konstruktor `(int id, String nama)`.
- `enum PeranPengguna { PELAPOR, PETUGAS_SOC }`
- `enum Aksi { BUAT_LAPORAN, LIHAT_LAPORAN_SAYA, BALAS_INFO, KONFIRMASI, TUGASKAN, MULAI_PENANGANAN, CATAT_TINDAKAN, ESKALASI, SELESAIKAN, MINTA_INFO, LIHAT_TIM, UBAH_STRATEGI, EKSPOR }`
- `enum MenuUtama { BUAT_LAPORAN, LAPORAN_SAYA, NOTIFIKASI, ANTREAN, TIM_ANALIS }`
- `Pelapor.boleh(...)` hanya untuk aksi pelapor; `PetugasSOC.boleh(...)` hanya untuk aksi SOC. UI memakai `boleh(...)` untuk menampilkan/menyembunyikan tombol dan menu (tidak ada `if peran ==` yang tersebar).

### 3.3 Playbook (Inheritance + Abstraction)
- `record LangkahPlaybook(int urutan, JenisTindakan jenis, String instruksi, boolean wajib)`
- `abstract class Playbook { abstract String getNama(); abstract List<LangkahPlaybook> getLangkah(); int hitungSelesai(Insiden i); int persenProgres(Insiden i); List<LangkahPlaybook> langkahBelumSelesai(Insiden i); }`
  Sebuah langkah dianggap selesai bila ada `TindakanPenanganan` dengan `JenisTindakan` yang sama pada insiden itu (progres diturunkan dari data yang ada, **tidak ada tabel baru**).
- Subkelas dan langkahnya (urut; yang bertanda * wajib):
  - `PlaybookMalware`: ISOLASI_PERANGKAT*, ANALISIS_FORENSIK*, PULIHKAN_BACKUP*, NOTIFIKASI_PENGGUNA
  - `PlaybookPhishing`: RESET_KREDENSIAL*, NOTIFIKASI_PENGGUNA*, BLOKIR_IP
  - `PlaybookDDoS`: AKTIFKAN_RATE_LIMIT*, BLOKIR_IP*, PATCH_SISTEM
  - `PlaybookKebocoranData`: RESET_KREDENSIAL*, ANALISIS_FORENSIK*, NOTIFIKASI_PENGGUNA*
- Tambahkan `abstract Playbook getPlaybook()` pada `Insiden`; tiap subkelas insiden mengembalikan playbook-nya (Polymorphism). `rekomendasiTindakan()` yang lama dipertahankan.

### 3.4 Analis — spesialisasi
- `Analis` mendapat `Set<KategoriAncaman> spesialisasi` (default kosong), `getSpesialisasi()`, `menguasai(KategoriAncaman)`.
- Pertahankan konstruktor lama `AnalisJunior(int,String)` dan `AnalisSenior(int,String)`; tambah overload dengan `Set<KategoriAncaman>`.
- Data awal (seed): Rina (JUNIOR) → PHISHING; Dimas (JUNIOR) → DDOS; Budi (SENIOR) → MALWARE; Sari (SENIOR) → KEBOCORAN_DATA.

### 3.5 Notifikasi
- `class Notifikasi { int id; int idInsiden; PeranPengguna peranTujuan; String namaPenerima /*null untuk SOC*/; String pesan; LocalDateTime waktu; boolean dibaca; }` + konstruktor pemulihan (dengan id & waktu).

## 4. Perubahan service (`cyberrespond.service`)
### 4.1 Strategi penugasan (Interface + Polymorphism)
- `interface StrategiPenugasan { String getNama(); String getDeskripsi(); Analis pilih(Insiden insiden, List<Analis> kandidat) throws AnalisTidakTersediaException; }`
- `BebanTerendah` — **memindahkan logika yang kini ada di `LayananPenugasan`** (tersedia && bisaMenangani; TINGGI/KRITIS → beban terendah; SEDANG/RENDAH → Junior dahulu, lalu beban terendah; seri → id terkecil).
- `Spesialisasi` — dari kandidat yang tersedia && bisaMenangani, utamakan yang `menguasai(kategori)`; urutkan beban terendah lalu id; bila tidak ada yang menguasai, jatuh ke `BebanTerendah`.
- `LayananPenugasan` tetap punya konstruktor tanpa argumen dan `pilihAnalis(Insiden, List<Analis>)` (didelegasikan ke strategi aktif, default `BebanTerendah`) + `setStrategi(StrategiPenugasan)` / `getStrategi()`.
- `InsidenManager`: `setStrategiPenugasan(StrategiPenugasan)`, `getStrategiPenugasan()`, `daftarStrategi()`.

### 4.2 Observer + notifikasi
- `interface PengamatInsiden { void diperbarui(Insiden insiden, StatusInsiden lama, StatusInsiden baru, String pesan); }`
- `InsidenManager` bertindak sebagai subjek: `tambahPengamat(...)`, `hapusPengamat(...)`; memanggil pengamat setelah operasi berhasil dan setelah `simpan`.
- `PencatatNotifikasi implements PengamatInsiden` — membuat `Notifikasi` sesuai BR-15 dan menyimpannya lewat `NotifikasiRepository`.
- UI juga mendaftar sebagai pengamat untuk menyegarkan lencana (badge) dan tabel secara langsung (di EDT).
- Metode manager: `notifikasiUntuk(PeranPengguna, String nama)`, `jumlahBelumDibaca(...)`, `tandaiDibaca(int idNotifikasi)`, `tandaiSemuaDibaca(...)`.

### 4.3 Alur dua peran di `InsidenManager` (semua `throws` checked exception yang relevan)
- `mintaInfo(int idInsiden, String pertanyaan, PetugasSOC petugas)` → `ubahStatus(MENUNGGU_INFO, petugas.getNama(), "Pertanyaan: " + pertanyaan)`; wajib `DALAM_PENANGANAN`, pertanyaan tidak kosong; analis tidak dilepas.
- `balasInfo(int idInsiden, String jawaban, Pelapor pelapor)` → cek kepemilikan (BR-11) → `ubahStatus(DALAM_PENANGANAN, pelapor.getNama(), "Jawaban: " + jawaban)`.
- `konfirmasi(int idInsiden, boolean setuju, String alasan, Pelapor pelapor)` → cek kepemilikan; wajib `SELESAI`. Setuju → `DITUTUP`. Tolak (alasan wajib) → `DIBUKA_KEMBALI`, tambahkan ke antrean prioritas.
- `tugaskanInsidenBerikutnya()` kini mengambil juga insiden `DIBUKA_KEMBALI`. Saat dimuat ulang dari database, `DIBUKA_KEMBALI` masuk antrean, `MENUNGGU_INFO` ikut menghitung beban analis seperti `DALAM_PENANGANAN`.
- Riwayat pertanyaan/jawaban memakai `RiwayatPenanganan` yang ada (tanpa tabel baru).
- `progresPlaybook(int idInsiden)` mengembalikan data untuk UI.

### 4.4 Ekspor (Interface + I/O Stream)
- `interface EksportLaporan { void ekspor(List<Insiden> data, Path tujuan) throws EksporGagalException; String ekstensi(); }`
- `EksportCsv` — kolom: ID, Judul, Kategori, Tingkat Risiko, Skor, Status, Analis, Waktu Lapor, Jumlah Tindakan. Escape koma/kutip/baris baru, UTF-8, `BufferedWriter` + try-with-resources.
- `EksportTeks` — ringkasan satu insiden: identitas, detail kategori, skor, analis, daftar tindakan, riwayat berurutan, ringkasan penyelesaian.
- `class EksporGagalException extends Exception` (checked; membungkus `IOException`).

## 5. Perubahan repository dan database
- `interface NotifikasiRepository { void simpan(Notifikasi n); List<Notifikasi> untuk(PeranPengguna peran, String nama); void tandaiDibaca(int id); int jumlahBelumDibaca(PeranPengguna peran, String nama); }` + `JdbcNotifikasiRepository`.
- Tabel baru `notifikasi(id INTEGER PK AUTOINCREMENT, insiden_id INTEGER, peran_tujuan TEXT, nama_penerima TEXT, pesan TEXT, waktu TEXT, dibaca INTEGER DEFAULT 0)`.
- Tabel `analis`: tambah kolom `spesialisasi TEXT` (daftar `KATEGORI` dipisah koma). **Migrasi aman**: cek `PRAGMA table_info(analis)`; jika kolom belum ada → `ALTER TABLE analis ADD COLUMN spesialisasi TEXT`, lalu isi seed spesialisasi untuk 4 analis awal. Jangan menghapus data lama.
- Status insiden disimpan sebagai nama enum, jadi nilai baru otomatis didukung. `JdbcInsidenRepository.simpan` tetap append-only untuk anak data.
- `KoneksiDatabase.inisialisasiSkema()` menjalankan semua `CREATE TABLE IF NOT EXISTS` dan migrasi di atas.

## 6. Exception
- Tetap: `InsidenTidakValidException`, `AnalisTidakTersediaException`, `TransisiStatusTidakValidException`.
- Baru: `EksporGagalException`. Pelanggaran BR-11 (bukan pemilik) dan BR-12/13 (status salah) memakai `InsidenTidakValidException` / `TransisiStatusTidakValidException`.

## 7. Perubahan UI (hanya paket `ui`)
Pertahankan gaya FlatLaf saat ini (sidebar, kartu membulat, badge, empty state).
1. **Dialog "Masuk sebagai"** saat aplikasi dibuka: pilih peran (kartu besar Pelapor / Petugas SOC); untuk Pelapor ada isian nama (dan departemen). Disimpan di `Sesi` (objek biasa berisi `Pengguna aktif`, bukan static global bila memungkinkan).
2. **Sidebar** hanya menampilkan menu dari `pengguna.menuTersedia()`: Pelapor → Buat Laporan, Laporan Saya, Notifikasi; SOC → Antrean Insiden, Tim Analis, Notifikasi. Kartu "Peran aktif" punya tombol **Ganti peran**. Lencana angka = notifikasi belum dibaca.
3. **Laporan Saya**: cari/ isi otomatis dengan nama sesi; tabel + panel detail (skor, status, analis, **linimasa riwayat**). Tombol **Balas informasi** (aktif bila `MENUNGGU_INFO`; menampilkan pertanyaan terakhir SOC) dan **Konfirmasi selesai** / **Belum selesai** (aktif bila `SELESAI`; tolak meminta alasan). Tombol aktif/nonaktif diatur lewat `pengguna.boleh(...)` + status.
4. **Notifikasi**: daftar kartu (baru = ada titik hijau), klik menandai dibaca, tombol "Tandai semua dibaca".
5. **Antrean Insiden (SOC)**: tambah tombol **Minta info**; detail menampilkan **kartu Playbook** (daftar langkah berurut, tercentang bila sudah dicatat, penanda "wajib", bar progres %). Tombol **Selesaikan** menampilkan peringatan bila langkah wajib belum lengkap (BR-14) namun tetap boleh dilanjutkan. Tombol **Ekspor CSV** pada header tabel; **Ekspor ringkasan** pada detail (`JFileChooser`).
6. **Tim Analis (SOC)**: kartu per analis (nama, badge level, spesialisasi, bar beban `n/kapasitas`, daftar insiden aktif) + kartu **Strategi penugasan** (combo `BebanTerendah` / `Spesialisasi`, deskripsi tampil di bawah).
7. Kartu statistik antrean: Menunggu = DITRIAGE+DIESKALASI+DIBUKA_KEMBALI; Ditangani = DITUGASKAN+DALAM_PENANGANAN+MENUNGGU_INFO; Dieskalasi; Selesai = SELESAI+DITUTUP.
8. Badge status baru memakai warna: MENUNGGU_INFO kuning, DITUTUP abu-hijau, DIBUKA_KEMBALI oranye.
9. Semua kesalahan validasi tampil sebagai banner/teks di dalam kartu, bukan `JOptionPane` polos.

## 8. Test baru (file baru `FiturLengkapTest.java`, gaya sama dengan test yang ada)
Minimal 14 pemeriksaan:
1. Tabel transisi baru (MENUNGGU_INFO, DITUTUP, DIBUKA_KEMBALI) termasuk yang ditolak.
2. `mintaInfo` hanya dari `DALAM_PENANGANAN`; analis tidak dilepas; `balasInfo` oleh pemilik berhasil, oleh pelapor lain ditolak.
3. `konfirmasi(setuju)` → `DITUTUP`; `DITUTUP` tidak bisa berubah lagi.
4. `konfirmasi(tolak)` tanpa alasan ditolak; dengan alasan → `DIBUKA_KEMBALI` → muncul di antrean → dapat ditugaskan ulang.
5. Strategi `Spesialisasi` memilih analis yang menguasai kategori; fallback bila tidak ada.
6. Strategi `Spesialisasi` tetap menghormati aturan: TINGGI/KRITIS tidak ke Junior; kapasitas tidak terlampaui.
7. `Playbook` per kategori: progres 0% → naik sesuai tindakan; `langkahBelumSelesai` benar; `selesaikan` tetap boleh walau langkah wajib belum lengkap.
8. Observer: notifikasi tercipta pada tiap peristiwa BR-15 dengan penerima yang benar; `tandaiDibaca` mengurangi hitungan.
9. `Pengguna.boleh(...)` berbeda untuk `Pelapor` dan `PetugasSOC` (polymorphism).
10. `EksportCsv`: berkas ada, jumlah baris = data + header, karakter khusus ter-escape. `EksportTeks`: memuat riwayat dan tindakan. Tujuan tak bisa ditulis → `EksporGagalException`.
11. Persistensi (file SQLite sementara): notifikasi, status `MENUNGGU_INFO`, spesialisasi analis, dan insiden `DIBUKA_KEMBALI` pulih setelah repository dibuka ulang; migrasi dari skema lama tidak menghapus data.
12. Alur end-to-end: lapor → tugaskan → mulai → minta info → balas → tindakan → eskalasi → tugaskan → selesai → tolak → tugaskan → tindakan → selesai → setuju → DITUTUP.

## 9. Urutan pengerjaan (jalankan semua test sesudah tiap tahap, lalu berhenti dan beri saran commit)
1. **Model**: status baru, hierarki `Pengguna`, `Aksi`, `Playbook`+4 subkelas, spesialisasi analis, `Notifikasi`.
2. **Service + repository**: strategi, observer + `PencatatNotifikasi`, alur `mintaInfo/balasInfo/konfirmasi`, ekspor, `NotifikasiRepository`, migrasi skema.
3. **Test**: `FiturLengkapTest` + pastikan 3 test lama hijau.
4. **UI**: dialog peran, sidebar berbasis peran, halaman Laporan Saya baru, Notifikasi, Playbook di detail, Tim Analis, ekspor.
5. Jika ada penyimpangan dari spek ini, catat **satu baris per penyimpangan di pesan commit terkait**, bukan di dokumen baru. Tidak ada tahap dokumentasi.

## 10. Definition of Done
- [ ] 3 test lama + `FiturLengkapTest` lulus.
- [ ] Seluruh alur bagian 8 butir 12 bisa dijalankan dari UI dengan berganti peran.
- [ ] Tidak ada login/password; peran dapat diganti dari sidebar.
- [ ] Database lama tetap terbaca setelah migrasi.
- [ ] Tiap tahap dilaporkan dengan saran pesan commit; tidak ada berkas laporan/diagram/dokumentasi baru.
- [ ] Berjalan dari NetBeans (Ant) dan VS Code.
