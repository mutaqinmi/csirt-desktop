import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.PeranPengguna;
import cyberrespond.model.StatusInsiden;
import cyberrespond.repository.JdbcAnalisRepository;
import cyberrespond.repository.JdbcInsidenRepository;
import cyberrespond.repository.JdbcNotifikasiRepository;
import cyberrespond.repository.KoneksiDatabase;
import cyberrespond.service.InsidenManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

public class JdbcMigrationTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("cyberrespond-migration-", ".db");
        System.setProperty(
                "cyberrespond.database.url", "jdbc:sqlite:" + databaseFile.toAbsolutePath());
        try {
            buatSkemaLama(databaseFile);
            ujiMigrasiDanRepository();
            System.out.println("Lulus: " + checks + " pemeriksaan migrasi SQLite.");
        } finally {
            Files.deleteIfExists(Path.of(databaseFile + "-wal"));
            Files.deleteIfExists(Path.of(databaseFile + "-shm"));
            Files.deleteIfExists(databaseFile);
            System.clearProperty("cyberrespond.database.url");
        }
    }

    private static void ujiMigrasiDanRepository() throws Exception {
        KoneksiDatabase database = KoneksiDatabase.getInstance();
        database.inisialisasiSkema();
        database.inisialisasiSkema();

        JdbcAnalisRepository analisRepository = new JdbcAnalisRepository(database);
        List<Analis> analis = analisRepository.semuaAnalis();
        check(analis.size() == 4, "Semua analis lama tetap ada");
        check(analis.stream().anyMatch(a -> a.getNama().equals("Rina")
                        && a.menguasai(cyberrespond.model.KategoriAncaman.PHISHING)),
                "Spesialisasi Rina dimigrasikan");
        check(analis.stream().anyMatch(a -> a.getNama().equals("Dimas")
                        && a.menguasai(cyberrespond.model.KategoriAncaman.DDOS)),
                "Spesialisasi Dimas dimigrasikan");
        check(analis.stream().anyMatch(a -> a.getNama().equals("Budi")
                        && a.menguasai(cyberrespond.model.KategoriAncaman.MALWARE)),
                "Spesialisasi Budi dimigrasikan");
        check(analis.stream().anyMatch(a -> a.getNama().equals("Sari")
                        && a.menguasai(cyberrespond.model.KategoriAncaman.KEBOCORAN_DATA)),
                "Spesialisasi Sari dimigrasikan");

        JdbcInsidenRepository insidenRepository =
                new JdbcInsidenRepository(database, analisRepository);
        Insiden insiden = insidenRepository.cariById(1).orElseThrow();
        check(insiden.getJudul().equals("Insiden lama"), "Data insiden lama tetap ada");
        check(insiden.getTindakan().size() == 1, "Tindakan lama tetap ada");
        check(insiden.getRiwayat().size() == 3, "Riwayat lama tetap ada");
        check(insiden.getAnalis().getId() == 3, "Relasi analis lama tetap ada");

        insiden.ubahStatus(StatusInsiden.MENUNGGU_INFO, "Petugas SOC", "Pertanyaan");
        insidenRepository.simpan(insiden);
        JdbcAnalisRepository analisSetelahMuatUlang = new JdbcAnalisRepository(database);
        JdbcInsidenRepository insidenSetelahMuatUlang =
                new JdbcInsidenRepository(database, analisSetelahMuatUlang);
        Insiden menunggu = insidenSetelahMuatUlang.cariById(1).orElseThrow();
        check(menunggu.getStatus() == StatusInsiden.MENUNGGU_INFO,
                "Status baru tersimpan dan dapat dipulihkan");
        new InsidenManager(insidenSetelahMuatUlang, analisSetelahMuatUlang);
        check(analisSetelahMuatUlang.cariById(3).orElseThrow().getBebanKerja() == 1,
                "Beban analis menunggu informasi dipulihkan");

        ujiStatusBaruDiterima(database);
        ujiNotifikasi(database);
    }

    private static void ujiStatusBaruDiterima(KoneksiDatabase database) throws Exception {
        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(
                        "UPDATE insiden SET status = ? WHERE id = 1")) {
            for (StatusInsiden status : List.of(
                    StatusInsiden.MENUNGGU_INFO,
                    StatusInsiden.DITUTUP,
                    StatusInsiden.DIBUKA_KEMBALI)) {
                statement.setString(1, status.name());
                check(statement.executeUpdate() == 1,
                        "Skema menerima status " + status.name());
            }
        }
    }

    private static void ujiNotifikasi(KoneksiDatabase database) {
        JdbcNotifikasiRepository repository = new JdbcNotifikasiRepository(database);
        repository.simpan(new Notifikasi(1, PeranPengguna.PELAPOR, "Pelapor Lama", "Laporan diterima"));
        repository.simpan(new Notifikasi(1, PeranPengguna.PETUGAS_SOC, null, "Laporan baru"));

        List<Notifikasi> untukPelapor =
                repository.untuk(PeranPengguna.PELAPOR, "pelapor lama");
        List<Notifikasi> untukSoc = repository.untuk(PeranPengguna.PETUGAS_SOC, null);
        check(untukPelapor.size() == 1, "Notifikasi pelapor dicari tanpa peka kapital");
        check(untukSoc.size() == 1, "Notifikasi SOC dapat dibaca");
        check(repository.jumlahBelumDibaca(PeranPengguna.PELAPOR, "Pelapor Lama") == 1,
                "Hitungan notifikasi pelapor belum dibaca benar");
        check(repository.jumlahBelumDibaca(PeranPengguna.PETUGAS_SOC, null) == 1,
                "Hitungan notifikasi SOC belum dibaca benar");

        repository.tandaiDibaca(untukPelapor.get(0).getId());
        check(repository.jumlahBelumDibaca(PeranPengguna.PELAPOR, "Pelapor Lama") == 0,
                "Menandai notifikasi dibaca memperbarui hitungan");
        check(repository.untuk(PeranPengguna.PELAPOR, "Pelapor Lama").get(0).isDibaca(),
                "Status dibaca tersimpan");
        expect(IllegalArgumentException.class, () -> repository.tandaiDibaca(999));
        expect(IllegalArgumentException.class,
                () -> repository.untuk(PeranPengguna.PELAPOR, " "));
    }

    private static void buatSkemaLama(Path databaseFile) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + databaseFile.toAbsolutePath());
                Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE analis (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  nama TEXT NOT NULL,
                  level TEXT NOT NULL CHECK (level IN ('JUNIOR','SENIOR'))
                )
                """);
            statement.execute("""
                CREATE TABLE insiden (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  kategori TEXT NOT NULL CHECK (
                    kategori IN ('MALWARE','PHISHING','DDOS','KEBOCORAN_DATA')
                  ),
                  judul TEXT NOT NULL,
                  deskripsi TEXT NOT NULL,
                  waktu_lapor TEXT NOT NULL,
                  dampak INTEGER NOT NULL CHECK (dampak BETWEEN 1 AND 5),
                  kemungkinan INTEGER NOT NULL CHECK (kemungkinan BETWEEN 1 AND 5),
                  skor_risiko INTEGER CHECK (skor_risiko BETWEEN 0 AND 100),
                  tingkat_risiko TEXT CHECK (
                    tingkat_risiko IS NULL OR
                    tingkat_risiko IN ('RENDAH','SEDANG','TINGGI','KRITIS')
                  ),
                  status TEXT NOT NULL CHECK (
                    status IN ('BARU','DITRIAGE','DITUGASKAN','DALAM_PENANGANAN',
                               'DIESKALASI','SELESAI')
                  ),
                  ringkasan TEXT,
                  detail TEXT,
                  pelapor_nama TEXT NOT NULL,
                  pelapor_departemen TEXT,
                  analis_id INTEGER REFERENCES analis(id)
                )
                """);
            statement.execute("""
                CREATE TABLE tindakan (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  insiden_id INTEGER NOT NULL REFERENCES insiden(id),
                  jenis TEXT NOT NULL,
                  deskripsi TEXT NOT NULL,
                  waktu TEXT NOT NULL,
                  analis_id INTEGER NOT NULL REFERENCES analis(id)
                )
                """);
            statement.execute("""
                CREATE TABLE riwayat (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  insiden_id INTEGER NOT NULL REFERENCES insiden(id),
                  waktu TEXT NOT NULL,
                  aktor TEXT NOT NULL,
                  status_lama TEXT,
                  status_baru TEXT NOT NULL,
                  catatan TEXT
                )
                """);
            statement.execute("""
                INSERT INTO analis(id, nama, level) VALUES
                  (1, 'Analis Junior 1', 'JUNIOR'),
                  (2, 'Analis Junior 2', 'JUNIOR'),
                  (3, 'Analis Senior 1', 'SENIOR'),
                  (4, 'Analis Senior 2', 'SENIOR')
                """);
            statement.execute("""
                INSERT INTO insiden(
                  id, kategori, judul, deskripsi, waktu_lapor, dampak, kemungkinan,
                  skor_risiko, tingkat_risiko, status, ringkasan, detail,
                  pelapor_nama, pelapor_departemen, analis_id
                ) VALUES (
                  1, 'PHISHING', 'Insiden lama', 'Email lama',
                  '2026-12-03T10:00:00', 3, 3, 36, 'SEDANG', 'DALAM_PENANGANAN',
                  NULL, 'emailPengirim=sender%40example.test;kredensialTerkirim=false',
                  'Pelapor Lama', 'IT', 3
                )
                """);
            statement.execute("""
                INSERT INTO tindakan(id, insiden_id, jenis, deskripsi, waktu, analis_id)
                VALUES (1, 1, 'RESET_KREDENSIAL', 'Kredensial direset',
                        '2026-12-03T10:05:00', 3)
                """);
            statement.execute("""
                INSERT INTO riwayat(
                  insiden_id, waktu, aktor, status_lama, status_baru, catatan
                ) VALUES
                  (1, '2026-12-03T10:00:00', 'SISTEM', 'BARU', 'DITRIAGE', 'Triase otomatis'),
                  (1, '2026-12-03T10:01:00', 'SISTEM', 'DITRIAGE', 'DITUGASKAN', 'Ditugaskan'),
                  (1, '2026-12-03T10:02:00', 'Analis Senior 1',
                      'DITUGASKAN', 'DALAM_PENANGANAN', 'Penanganan dimulai')
                """);
        }
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }

    private static void expect(Class<? extends Throwable> tipe, Runnable aksi) {
        checks++;
        try {
            aksi.run();
        } catch (RuntimeException ex) {
            if (tipe.isInstance(ex)) {
                return;
            }
            throw new AssertionError(
                    "Diharapkan " + tipe.getSimpleName() + ", tetapi terjadi "
                    + ex.getClass().getSimpleName(), ex);
        }
        throw new AssertionError("Diharapkan exception " + tipe.getSimpleName());
    }
}
