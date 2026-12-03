# Petunjuk untuk Copilot — CyberRespond

Aplikasi desktop **Java 17 + Swing (FlatLaf) + SQLite (JDBC)**, tema "Cybersecurity Incident Response Simulator". Proyek NetBeans (Ant), dikerjakan juga lewat VS Code. Dua peran dalam satu aplikasi tanpa login: **Pelapor** dan **Petugas SOC**.

## Lingkup pekerjaanmu: HANYA KODE
- Kerjakan **hanya kode program dan test** (`src`, test, `lib`, skrip build bila perlu).
- **Jangan** membuat atau mengubah laporan, bab laporan, diagram, slide, README panjang, atau dokumen lain. Jangan membuat berkas `docs/PERUBAHAN_KODE.md` atau sejenisnya. Dokumentasi dikerjakan orang lain di luar repo.
- Jangan menulis ringkasan panjang setelah selesai. Cukup: apa yang berubah, hasil test, daftar commit.
- Jangan menambah fitur di luar `docs/05_SPEK_VERSI_LENGKAP.md`.

## Sumber kebenaran
- Spek fitur: `docs/05_SPEK_VERSI_LENGKAP.md`. Ikuti persis (nama kelas, status, aturan bisnis, urutan tahap).
- Perilaku yang sudah ada tidak boleh berubah. Tiga test (`DomainModelTest`, `ServiceLayerTest`, `JdbcPersistenceTest`) harus selalu lulus tanpa diubah.

## Arsitektur (jangan dilanggar)
- Paket: `cyberrespond.model`, `.exception`, `.service`, `.repository`, `.ui`. UI hanya memanggil `InsidenManager`; tidak ada logika bisnis di UI.
- OOP wajib terlihat jelas: encapsulation (field private + validasi), inheritance, polymorphism, abstraction (kelas abstract dan interface), collection, exception handling (checked exception khusus).
- Komentar singkat dalam Bahasa Indonesia; nama kelas/method Indonesia, konsisten dengan kode yang ada.
- Dependensi hanya sqlite-jdbc dan FlatLaf. Tanpa Maven/Gradle. Proyek harus tetap dapat dibuka dan dijalankan di NetBeans (Ant) dan VS Code.
- Update komponen Swing hanya di EDT.

## Cara kerja dan commit
- Kerjakan **bertahap** sesuai daftar tahap di bawah. Satu tahap = satu kelompok perubahan yang layak jadi satu commit.
- **Jangan menjalankan perintah git yang mengubah repo**: tidak `git add`, `git commit`, `git push`, `git stash`, `git reset`, `git checkout`, `git rebase`. Semua commit dilakukan manual oleh pemilik repo. Perintah baca-saja (`git status`, `git diff`) boleh.
- Setelah tiap tahap: compile seluruh proyek dan jalankan semua test (tentukan perintah compile/run dari struktur repo, lalu pakai konsisten). Jika ada yang gagal, perbaiki dulu sebelum melapor.
- Setelah satu tahap selesai, **berhenti** dan balas dengan format persis ini (tanpa penjelasan lain):
  ```
  Tahap N selesai. Test: <lulus/gagal + jumlah>
  Berkas diubah/ditambah: <daftar path>
  Saran commit: <tipe(lingkup): ringkasan dalam Bahasa Indonesia>
  ```
  Lalu tunggu perintah "lanjut" sebelum mengerjakan tahap berikutnya.
- Jangan menyentuh `nbproject/private/`, `build/`, `dist/`, berkas `.db`, atau `.vscode/`.
- Tipe pesan commit: `feat`, `fix`, `refactor`, `test`.

## Daftar tahap (saran pesan commit; commit dilakukan manual oleh pemilik repo)
1. `feat(model): tambah status MENUNGGU_INFO, DITUTUP, DIBUKA_KEMBALI dan transisinya`
2. `feat(model): tambah hierarki Pengguna (Pelapor, PetugasSOC), PeranPengguna, Aksi, MenuUtama`
3. `feat(model): tambah Playbook dan empat subkelas, Insiden.getPlaybook()`
4. `feat(model): tambah spesialisasi analis dan kelas Notifikasi`
5. `refactor(service): StrategiPenugasan (BebanTerendah, Spesialisasi), LayananPenugasan memakai strategi`
6. `feat(service): alur mintaInfo, balasInfo, konfirmasi di InsidenManager`
7. `feat(service): observer PengamatInsiden dan PencatatNotifikasi`
8. `feat(repository): NotifikasiRepository JDBC dan migrasi skema (notifikasi, spesialisasi)`
9. `feat(service): ekspor CSV/TXT dan EksporGagalException`
10. `test: tambah FiturLengkapTest`
11. `feat(ui): dialog pilih peran dan sidebar berbasis peran`
12. `feat(ui): Laporan Saya (balas info, konfirmasi) dan halaman Notifikasi`
13. `feat(ui): kartu Playbook, minta info, dan ekspor di detail insiden`
14. `feat(ui): halaman Tim Analis dan pemilih strategi penugasan`

## Gaya tampilan UI (sudah ada, pertahankan)
FlatLaf, sidebar putih, kartu putih membulat (radius ~24) dengan bayangan lembut, latar `#F3F7F4`, aksen hijau `#3BDD4E`, hijau tua `#14301C`, badge pill berwarna untuk risiko/status, judul serif, isi sans, empty state ber-ikon, pesan validasi di dalam kartu (bukan `JOptionPane` polos).
