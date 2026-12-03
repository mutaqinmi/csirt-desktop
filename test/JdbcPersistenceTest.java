import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.repository.JdbcAnalisRepository;
import cyberrespond.repository.JdbcInsidenRepository;
import cyberrespond.repository.KoneksiDatabase;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class JdbcPersistenceTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("cyberrespond-test-", ".db");
        System.setProperty(
                "cyberrespond.database.url", "jdbc:sqlite:" + databaseFile.toAbsolutePath());
        try {
            runPersistenceChecks();
            System.out.println("Lulus: " + checks + " pemeriksaan SQLite.");
        } finally {
            Files.deleteIfExists(Path.of(databaseFile + "-wal"));
            Files.deleteIfExists(Path.of(databaseFile + "-shm"));
            Files.deleteIfExists(databaseFile);
            System.clearProperty("cyberrespond.database.url");
        }
    }

    private static void runPersistenceChecks() throws Exception {
        KoneksiDatabase database = KoneksiDatabase.getInstance();
        database.inisialisasiSkema();

        JdbcAnalisRepository analisRepository = new JdbcAnalisRepository(database);
        check(analisRepository.semuaAnalis().size() == 4,
                "Skema harus membuat dua analis Junior dan dua Senior");

        JdbcInsidenRepository insidenRepository =
                new JdbcInsidenRepository(database, analisRepository);
        InsidenManager manager = new InsidenManager(insidenRepository, analisRepository);
        Pelapor pelapor = new Pelapor(0, "Pelapor SQLite", "IT");
        Insiden dilaporkan = manager.laporInsiden(
                new FormLaporan(
                        KategoriAncaman.PHISHING,
                        "Email phishing",
                        "Kredensial dilaporkan terkirim",
                        3,
                        3,
                        Map.of(
                                "emailPengirim", "phish;tag=42@example.test",
                                "kredensialTerkirim", "true")),
                pelapor);
        check(insidenRepository.cariById(dilaporkan.getId()).isPresent(),
                "Laporan harus langsung tersimpan di SQLite");
        check(insidenRepository.semua().size() == 1,
                "Repository harus membaca seluruh laporan");

        Insiden ditugaskan = manager.tugaskanInsidenBerikutnya();
        check(ditugaskan.getAnalis() instanceof cyberrespond.model.AnalisSenior,
                "Insiden TINGGI harus diberikan kepada analis Senior");
        Analis analis = ditugaskan.getAnalis();
        manager.mulaiPenanganan(ditugaskan.getId(), analis);
        manager.catatTindakan(
                ditugaskan.getId(),
                JenisTindakan.RESET_KREDENSIAL,
                "Kredensial pengguna direset",
                analis);
        check(analis.getBebanKerja() == 1, "Tugas aktif harus tercatat pada analis");

        JdbcAnalisRepository analisSetelahBukaUlang = new JdbcAnalisRepository(database);
        JdbcInsidenRepository insidenSetelahBukaUlang =
                new JdbcInsidenRepository(database, analisSetelahBukaUlang);
        InsidenManager managerSetelahBukaUlang =
                new InsidenManager(insidenSetelahBukaUlang, analisSetelahBukaUlang);
        Insiden dipulihkan = managerSetelahBukaUlang
                .filterInsiden(StatusInsiden.DALAM_PENANGANAN, TingkatRisiko.TINGGI)
                .get(0);
        check(dipulihkan.getWaktuLapor().equals(dilaporkan.getWaktuLapor()),
                "Waktu laporan harus tetap sama setelah aplikasi dibuka ulang");
        check(((cyberrespond.model.InsidenPhishing) dipulihkan)
                        .getEmailPengirim().equals("phish;tag=42@example.test"),
                "Detail kategori harus tersimpan dengan karakter pemisah");
        check(dipulihkan.getTindakan().size() == 1,
                "Tindakan harus dipulihkan dari SQLite");
        check(dipulihkan.getTindakan().get(0).getId() > 0,
                "Tindakan yang dipulihkan harus memiliki ID database");
        check(dipulihkan.getRiwayat().size() == 4,
                "Riwayat harus dipulihkan tanpa kehilangan perubahan");
        Analis analisDipulihkan = dipulihkan.getAnalis();
        check(analisDipulihkan.getBebanKerja() == 1,
                "Beban analis aktif harus dipulihkan dari insiden tersimpan");

        managerSetelahBukaUlang.selesaikan(
                dipulihkan.getId(), "Akun berhasil diamankan", analisDipulihkan);
        Insiden selesai = insidenSetelahBukaUlang.cariById(dipulihkan.getId()).orElseThrow();
        check(selesai.getStatus() == StatusInsiden.SELESAI,
                "Status penyelesaian harus tersimpan");
        check(selesai.getRingkasanPenyelesaian().equals("Akun berhasil diamankan"),
                "Ringkasan penyelesaian harus tersimpan");

        insidenSetelahBukaUlang.simpan(selesai);
        Insiden setelahSimpanUlang =
                insidenSetelahBukaUlang.cariById(selesai.getId()).orElseThrow();
        check(setelahSimpanUlang.getTindakan().size() == 1,
                "Simpan ulang tidak boleh menggandakan tindakan");
        check(setelahSimpanUlang.getRiwayat().size() == 5,
                "Simpan ulang tidak boleh menggandakan atau menghapus riwayat");
        check(analisSetelahBukaUlang.cariById(analisDipulihkan.getId()).orElseThrow()
                        .getBebanKerja() == 0,
                "Penyelesaian harus melepas tugas aktif");
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }
}
