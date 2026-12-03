# 04 — REDESAIN UI CyberRespond (untuk GitHub Copilot)

> Taruh file ini di repo sebagai `.github/copilot-instructions.md` (Copilot membacanya otomatis) atau tempel isinya ke Copilot Chat (mode Agent).

## 1. Tujuan
Ubah tampilan Swing yang kaku menjadi **bergaya web modern**: sidebar kiri, kartu putih membulat, badge berwarna, tabel bersih, warna lembut. Referensi gaya: dashboard "Saladina" (sidebar putih + kartu membulat + aksen hijau + satu kartu gelap).

## 2. Aturan keras (jangan dilanggar)
1. **Hanya ubah paket `ui` dan `Main`.** JANGAN mengubah `model`, `service`, `repository`, `exception` (logika, skor, antrean, SQLite sudah teruji).
2. UI hanya memanggil `InsidenManager` / `FormLaporan` yang sudah ada. Jangan menaruh logika bisnis di UI.
3. Tetap **Java 17**, tetap **Swing**. Tidak memakai JavaFX, Electron, atau web view.
4. Dependensi baru HANYA: `flatlaf` (core). Opsional: `flatlaf-fonts-inter`. Tidak ada library lain (tanpa MigLayout, tanpa chart library).
5. Update komponen Swing hanya di EDT (`SwingUtilities.invokeLater`).
6. Jangan menambah fitur di luar 9 FR. Kartu ringkasan boleh karena hanya menghitung ulang dari `filterInsiden(...)`.
7. Sebelum commit, jalankan 3 test: `DomainModelTest`, `ServiceLayerTest`, `JdbcPersistenceTest` — semua harus lulus.
8. Proyek harus tetap bisa dibuka & dijalankan di NetBeans (Ant). Jar ditaruh di `lib/`. Jangan menambah Maven/Gradle.
9. Semua teks UI berbahasa Indonesia.

## 3. Setup
- Taruh `flatlaf-<versi>.jar` (3.5.x atau lebih baru) di `lib/`, tambahkan ke classpath (NetBeans: Libraries → Add JAR/Folder; VS Code: lihat bagian 7).
- Di `Main`, sebelum membuat frame:
```java
Tema.pasang(); // memanggil FlatLightLaf.setup() + UIManager defaults
SwingUtilities.invokeLater(() -> new MainFrame(manager).setVisible(true));
```

## 4. Design tokens (kelas `ui/Tema.java`)
| Token | Nilai | Pemakaian |
|---|---|---|
| LATAR | `#F5F9F6` | latar konten |
| KARTU | `#FFFFFF` | kartu, sidebar |
| GARIS | `#E6EDE8` | border tipis |
| TEKS | `#14201A` | teks utama |
| TEKS_REDUP | `#6B7A72` | teks sekunder |
| AKSEN | `#3BDD4E` / hijau tua `#14301C` | tombol primer, menu aktif (latar `#BFEFCB`), kartu sorot gelap |
| RISIKO_RENDAH | `#2E9E5B` | badge |
| RISIKO_SEDANG | `#E0A100` | badge |
| RISIKO_TINGGI | `#E8590C` | badge |
| RISIKO_KRITIS | `#D6283B` | badge |
- Radius kartu 20–24 px, tombol & input 12 px (pill untuk badge), padding kartu 24 px, jarak antar kartu 20 px.
- Font: Inter (jika jar font dipasang) atau `Segoe UI`/`SansSerif`. Judul 28 bold, subjudul 14 abu, label 13, isi 14.
- Di `Tema.pasang()` set: `UIManager.put("Button.arc", 14)`, `"Component.arc", 14`, `"TextComponent.arc", 14`, `"ScrollBar.thumbArc", 999`, `"ScrollBar.width", 10`, `"Table.showHorizontalLines", true`, `"Table.showVerticalLines", false`, `"TableHeader.bottomSeparatorColor"`, `"TabbedPane.showTabSeparators"`. Gunakan juga `component.putClientProperty("FlatLaf.style", "arc: 14; ...")`.

