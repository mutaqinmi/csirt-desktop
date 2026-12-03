# Spesifikasi Desain untuk Koding – CyberRespond

Dipakai saat menulis kode. Sumber kebenaran: Design Class Diagram di bawah (identik dengan laporan BAB III). Jika kode menyimpang (mis. menambah `setId`), perbarui diagram dan laporan, lalu catat di `03_STATUS_TODO_KEPUTUSAN.md`.

## 1. Struktur package yang disarankan
```
src/main/java/cyberrespond/
  Main.java
  model/       Insiden (abstract), InsidenMalware, InsidenPhishing, InsidenDDoS, InsidenKebocoranData,
               Analis (abstract), AnalisJunior, AnalisSenior, Pelapor, TindakanPenanganan, RiwayatPenanganan,
               KategoriAncaman, StatusInsiden, TingkatRisiko, JenisTindakan (enum), DapatDitugaskan (interface)
  exception/   InsidenTidakValidException, AnalisTidakTersediaException, TransisiStatusTidakValidException
  service/     InsidenManager, InsidenFactory, FormLaporan, LayananPenugasan
  repository/  InsidenRepository, AnalisRepository (interface), JdbcInsidenRepository, JdbcAnalisRepository, KoneksiDatabase
  ui/          MainFrame, FormLaporPanel, AntreanPanel, DetailInsidenPanel
```

## 2. Catatan implementasi
- `Insiden implements Comparable<Insiden>`: urut risiko tertinggi, skor tertinggi, waktu lapor paling awal (BR-04); dipakai `PriorityQueue` di `InsidenManager`.
- Skor: dampak × kemungkinan × 4 + bonus kategori, maksimum 100 (tabel bonus ada di PRD). `TingkatRisiko.dariSkor()` memetakan rentang 0–24/25–49/50–74/75–100.
- Perubahan status hanya lewat `Insiden.ubahStatus()` yang memanggil `StatusInsiden.bolehKe()`; melanggar berarti `TransisiStatusTidakValidException`. Setiap perubahan menambah `RiwayatPenanganan` (tanpa setter, append-only).
- `kapasitasMaks()`: Junior 2, Senior 4. `bisaMenangani()`: Junior RENDAH/SEDANG, Senior semua. Pemilihan analis di `LayananPenugasan`: yang tersedia dan berwenang, beban paling ringan, Junior lebih dulu untuk SEDANG/RENDAH.
- `Insiden.selesaikan()` menolak bila belum ada tindakan (`InsidenTidakValidException`).
- Atribut khusus kategori disimpan di kolom `detail` (format `kunci=nilai;kunci=nilai`) dan dirakit ulang oleh `InsidenFactory`.
- Kunci detail yang divalidasi `InsidenFactory`: Malware (`jumlahPerangkatTerinfeksi`, `ransomware`), Phishing (`emailPengirim`, `kredensialTerkirim`), DDoS (`trafikPuncakMbps`, `durasiMenit`), Kebocoran Data (`jumlahRecordBocor`, `dataSensitif`). Nilai jumlah harus bilangan bulat nonnegatif; nilai boolean harus `true` atau `false`.
- ID insiden dialokasikan berurutan oleh `InsidenFactory`; `InsidenManager` memulai urutan setelah ID terbesar yang sudah tersimpan agar objek memiliki ID sebelum disimpan.
- Data awal (seed): sekitar 2 Analis Junior dan 2 Analis Senior, dimasukkan saat tabel `analis` kosong.
- Gunakan `LocalDateTime.now()` untuk waktu (tanpa jam simulasi).
- Seluruh akses DB lewat interface repository; JDBC memakai try-with-resources dan `PreparedStatement`.
- Database SQLite berada di `~/.cyberrespond/cyberrespond.db`; properti sistem `cyberrespond.database.url` dapat mengubah JDBC URL, terutama untuk pengujian.
- Riwayat dan tindakan ditulis append-only. Penyimpanan ulang memperbarui baris insiden dan hanya menambahkan entri tindakan/riwayat yang belum ada.
- UI Swing: satu `MainFrame` dengan dua tab (Pelapor, Petugas SOC). UI hanya memanggil `InsidenManager`.

