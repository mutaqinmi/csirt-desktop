import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.model.Analis;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.repository.AnalisRepository;
import cyberrespond.repository.InsidenRepository;
import cyberrespond.service.BebanTerendah;
import cyberrespond.service.InsidenManager;
import cyberrespond.service.LayananPenugasan;
import cyberrespond.service.Spesialisasi;
import cyberrespond.service.StrategiPenugasan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class StrategiPenugasanTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testStrategiDefaultMempertahankanPemilihanLama();
        testStrategiSpesialisasiDanFallback();
        testManagerMenyediakanStrategi();
        System.out.println("Lulus: " + checks + " pemeriksaan strategi penugasan.");
    }

    private static void testStrategiDefaultMempertahankanPemilihanLama() throws Exception {
        LayananPenugasan layanan = new LayananPenugasan();
        check(layanan.getStrategi() instanceof BebanTerendah,
                "Strategi default adalah BebanTerendah");

        Insiden risikoSedang = phishing(1, 3, 3, false);
        risikoSedang.triase();
        AnalisJunior junior = new AnalisJunior(10, "Junior");
        AnalisSenior senior = new AnalisSenior(1, "Senior");
        check(layanan.pilihAnalis(risikoSedang, List.of(senior, junior)) == junior,
                "Junior dipilih saat beban sama untuk risiko sedang");

        junior.terimaTugas(phishing(2, 1, 1, false));
        check(layanan.pilihAnalis(risikoSedang, List.of(junior, senior)) == senior,
                "Beban yang lebih rendah mengungguli level junior");

        AnalisJunior juniorIdBesar = new AnalisJunior(20, "Junior 20");
        AnalisJunior juniorIdKecil = new AnalisJunior(3, "Junior 3");
        check(layanan.pilihAnalis(risikoSedang, List.of(juniorIdBesar, juniorIdKecil))
                        == juniorIdKecil,
                "ID terkecil menjadi pemutus seri");

        Insiden risikoTinggi = phishing(3, 3, 3, true);
        risikoTinggi.triase();
        check(layanan.pilihAnalis(risikoTinggi, List.of(junior, senior)) == senior,
                "Risiko tinggi hanya memilih analis senior");
        expect(AnalisTidakTersediaException.class,
                () -> layanan.pilihAnalis(risikoTinggi, List.of(junior)));
        expect(AnalisTidakTersediaException.class,
                () -> layanan.pilihAnalis(phishing(4, 2, 2, false), List.of(junior, senior)));
    }

    private static void testStrategiSpesialisasiDanFallback() throws Exception {
        Spesialisasi strategi = new Spesialisasi();
        Insiden risikoSedang = phishing(5, 3, 3, false);
        risikoSedang.triase();
        AnalisJunior spesialisJunior = new AnalisJunior(
                8, "Spesialis Junior", Set.of(KategoriAncaman.PHISHING));
        AnalisSenior spesialisSenior = new AnalisSenior(
                2, "Spesialis Senior", Set.of(KategoriAncaman.PHISHING));
        spesialisJunior.terimaTugas(phishing(6, 1, 1, false));
        check(strategi.pilih(risikoSedang, List.of(spesialisJunior, spesialisSenior))
                        == spesialisSenior,
                "Spesialis dengan beban terendah diprioritaskan");

        AnalisSenior seniorIdBesar = new AnalisSenior(
                15, "Senior 15", Set.of(KategoriAncaman.PHISHING));
        AnalisSenior seniorIdKecil = new AnalisSenior(
                4, "Senior 4", Set.of(KategoriAncaman.PHISHING));
        check(strategi.pilih(risikoSedang, List.of(seniorIdBesar, seniorIdKecil))
                        == seniorIdKecil,
                "ID terkecil memutus seri antarspesialis");

        AnalisJunior juniorUmum = new AnalisJunior(1, "Junior Umum");
        AnalisSenior seniorUmum = new AnalisSenior(9, "Senior Umum");
        check(strategi.pilih(risikoSedang, List.of(seniorUmum, juniorUmum)) == juniorUmum,
                "Strategi fallback memakai BebanTerendah jika tak ada spesialis");

        Insiden risikoTinggi = phishing(7, 3, 3, true);
        risikoTinggi.triase();
        AnalisJunior spesialisJuniorTinggi = new AnalisJunior(
                3, "Junior Phishing", Set.of(KategoriAncaman.PHISHING));
        check(strategi.pilih(risikoTinggi, List.of(spesialisJuniorTinggi, seniorUmum))
                        == seniorUmum,
                "Spesialisasi tetap tidak menugaskan risiko tinggi kepada junior");

        spesialisJuniorTinggi.terimaTugas(phishing(8, 1, 1, false));
        spesialisJuniorTinggi.terimaTugas(phishing(9, 1, 1, false));
        AnalisSenior spesialisSeniorBebas = new AnalisSenior(
                10, "Senior Phishing", Set.of(KategoriAncaman.PHISHING));
        check(strategi.pilih(risikoSedang,
                List.of(spesialisJuniorTinggi, spesialisSeniorBebas)) == spesialisSeniorBebas,
                "Analis spesialis yang penuh tidak dipilih");
    }

    private static void testManagerMenyediakanStrategi() {
        InsidenManager manager = new InsidenManager(
                new MemoryInsidenRepository(), new MemoryAnalisRepository());
        check(manager.getStrategiPenugasan() instanceof BebanTerendah,
                "Manager menggunakan strategi default BebanTerendah");
        check(manager.daftarStrategi().size() == 2,
                "Manager menyediakan dua strategi penugasan");
        check(manager.daftarStrategi().get(0) instanceof BebanTerendah,
                "Strategi BebanTerendah tersedia");
        check(manager.daftarStrategi().get(1) instanceof Spesialisasi,
                "Strategi Spesialisasi tersedia");
        expect(UnsupportedOperationException.class,
                () -> manager.daftarStrategi().clear());

        StrategiPenugasan strategi = new Spesialisasi();
        manager.setStrategiPenugasan(strategi);
        check(manager.getStrategiPenugasan() == strategi,
                "Manager menerapkan strategi yang dipilih");
        expect(NullPointerException.class, () -> manager.setStrategiPenugasan(null));
    }

    private static Insiden phishing(int id, int dampak, int kemungkinan, boolean kredensial)
            throws InsidenTidakValidException {
        return new InsidenPhishing(id, "Phishing", "Email mencurigakan", dampak, kemungkinan,
                new Pelapor(1, "Pelapor", "IT"), "sender@example.test", kredensial);
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }

    private static void expect(Class<? extends Throwable> tipe, ThrowingRunnable aksi) {
        checks++;
        try {
            aksi.run();
        } catch (Exception ex) {
            if (tipe.isInstance(ex)) {
                return;
            }
            throw new AssertionError(
                    "Diharapkan " + tipe.getSimpleName() + ", tetapi terjadi "
                    + ex.getClass().getSimpleName(), ex);
        }
        throw new AssertionError("Diharapkan exception " + tipe.getSimpleName());
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static final class MemoryInsidenRepository implements InsidenRepository {

        private final Map<Integer, Insiden> data = new HashMap<>();

        @Override
        public void simpan(Insiden insiden) {
            data.put(insiden.getId(), insiden);
        }

        @Override
        public Optional<Insiden> cariById(int id) {
            return Optional.ofNullable(data.get(id));
        }

        @Override
        public List<Insiden> semua() {
            return new ArrayList<>(data.values());
        }
    }

    private static final class MemoryAnalisRepository implements AnalisRepository {

        @Override
        public Optional<Analis> cariById(int id) {
            return Optional.empty();
        }

        @Override
        public List<Analis> semuaAnalis() {
            return List.of();
        }
    }
}
