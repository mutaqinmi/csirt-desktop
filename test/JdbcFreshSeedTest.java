import cyberrespond.model.Analis;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.repository.JdbcAnalisRepository;
import cyberrespond.repository.KoneksiDatabase;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class JdbcFreshSeedTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("cyberrespond-seed-", ".db");
        System.setProperty(
                "cyberrespond.database.url", "jdbc:sqlite:" + databaseFile.toAbsolutePath());
        try {
            KoneksiDatabase database = KoneksiDatabase.getInstance();
            database.inisialisasiSkema();
            JdbcAnalisRepository repository = new JdbcAnalisRepository(database);
            List<Analis> analis = repository.semuaAnalis();
            Map<String, KategoriAncaman> spesialisasi = Map.of(
                    "Rina", KategoriAncaman.PHISHING,
                    "Dimas", KategoriAncaman.DDOS,
                    "Budi", KategoriAncaman.MALWARE,
                    "Sari", KategoriAncaman.KEBOCORAN_DATA);

            check(analis.size() == 4, "Database baru membuat empat analis seed");
            for (Map.Entry<String, KategoriAncaman> entri : spesialisasi.entrySet()) {
                check(analis.stream().anyMatch(a -> a.getNama().equals(entri.getKey())
                                && a.menguasai(entri.getValue())),
                        "Seed " + entri.getKey() + " memiliki spesialisasi sesuai");
            }
            database.inisialisasiSkema();
            check(repository.semuaAnalis().size() == 4,
                    "Inisialisasi ulang tidak menggandakan analis seed");
            System.out.println("Lulus: " + checks + " pemeriksaan seed analis.");
        } finally {
            Files.deleteIfExists(Path.of(databaseFile + "-wal"));
            Files.deleteIfExists(Path.of(databaseFile + "-shm"));
            Files.deleteIfExists(databaseFile);
            System.clearProperty("cyberrespond.database.url");
        }
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }
}