## 3. Skema database (SQLite)
```sql
CREATE TABLE analis (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  nama TEXT NOT NULL,
  level TEXT NOT NULL CHECK (level IN ('JUNIOR','SENIOR'))
);

CREATE TABLE insiden (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  kategori TEXT NOT NULL CHECK (kategori IN ('MALWARE','PHISHING','DDOS','KEBOCORAN_DATA')),
  judul TEXT NOT NULL,
  deskripsi TEXT NOT NULL,
  waktu_lapor TEXT NOT NULL,
  dampak INTEGER NOT NULL CHECK (dampak BETWEEN 1 AND 5),
  kemungkinan INTEGER NOT NULL CHECK (kemungkinan BETWEEN 1 AND 5),
  skor_risiko INTEGER,
  tingkat_risiko TEXT,
  status TEXT NOT NULL,
  ringkasan TEXT,
  detail TEXT,
  pelapor_nama TEXT NOT NULL,
  pelapor_departemen TEXT,
  analis_id INTEGER REFERENCES analis(id)
);

CREATE TABLE tindakan (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  insiden_id INTEGER NOT NULL REFERENCES insiden(id),
  jenis TEXT NOT NULL,
  deskripsi TEXT NOT NULL,
  waktu TEXT NOT NULL,
  analis_id INTEGER NOT NULL REFERENCES analis(id)
);

CREATE TABLE riwayat (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  insiden_id INTEGER NOT NULL REFERENCES insiden(id),
  waktu TEXT NOT NULL,
  aktor TEXT NOT NULL,
  status_lama TEXT,
  status_baru TEXT NOT NULL,
  catatan TEXT
);
```

## 4. Design Class Diagram (PlantUML)

### DCD 1A – Pelapor dan Hierarki Analis
```plantuml
@startuml
title Design Class Diagram 1A - Pelapor dan Hierarki Analis
skinparam classAttributeIconSize 0
hide empty members
interface DapatDitugaskan {
  + tersedia(): boolean
  + terimaTugas(i: Insiden): void
  + lepaskanTugas(i: Insiden): void
}
class Pelapor {
  - id: int
  - nama: String
  - departemen: String
  + Pelapor(id: int, nama: String, departemen: String)
  + getId(): int
  + getNama(): String
  + getDepartemen(): String
}
abstract class Analis {
  - id: int
  - nama: String
  - tugasAktif: List<Insiden>
  + Analis(id: int, nama: String)
  + {abstract} kapasitasMaks(): int
  + {abstract} bisaMenangani(t: TingkatRisiko): boolean
  + {abstract} getLevel(): String
  + tersedia(): boolean
  + terimaTugas(i: Insiden): void
  + lepaskanTugas(i: Insiden): void
  + pulihkanTugasAktif(tugas: List<Insiden>): void
  + getBebanKerja(): int
  + getId(): int
  + getNama(): String
  + getTugasAktif(): List<Insiden>
}
class AnalisJunior {
  + kapasitasMaks(): int
  + bisaMenangani(t: TingkatRisiko): boolean
  + getLevel(): String
}
class AnalisSenior {
  + kapasitasMaks(): int
  + bisaMenangani(t: TingkatRisiko): boolean
  + getLevel(): String
}
abstract class Insiden
Analis <|-- AnalisJunior
Analis <|-- AnalisSenior
DapatDitugaskan <|.. Analis
Pelapor "1" -- "0..*" Insiden : melaporkan
Analis "0..1" -- "0..*" Insiden : menangani
@enduml
```

