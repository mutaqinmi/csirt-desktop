import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Analis;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.Insiden;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.repository.AnalisRepository;
import cyberrespond.repository.InsidenRepository;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenFactory;
import cyberrespond.service.InsidenManager;
import cyberrespond.service.LayananPenugasan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ServiceLayerTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testFactoryCreatesAndTriagesAllCategories();
        testFactoryRejectsInvalidCategoryDetails();
        testAssignmentRulesAndAvailability();
        testManagerHandlesReportThroughResolution();
        testManagerKeepsQueueWhenNoAnalystIsAvailable();
        testManagerRejectsInvalidTransitionsAndOwners();
        System.out.println("Lulus: " + checks + " pemeriksaan lapisan layanan.");
    }

    private static void testFactoryCreatesAndTriagesAllCategories() throws Exception {
        InsidenFactory factory = new InsidenFactory();
        Pelapor pelapor = pelapor();

        Insiden malware = factory.buat(form(KategoriAncaman.MALWARE,
                Map.of("jumlahPerangkatTerinfeksi", "1", "ransomware", "true")), pelapor);
        Insiden phishing = factory.buat(new FormLaporan(
                KategoriAncaman.PHISHING, "Laporan uji", "Deskripsi insiden", 3, 3,
                Map.of("emailPengirim", "sender@example.test", "kredensialTerkirim", "true")),
                pelapor);
        Insiden ddos = factory.buat(new FormLaporan(
                KategoriAncaman.DDOS, "Laporan uji", "Deskripsi insiden", 3, 3,
                Map.of("trafikPuncakMbps", "1000", "durasiMenit", "60")), pelapor);
        Insiden kebocoran = factory.buat(new FormLaporan(
                KategoriAncaman.KEBOCORAN_DATA, "Laporan uji", "Deskripsi insiden", 2, 2,
                Map.of("jumlahRecordBocor", "1000", "dataSensitif", "true")), pelapor);

        check(malware.getKategori() == KategoriAncaman.MALWARE, "Factory harus membuat malware");
        check(malware.getSkorRisiko() == 95, "Factory harus menghitung skor malware");
        check(phishing.getSkorRisiko() == 51, "Factory harus menghitung skor phishing");
        check(ddos.getSkorRisiko() == 51, "Factory harus menghitung skor DDoS");
        check(kebocoran.getSkorRisiko() == 46, "Factory harus menghitung skor kebocoran");
        check(malware.getStatus() == StatusInsiden.DITRIAGE,
                "Insiden hasil factory harus selesai ditriase");
        check(malware.getId() != phishing.getId(), "Factory harus memberi ID berbeda");
    }

    private static void testFactoryRejectsInvalidCategoryDetails() {
        InsidenFactory factory = new InsidenFactory();
        expect(InsidenTidakValidException.class, () -> factory.buat(
                form(KategoriAncaman.MALWARE, Map.of("ransomware", "maybe")),
                pelapor()));
        expect(InsidenTidakValidException.class, () -> factory.buat(
                new FormLaporan(KategoriAncaman.PHISHING, "Judul", "Deskripsi",
                        3, 3, Map.of("emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "true")),
                null));
        expect(InsidenTidakValidException.class, () -> factory.buat(
                new FormLaporan(KategoriAncaman.DDOS, "", "Deskripsi", 3, 3, Map.of()),
                pelapor()));
    }

    private static void testAssignmentRulesAndAvailability() throws Exception {
        LayananPenugasan layanan = new LayananPenugasan();
        InsidenFactory factory = new InsidenFactory();
        Insiden risikoSedang = factory.buat(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing", "Kredensial",
                        3, 3, Map.of("emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "false")),
                pelapor());
        AnalisJunior junior = new AnalisJunior(1, "Junior");
        AnalisSenior senior = new AnalisSenior(2, "Senior");
        check(layanan.pilihAnalis(risikoSedang, List.of(senior, junior)) == junior,
                "Junior diprioritaskan saat beban analis sama untuk risiko SEDANG");

        Insiden risikoTinggi = factory.buat(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing", "Kredensial terkirim",
                        3, 3, Map.of("emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "true")),
                pelapor());
        check(layanan.pilihAnalis(risikoTinggi, List.of(junior, senior)) == senior,
                "Insiden TINGGI hanya dapat ditangani analis Senior");
        junior.terimaTugas(risikoSedang);
        check(layanan.pilihAnalis(risikoSedang, List.of(junior, senior)) == senior,
                "Analis dengan beban paling ringan dipilih lebih dahulu");

        expect(AnalisTidakTersediaException.class,
                () -> layanan.pilihAnalis(risikoTinggi, List.of(junior)));
    }

    private static void testManagerHandlesReportThroughResolution() throws Exception {
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        AnalisSenior senior = new AnalisSenior(2, "Analis Senior");
        InsidenManager manager = new InsidenManager(
                insidenRepository, new MemoryAnalisRepository(List.of(senior)));

        Insiden insiden = manager.laporInsiden(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing", "Akun terpapar",
                        3, 3, Map.of("emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "true")),
                pelapor());
        check(insiden.getId() == 1, "ID baru dimulai dari ID yang belum terpakai");
        check(insidenRepository.cariById(insiden.getId()).isPresent(),
                "Laporan harus disimpan di repository");

        Insiden ditugaskan = manager.tugaskanInsidenBerikutnya();
        check(ditugaskan == insiden, "Insiden prioritas tertinggi harus ditugaskan");
        check(ditugaskan.getAnalis() == senior, "Insiden TINGGI harus ke analis Senior");
        manager.mulaiPenanganan(insiden.getId(), senior);
        manager.catatTindakan(
                insiden.getId(), JenisTindakan.RESET_KREDENSIAL, "Kredensial direset", senior);
        manager.eskalasi(insiden.getId(), "Perlu tinjauan lebih lanjut", "Petugas SOC");

        check(insiden.getStatus() == StatusInsiden.DIESKALASI,
                "Eskalasi harus mengubah status");
        check(insiden.getTingkatRisiko() == TingkatRisiko.KRITIS,
                "Eskalasi harus menaikkan tingkat risiko");
        check(senior.getBebanKerja() == 0, "Eskalasi harus melepas analis");

        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), senior);
        manager.catatTindakan(
                insiden.getId(), JenisTindakan.ANALISIS_FORENSIK, "Analisis selesai", senior);
        manager.selesaikan(insiden.getId(), "Akun diamankan", senior);

        check(insiden.getStatus() == StatusInsiden.SELESAI,
                "Alur manager harus dapat menuntaskan insiden");
        check(manager.filterInsiden(StatusInsiden.SELESAI, TingkatRisiko.KRITIS).size() == 1,
                "Filter status dan risiko harus menghasilkan insiden yang sesuai");
        check(manager.riwayatInsiden(insiden.getId()).size() == 9,
                "Riwayat harus mencatat semua perubahan status dan tindakan");
        check(senior.getBebanKerja() == 0, "Penyelesaian harus melepas analis");
    }

    private static void testManagerKeepsQueueWhenNoAnalystIsAvailable() throws Exception {
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        InsidenManager manager = new InsidenManager(
                insidenRepository, new MemoryAnalisRepository(List.of()));
        manager.laporInsiden(
                new FormLaporan(KategoriAncaman.MALWARE, "Malware", "Perangkat terinfeksi",
                        1, 1, Map.of("jumlahPerangkatTerinfeksi", "1", "ransomware", "false")),
                pelapor());

        expect(AnalisTidakTersediaException.class, manager::tugaskanInsidenBerikutnya);
        check(manager.filterInsiden(StatusInsiden.DITRIAGE, null).size() == 1,
                "Insiden harus tetap di antrean bila analis tidak tersedia");
    }

    private static void testManagerRejectsInvalidTransitionsAndOwners() throws Exception {
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        AnalisSenior senior = new AnalisSenior(4, "Senior");
        AnalisManagerFixture fixture = buatManagerDenganInsiden(insidenRepository, senior);
        Insiden insiden = fixture.insiden();

        expect(InsidenTidakValidException.class,
                () -> fixture.manager().mulaiPenanganan(insiden.getId(), new AnalisSenior(9, "Lain")));
        expect(TransisiStatusTidakValidException.class,
                () -> fixture.manager().eskalasi(insiden.getId(), "Alasan", "Petugas"));
        check(insiden.getStatus() == StatusInsiden.DITRIAGE,
                "Transisi ilegal tidak boleh mengubah status atau mengeluarkan dari antrean");
        check(fixture.manager().filterInsiden(StatusInsiden.DITRIAGE, null).size() == 1,
                "Insiden tetap ada di antrean setelah transisi ilegal");
    }

    private static AnalisManagerFixture buatManagerDenganInsiden(
            MemoryInsidenRepository repository, Analis analis) throws Exception {
        InsidenManager manager = new InsidenManager(
                repository, new MemoryAnalisRepository(List.of(analis)));
        Insiden insiden = manager.laporInsiden(
                new FormLaporan(KategoriAncaman.MALWARE, "Malware", "Perangkat terinfeksi",
                        1, 1, Map.of("jumlahPerangkatTerinfeksi", "1", "ransomware", "false")),
                pelapor());
        return new AnalisManagerFixture(manager, insiden);
    }

    private static FormLaporan form(KategoriAncaman kategori, Map<String, String> detail) {
        return new FormLaporan(kategori, "Laporan uji", "Deskripsi insiden", 5, 4, detail);
    }

    private static Pelapor pelapor() {
        return new Pelapor(1, "Pelapor Uji", "IT");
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

    private record AnalisManagerFixture(InsidenManager manager, Insiden insiden) {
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

        private final List<Analis> data;

        private MemoryAnalisRepository(List<Analis> data) {
            this.data = new ArrayList<>(data);
        }

        @Override
        public Optional<Analis> cariById(int id) {
            return data.stream().filter(analis -> analis.getId() == id).findFirst();
        }

        @Override
        public List<Analis> semuaAnalis() {
            return new ArrayList<>(data);
        }
    }
}