## 5. Komponen yang dibuat (paket `ui/komponen`)
- `KartuPanel extends JPanel` — `setOpaque(false)`; `paintComponent` menggambar `RoundRectangle2D` putih + border `GARIS` + bayangan tipis (antialiasing ON). Konstruktor menerima warna latar (untuk varian kartu gelap).
- `TombolPrimer extends JButton` — latar AKSEN, teks gelap bold, membulat, hover lebih gelap. Varian `TombolSekunder` (outline).
- `Badge extends JLabel` — pill berwarna; metode `untukRisiko(TingkatRisiko)` dan `untukStatus(StatusInsiden)`.
- `SidebarItem` — tombol menu (ikon teks/simple + label); aktif = latar `#BFEFCB`; hover = abu muda.
- `GrafikBatang extends JComponent` — (opsional) bar chart digambar manual dengan `Graphics2D`: jumlah insiden per tingkat risiko, batang membulat, label di bawah.
- `TabelModern` — `JTable` ber-`FlatLaf` dengan tinggi baris 44, tanpa garis vertikal, header rata kiri tanpa 3D, baris terpilih hijau muda, renderer kolom Risiko/Status memakai `Badge`.

## 6. Layout halaman (paket `ui`)
`MainFrame`: `BorderLayout` — **WEST** sidebar lebar 250 px; **CENTER** `CardLayout` berisi halaman. Ukuran awal 1200×760, minimal 1000×650.

**Sidebar** (putih, garis kanan tipis): logo teks "CyberRespond" + subjudul kecil, label "PELAPOR" lalu item **Buat Laporan**, **Laporan Saya**; label "PETUGAS SOC" lalu item **Antrean Insiden** (badge angka = jumlah DITRIAGE+DIESKALASI). Bawah: kartu kecil peran aktif.

**Halaman Buat Laporan** (`FormLaporPanel`): judul besar + subjudul; satu `KartuPanel` berisi form 2 kolom (nama, departemen | kategori, judul | dampak, kemungkinan | deskripsi lebar penuh). Panel "Detail kategori" berganti sesuai kategori (CardLayout) dalam kartu terpisah di bawahnya. Tombol **Kirim laporan** primer rata kanan. Validasi: tampilkan pesan error merah di bawah tombol (bukan JOptionPane yang kaku), sukses → toast/banner hijau berisi ID & skor risiko.

**Halaman Laporan Saya**: kartu berisi tabel (ID, Judul, Kategori, Risiko badge, Status badge, Waktu) + kolom pencarian nama pelapor.

**Halaman Antrean Insiden** (`AntreanPanel` + `DetailInsidenPanel`):
- Baris atas: 4 kartu ringkasan (Menunggu, Ditangani, Dieskalasi, Selesai); kartu pertama varian gelap `#14301C`.
- Kartu kiri (± 60%): filter status & risiko (combo membulat) + tombol primer **Tugaskan berikutnya** + `TabelModern`.
- Kartu kanan (± 40%): detail insiden — judul, badge risiko/status, skor, analis, bagian "Rekomendasi tindakan", "Tindakan tercatat", "Riwayat" (timeline sederhana), lalu tombol **Mulai penanganan**, **Catat tindakan**, **Eskalasi**, **Selesaikan** (nonaktif sesuai status). Gunakan `JScrollPane` tanpa border.
- Dialog (eskalasi/selesaikan) berupa `JDialog` modal kecil bergaya sama, bukan `JOptionPane` polos.

## 7. Setup VS Code
Ekstensi: **Extension Pack for Java** (`vscjava.vscode-java-pack`), **GitHub Copilot** + **GitHub Copilot Chat**, opsional **GitLens**. Butuh **JDK 17+**.
`.vscode/settings.json`:
```json
{
  "java.project.sourcePaths": ["src"],
  "java.project.referencedLibraries": ["lib/**/*.jar"],
  "java.project.outputPath": "build/vscode-out"
}
```
Pastikan `.gitignore` memuat `/nbproject/private/`, `/build/`, `/dist/`, `/.vscode/` (opsional).

## 8. Definition of Done
- [ ] Tampilan ber-FlatLaf, tanpa elemen Metal lama.
- [ ] Sidebar + 3 halaman berfungsi, semua 9 FR masih bisa dijalankan dari UI.
- [ ] Badge risiko/status berwarna sesuai token.
- [ ] 3 test lulus; aplikasi jalan dari NetBeans maupun VS Code.
- [ ] Tidak ada perubahan di `model/service/repository`.
- [ ] Ambil screenshot tiap halaman untuk laporan BAB IV.