### DCD 1B – Hierarki Insiden
```plantuml
@startuml
title Design Class Diagram 1B - Hierarki Insiden
skinparam classAttributeIconSize 0
hide empty members
left to right direction

interface "Comparable<Insiden>" as Comparable {
  + compareTo(lain: Insiden): int
}

abstract class Insiden {
  - id: int
  - judul: String
  - deskripsi: String
  - waktuLapor: LocalDateTime
  - dampak: int
  - kemungkinan: int
  - skorRisiko: int
  - tingkatRisiko: TingkatRisiko
  - status: StatusInsiden
  - ringkasanPenyelesaian: String
  - pelapor: Pelapor
  - analis: Analis
  - tindakan: List<TindakanPenanganan>
  - riwayat: List<RiwayatPenanganan>
  # Insiden(id, judul, deskripsi, dampak, kemungkinan, pelapor)
  + {abstract} hitungSkorRisiko(): int
  + {abstract} getKategori(): KategoriAncaman
  + {abstract} rekomendasiTindakan(): List<JenisTindakan>
  # hitungSkorDasar(): int
  # batasiSkor(skor: int): int
  + triase(): void
  + ubahStatus(baru: StatusInsiden, aktor: String, catatan: String): void
  + tugaskan(a: Analis): void
  + lepaskanAnalis(): void
  + tambahTindakan(t: TindakanPenanganan): void
  + naikkanTingkat(): void
  + selesaikan(ringkasan: String, aktor: String): void
  + pulihkanKeadaan(waktuLapor: LocalDateTime, skorRisiko: int, tingkatRisiko: TingkatRisiko, status: StatusInsiden, ringkasanPenyelesaian: String, analis: Analis, tindakan: List<TindakanPenanganan>, riwayat: List<RiwayatPenanganan>): void
  + compareTo(lain: Insiden): int
  + getId(): int
  + getJudul(): String
  + getDeskripsi(): String
  + getWaktuLapor(): LocalDateTime
  + getDampak(): int
  + getKemungkinan(): int
  + getStatus(): StatusInsiden
  + getTingkatRisiko(): TingkatRisiko
  + getSkorRisiko(): int
  + getRingkasanPenyelesaian(): String
  + getAnalis(): Analis
  + getPelapor(): Pelapor
  + getTindakan(): List<TindakanPenanganan>
  + getRiwayat(): List<RiwayatPenanganan>
}

class InsidenMalware {
  - jumlahPerangkatTerinfeksi: int
  - ransomware: boolean
  + InsidenMalware(id: int, judul: String, deskripsi: String, dampak: int, kemungkinan: int, pelapor: Pelapor, jumlahPerangkatTerinfeksi: int, ransomware: boolean)
  + hitungSkorRisiko(): int
  + getKategori(): KategoriAncaman
  + rekomendasiTindakan(): List<JenisTindakan>
  + getJumlahPerangkatTerinfeksi(): int
  + isRansomware(): boolean
}

class InsidenPhishing {
  - emailPengirim: String
  - kredensialTerkirim: boolean
  + InsidenPhishing(id: int, judul: String, deskripsi: String, dampak: int, kemungkinan: int, pelapor: Pelapor, emailPengirim: String, kredensialTerkirim: boolean)
  + hitungSkorRisiko(): int
  + getKategori(): KategoriAncaman
  + rekomendasiTindakan(): List<JenisTindakan>
  + getEmailPengirim(): String
  + isKredensialTerkirim(): boolean
}

class InsidenDDoS {
  - trafikPuncakMbps: int
  - durasiMenit: int
  + InsidenDDoS(id: int, judul: String, deskripsi: String, dampak: int, kemungkinan: int, pelapor: Pelapor, trafikPuncakMbps: int, durasiMenit: int)
  + hitungSkorRisiko(): int
  + getKategori(): KategoriAncaman
  + rekomendasiTindakan(): List<JenisTindakan>
  + getTrafikPuncakMbps(): int
  + getDurasiMenit(): int
}

class InsidenKebocoranData {
  - jumlahRecordBocor: int
  - dataSensitif: boolean
  + InsidenKebocoranData(id: int, judul: String, deskripsi: String, dampak: int, kemungkinan: int, pelapor: Pelapor, jumlahRecordBocor: int, dataSensitif: boolean)
  + hitungSkorRisiko(): int
  + getKategori(): KategoriAncaman
  + rekomendasiTindakan(): List<JenisTindakan>
  + getJumlahRecordBocor(): int
  + isDataSensitif(): boolean
}

Comparable <|.. Insiden
Insiden <|-- InsidenMalware
Insiden <|-- InsidenPhishing
Insiden <|-- InsidenDDoS
Insiden <|-- InsidenKebocoranData
@enduml
```

### DCD 1C – Relasi domain dan enumerasi
```plantuml
@startuml
title Design Class Diagram 1C - Relasi Domain, Kelas Pendukung, dan Enumerasi
skinparam classAttributeIconSize 0
hide empty members
left to right direction

abstract class Insiden
class Pelapor
abstract class Analis

class TindakanPenanganan {
  - id: int
  - jenis: JenisTindakan
  - deskripsi: String
  - waktu: LocalDateTime
  - pelaksana: Analis
  + TindakanPenanganan(jenis: JenisTindakan, deskripsi: String, pelaksana: Analis)
  + TindakanPenanganan(id: int, jenis: JenisTindakan, deskripsi: String, waktu: LocalDateTime, pelaksana: Analis)
  + ringkas(): String
  + getId(): int
  + getJenis(): JenisTindakan
  + getDeskripsi(): String
  + getWaktu(): LocalDateTime
  + getPelaksana(): Analis
}

class RiwayatPenanganan {
  - waktu: LocalDateTime
  - aktor: String
  - statusLama: StatusInsiden
  - statusBaru: StatusInsiden
  - catatan: String
  + RiwayatPenanganan(aktor: String, statusLama: StatusInsiden, statusBaru: StatusInsiden, catatan: String)
  + RiwayatPenanganan(aktor: String, statusLama: StatusInsiden, statusBaru: StatusInsiden, catatan: String, waktu: LocalDateTime)
  + getWaktu(): LocalDateTime
  + getAktor(): String
  + getStatusLama(): StatusInsiden
  + getStatusBaru(): StatusInsiden
  + getCatatan(): String
  + toString(): String
}

enum KategoriAncaman {
  MALWARE
  PHISHING
  DDOS
  KEBOCORAN_DATA
}

enum StatusInsiden {
  BARU
  DITRIAGE
  DITUGASKAN
  DALAM_PENANGANAN
  DIESKALASI
  SELESAI
  + bolehKe(tujuan: StatusInsiden): boolean
}

enum TingkatRisiko {
  RENDAH
  SEDANG
  TINGGI
  KRITIS
  + naik(): TingkatRisiko
  + {static} dariSkor(skor: int): TingkatRisiko
}

enum JenisTindakan {
  ISOLASI_PERANGKAT
  BLOKIR_IP
  RESET_KREDENSIAL
  PATCH_SISTEM
  PULIHKAN_BACKUP
  AKTIFKAN_RATE_LIMIT
  NOTIFIKASI_PENGGUNA
  ANALISIS_FORENSIK
}

Pelapor "1" -- "0..*" Insiden : melaporkan
Analis "0..1" -- "0..*" Insiden : menangani
Insiden "1" *-- "0..*" TindakanPenanganan
Insiden "1" *-- "1..*" RiwayatPenanganan
Analis "1" -- "0..*" TindakanPenanganan : melaksanakan

Insiden --> StatusInsiden
Insiden --> TingkatRisiko
Insiden ..> KategoriAncaman
Insiden ..> JenisTindakan
TindakanPenanganan --> JenisTindakan
RiwayatPenanganan --> StatusInsiden
@enduml
```

### DCD 2A – Layanan
```plantuml
@startuml
title Design Class Diagram 2A - Lapisan Layanan
skinparam classAttributeIconSize 0
hide empty members
left to right direction

abstract class Insiden
class Pelapor
abstract class Analis
enum KategoriAncaman
enum StatusInsiden
enum TingkatRisiko
enum JenisTindakan
class TindakanPenanganan
interface InsidenRepository
interface AnalisRepository

class FormLaporan {
  - kategori: KategoriAncaman
  - judul: String
  - deskripsi: String
  - dampak: int
  - kemungkinan: int
  - detail: Map<String, String>
  + FormLaporan(kategori: KategoriAncaman, judul: String, deskripsi: String, dampak: int, kemungkinan: int, detail: Map<String, String>)
  + getKategori(): KategoriAncaman
  + getJudul(): String
  + getDeskripsi(): String
  + getDampak(): int
  + getKemungkinan(): int
  + getDetail(): Map<String, String>
}

class InsidenFactory {
  - idBerikutnya: AtomicInteger
  + InsidenFactory()
  + InsidenFactory(idAwal: int)
  + buat(form: FormLaporan, pelapor: Pelapor): Insiden
  + buatUntukPemulihan(id: int, form: FormLaporan, pelapor: Pelapor): Insiden
  - validasi(form: FormLaporan): void
}

class InsidenManager {
  - antrean: PriorityQueue<Insiden>
  - daftarInsiden: Map<Integer, Insiden>
  + InsidenManager(ir: InsidenRepository, ar: AnalisRepository)
  + laporInsiden(form: FormLaporan, pelapor: Pelapor): Insiden
  + tugaskanInsidenBerikutnya(): Insiden
  + mulaiPenanganan(idInsiden: int, analis: Analis): void
  + catatTindakan(id: int, jenis: JenisTindakan, deskripsi: String, analis: Analis): TindakanPenanganan
  + eskalasi(idInsiden: int, alasan: String, aktor: String): void
  + selesaikan(idInsiden: int, ringkasan: String, analis: Analis): void
  + filterInsiden(status: StatusInsiden, tingkat: TingkatRisiko): List<Insiden>
  + riwayatInsiden(idInsiden: int): List<RiwayatPenanganan>
  - ambilInsiden(id: int): Insiden
  - periksaPenanggungJawab(i: Insiden, a: Analis): void
}

class LayananPenugasan {
  + pilihAnalis(i: Insiden, kandidat: List<Analis>): Analis
}

InsidenManager "1" o-- "0..*" Insiden : mengelola
InsidenManager ..> InsidenFactory : memakai
InsidenManager --> LayananPenugasan
InsidenManager --> InsidenRepository
InsidenManager --> AnalisRepository
InsidenFactory ..> FormLaporan
@enduml
```

### DCD 2B – Repository, koneksi, exception
```plantuml
@startuml
title Design Class Diagram 2B - Repository, Koneksi Database, dan Exception
skinparam classAttributeIconSize 0
hide empty members
left to right direction

abstract class Insiden
abstract class Analis
class InsidenFactory
class LayananPenugasan
class InsidenManager

interface InsidenRepository {
  + simpan(i: Insiden): void
  + cariById(id: int): Optional<Insiden>
  + semua(): List<Insiden>
}

interface AnalisRepository {
  + cariById(id: int): Optional<Analis>
  + semuaAnalis(): List<Analis>
}

class JdbcInsidenRepository {
  + JdbcInsidenRepository(db: KoneksiDatabase, ar: AnalisRepository)
  + simpan(i: Insiden): void
  + cariById(id: int): Optional<Insiden>
  + semua(): List<Insiden>
}

class JdbcAnalisRepository {
  + JdbcAnalisRepository(db: KoneksiDatabase)
  + cariById(id: int): Optional<Analis>
  + semuaAnalis(): List<Analis>
}

class KoneksiDatabase <<Singleton>> {
  - {static} instance: KoneksiDatabase
  - url: String
  - directory: Path
  - KoneksiDatabase()
  + {static} getInstance(): KoneksiDatabase
  + getKoneksi(): Connection
  + inisialisasiSkema(): void
}

class Exception
class InsidenTidakValidException
class AnalisTidakTersediaException
class TransisiStatusTidakValidException

InsidenRepository <|.. JdbcInsidenRepository
AnalisRepository <|.. JdbcAnalisRepository
JdbcInsidenRepository --> KoneksiDatabase
JdbcAnalisRepository --> KoneksiDatabase
InsidenManager --> InsidenRepository
InsidenManager --> AnalisRepository

Exception <|-- InsidenTidakValidException
Exception <|-- AnalisTidakTersediaException
Exception <|-- TransisiStatusTidakValidException

InsidenFactory ..> InsidenTidakValidException : <<throws>>
InsidenFactory ..> TransisiStatusTidakValidException : <<throws>>
LayananPenugasan ..> AnalisTidakTersediaException : <<throws>>
Insiden ..> TransisiStatusTidakValidException : <<throws>>
InsidenManager ..> InsidenTidakValidException : <<throws>>
InsidenManager ..> AnalisTidakTersediaException : <<throws>>
InsidenManager ..> TransisiStatusTidakValidException : <<throws>>
@enduml
```

### DCD 2C – UI
```plantuml
@startuml
title Design Class Diagram 2C - Lapisan Antarmuka Pengguna
skinparam classAttributeIconSize 0
hide empty members
class InsidenManager
class MainFrame {
  - manager: InsidenManager
  + MainFrame(manager: InsidenManager)
  - createHeader(): JPanel
  - createTabs(): JTabbedPane
  - createSocTab(): JPanel
}
class FormLaporPanel {
  - manager: InsidenManager
  + FormLaporPanel(manager: InsidenManager)
  - kirimLaporan(): void
  - muatLaporanSaya(): void
}
class AntreanPanel {
  - manager: InsidenManager
  + AntreanPanel(manager: InsidenManager, onSelected: Consumer<Insiden>)
  + refresh(): void
  + pilihInsiden(insiden: Insiden): void
  - tugaskanBerikutnya(): void
}
class DetailInsidenPanel {
  - manager: InsidenManager
  + DetailInsidenPanel(manager: InsidenManager)
  + setOnChanged(onChanged: Consumer<Insiden>): void
  + tampilkan(insiden: Insiden): void
  - mulaiPenanganan(): void
  - catatTindakan(): void
  - eskalasi(): void
  - selesaikan(): void
  - muatRiwayat(insiden: Insiden): String
}
MainFrame "1" *-- "1" FormLaporPanel
MainFrame "1" *-- "1" AntreanPanel
MainFrame "1" *-- "1" DetailInsidenPanel
MainFrame --> InsidenManager
FormLaporPanel ..> InsidenManager
AntreanPanel ..> InsidenManager
DetailInsidenPanel ..> InsidenManager
@enduml
```

## 5. Alur inti (Sequence Diagram)

### SD-1 Lapor insiden
```plantuml
' FILE: 05_SD1_LaporInsiden.puml
@startuml
title Sequence Diagram 1 - Melaporkan Insiden
autonumber
actor Pelapor
participant "FormLaporPanel" as UI
participant "InsidenManager" as M
participant "InsidenFactory" as F
participant "Insiden\n(subkelas sesuai kategori)" as I
participant "JdbcInsidenRepository" as R
database "SQLite" as DB

Pelapor -> UI : isi form dan klik Kirim
UI -> M : laporInsiden(form, pelapor)
M -> F : buat(form, pelapor)
alt data laporan valid
  create I
  F -> I : <<create>>
  F --> M : insiden
  M -> I : triase()
  activate I
  I -> I : hitungSkorRisiko()
  I -> I : TingkatRisiko.dariSkor(skor)
  I -> I : ubahStatus(DITRIAGE, "SISTEM", "Triase otomatis")
  I --> M
  deactivate I
  M -> M : antrean.add(insiden)
  M -> R : simpan(insiden)
  R -> DB : INSERT insiden dan riwayat
  DB --> R : OK
  R --> M
  M --> UI : insiden
  UI --> Pelapor : tampilkan ID dan tingkat risiko
else data tidak valid
  F --> M : throw InsidenTidakValidException
  M --> UI : throw InsidenTidakValidException
  UI --> Pelapor : tampilkan pesan kesalahan
end
@enduml
```

### SD-2 Penugasan analis
```plantuml
' FILE: 06_SD2_PenugasanAnalis.puml
@startuml
title Sequence Diagram 2 - Penugasan Analis Otomatis
autonumber
actor "Petugas SOC" as Mgr
participant "AntreanPanel" as UI
participant "InsidenManager" as M
participant "AnalisRepository" as PR
participant "LayananPenugasan" as L
participant "Insiden" as I
participant "Analis" as A
participant "InsidenRepository" as R

Mgr -> UI : klik "Tugaskan Berikutnya"
UI -> M : tugaskanInsidenBerikutnya()
M -> M : antrean.poll()
M -> PR : semuaAnalis()
PR --> M : daftarAnalis
M -> L : pilihAnalis(insiden, daftarAnalis)
loop untuk setiap analis kandidat
  L -> A : tersedia()
  L -> A : bisaMenangani(tingkatRisiko)
end
alt analis ditemukan
  L --> M : analis
  M -> I : tugaskan(analis)
  I -> A : terimaTugas(this)
  A --> I
  I -> I : ubahStatus(DITUGASKAN, "SISTEM", "Ditugaskan ke analis")
  I --> M
  M -> R : simpan(insiden)
  R --> M
  M --> UI : insiden
  UI --> Mgr : tampilkan nama analis penerima
else tidak ada analis yang memenuhi syarat
  L --> M : throw AnalisTidakTersediaException
  M -> M : antrean.add(insiden)
  M --> UI : throw AnalisTidakTersediaException
  UI --> Mgr : tampilkan "Analis tidak tersedia"
end
@enduml
```

### SD-3 Eskalasi
```plantuml
' FILE: 07_SD3_Eskalasi.puml
@startuml
title Sequence Diagram 3 - Eskalasi Insiden
autonumber
actor "Petugas SOC" as Petugas
participant "DetailInsidenPanel" as UI
participant "InsidenManager" as M
participant "Insiden" as I
participant "Analis" as A
participant "InsidenRepository" as R

Petugas -> UI : klik Eskalasi dan isi alasan
UI -> M : eskalasi(idInsiden, alasan, aktor)
M -> M : ambilInsiden(idInsiden)
M -> I : ubahStatus(DIESKALASI, aktor, alasan)
alt transisi status sah
  I --> M
  M -> I : lepaskanAnalis()
  I -> A : lepaskanTugas(this)
  A --> I
  M -> I : naikkanTingkat()
  I -> I : tingkatRisiko = tingkatRisiko.naik()
  I -> I : hitung ulang tenggatSLA
  M -> M : antrean.add(insiden)
  M -> R : simpan(insiden)
  R --> M
  M --> UI : sukses
  UI --> Petugas : tampilkan "Insiden dieskalasi"
else transisi tidak sah
  I --> M : throw TransisiStatusTidakValidException
  M --> UI : throw TransisiStatusTidakValidException
  UI --> Petugas : tampilkan pesan kesalahan
end
@enduml
```

### SD-4 Mulai penanganan dan catat tindakan
```plantuml
' FILE: 08a_SD4_MulaiCatat.puml
@startuml
title Sequence Diagram 4 - Mulai Penanganan dan Pencatatan Tindakan
autonumber
actor "Petugas SOC" as Petugas
participant "DetailInsidenPanel" as UI
participant "InsidenManager" as M
participant "Insiden" as I
participant "TindakanPenanganan" as T
participant "InsidenRepository" as R

== Mulai penanganan ==
Petugas -> UI : klik "Mulai Penanganan"
UI -> M : mulaiPenanganan(idInsiden, analis)
M -> M : ambilInsiden(idInsiden)
M -> M : periksaPenanggungJawab(insiden, analis)
M -> I : ubahStatus(DALAM_PENANGANAN, analis.getNama(), "Penanganan dimulai")
M -> R : simpan(insiden)
M --> UI : sukses

== Catat tindakan ==
Petugas -> UI : pilih jenis, isi deskripsi, klik Catat
UI -> M : catatTindakan(idInsiden, jenis, deskripsi, analis)
M -> M : periksaPenanggungJawab(insiden, analis)
create T
M -> T : <<create>> TindakanPenanganan(jenis, deskripsi, analis)
M -> I : tambahTindakan(tindakan)
M -> R : simpan(insiden)
M --> UI : tindakan
@enduml
```

### SD-5 Selesaikan insiden
```plantuml
' FILE: 08b_SD5_SelesaiTutup.puml
@startuml
title Sequence Diagram 5 - Penyelesaian Insiden
autonumber
actor "Petugas SOC" as Petugas
participant "DetailInsidenPanel" as UI
participant "InsidenManager" as M
participant "Insiden" as I
participant "InsidenRepository" as R

== Selesaikan insiden ==
Petugas -> UI : isi ringkasan, klik Selesaikan
UI -> M : selesaikan(idInsiden, ringkasan, analis)
M -> M : periksaPenanggungJawab(insiden, analis)
M -> I : selesaikan(ringkasan, analis.getNama())
alt minimal satu tindakan tercatat
  I -> I : ubahStatus(SELESAI, aktor, ringkasan)
  I -> I : lepaskanAnalis()
  I --> M
  M -> R : simpan(insiden)
  M --> UI : sukses
else belum ada tindakan
  I --> M : throw InsidenTidakValidException
  M --> UI : throw InsidenTidakValidException
  UI --> Petugas : tampilkan pesan "Catat minimal satu tindakan"
end

@enduml
```

## 6. Pemetaan prinsip PBO ke rancangan
| Konsep | Wujud dalam rancangan |
|---|---|
| Class & Object, Constructor | Seluruh kelas di Design Class Diagram; constructor bervalidasi pada `Insiden`, `Pelapor`, dan `Analis`. |
| Encapsulation | Semua atribut `private`; perubahan status hanya lewat `ubahStatus()`; `tugasAktif` tidak diekspos langsung. |
| Inheritance | `Analis → AnalisJunior/AnalisSenior`; `Insiden → 4 subkelas`; `Exception → 3 exception khusus`. |
| Polymorphism | `hitungSkorRisiko()`, `rekomendasiTindakan()`, `kapasitasMaks()`, `bisaMenangani()` dipanggil lewat tipe induk. |
| Abstraction | Kelas abstrak `Insiden` dan `Analis`; interface `DapatDitugaskan`, `InsidenRepository`, `AnalisRepository`. |
| Association / Aggregation / Composition | Pelapor–Insiden (assoc), InsidenManager ◇ Insiden (aggr), Insiden ◆ Tindakan/Riwayat (comp). |
| Collection | `PriorityQueue` (antrean), `HashMap` (indeks insiden), `ArrayList` (tindakan, riwayat). |
| Exception Handling | 3 exception khusus, `try/catch` di UI, dan try-with-resources di JDBC. |
| Logika bisnis / simulasi | Skor risiko, antrean prioritas, penugasan otomatis, eskalasi. |

