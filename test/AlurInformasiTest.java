import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Analis;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.Insiden;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.model.PetugasSOC;
import cyberrespond.model.RiwayatPenanganan;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.repository.AnalisRepository;
import cyberrespond.repository.InsidenRepository;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AlurInformasiTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testMintaDanBalasInformasi();
        testKonfirmasiSetuju();
        testKonfirmasiTolakDanPenugasanUlang();
        System.out.println("Lulus: " + checks + " pemeriksaan alur informasi.");
    }

    private static void testMintaDanBalasInformasi() throws Exception {
        Fixture fixture = buatInsidenDalamPenanganan();
        Insiden insiden = fixture.insiden();
        Analis analis = insiden.getAnalis();

        expect(InsidenTidakValidException.class,
                () -> fixture.manager().mintaInfo(
                        insiden.getId(), " ", new PetugasSOC(8, "Petugas")));
        expect(TransisiStatusTidakValidException.class,
                () -> fixture.manager().balasInfo(insiden.getId(), "Jawaban", fixture.pelapor()));
        check(insiden.getStatus() == StatusInsiden.DALAM_PENANGANAN,
                "Pertanyaan kosong tidak mengubah status");

        expect(InsidenTidakValidException.class,
                () -> fixture.manager().balasInfo(
                        insiden.getId(), "Jawaban", new Pelapor(2, "Orang Lain", "IT")));
        fixture.manager().mintaInfo(
                insiden.getId(), "Kapan mulai terjadi?", new PetugasSOC(8, " Petugas SOC "));

        check(insiden.getStatus() == StatusInsiden.MENUNGGU_INFO,
                "Permintaan informasi mengubah status");
        check(insiden.getAnalis() == analis, "Analis tidak dilepas saat menunggu informasi");
        check(analis.getBebanKerja() == 1, "Beban analis tetap dihitung");
        RiwayatPenanganan pertanyaan = insiden.getRiwayat().get(insiden.getRiwayat().size() - 1);
        check(pertanyaan.getAktor().equals("Petugas SOC"), "Nama petugas dicatat di riwayat");
        check(pertanyaan.getCatatan().equals("Pertanyaan: Kapan mulai terjadi?"),
                "Pertanyaan dicatat di riwayat");

        expect(InsidenTidakValidException.class,
                () -> fixture.manager().balasInfo(insiden.getId(), " ", fixture.pelapor()));
        Fixture belumDimulai = buatInsidenDitugaskan();
        expect(TransisiStatusTidakValidException.class,
                () -> belumDimulai.manager().mintaInfo(
                        belumDimulai.insiden().getId(), "Pertanyaan", new PetugasSOC(8, "Petugas")));
        AnalisSenior analisBaru = new AnalisSenior(2, "Analis Senior");
        InsidenManager setelahMuatUlang = new InsidenManager(
                fixture.insidenRepository(), new MemoryAnalisRepository(List.of(analisBaru)));
        check(analisBaru.getBebanKerja() == 1,
                "Beban analis menunggu informasi dipulihkan setelah dimuat ulang");
        expect(InsidenTidakValidException.class, setelahMuatUlang::tugaskanInsidenBerikutnya);
        setelahMuatUlang.balasInfo(
                insiden.getId(), " Terjadi sejak pagi ", new Pelapor(3, "pelapor asal", "IT"));
        check(insiden.getStatus() == StatusInsiden.DALAM_PENANGANAN,
                "Balasan pelapor pemilik mengembalikan status penanganan");
        check(insiden.getRiwayat().get(insiden.getRiwayat().size() - 1)
                        .getCatatan().equals("Jawaban: Terjadi sejak pagi"),
                "Jawaban dicatat di riwayat");
    }

    private static void testKonfirmasiSetuju() throws Exception {
        Fixture fixture = buatInsidenSelesai();
        Insiden insiden = fixture.insiden();

        expect(InsidenTidakValidException.class,
                () -> fixture.manager().konfirmasi(
                        insiden.getId(), true, null, new Pelapor(9, "Lain", "IT")));
        fixture.manager().konfirmasi(insiden.getId(), true, null, fixture.pelapor());
        check(insiden.getStatus() == StatusInsiden.DITUTUP,
                "Persetujuan menutup insiden");
        check(fixture.insidenRepository().cariById(insiden.getId()).orElseThrow().getStatus()
                        == StatusInsiden.DITUTUP,
                "Status ditutup disimpan");
        expect(TransisiStatusTidakValidException.class,
                () -> fixture.manager().konfirmasi(
                        insiden.getId(), true, null, fixture.pelapor()));
    }

    private static void testKonfirmasiTolakDanPenugasanUlang() throws Exception {
        Fixture fixture = buatInsidenSelesai();
        Insiden insiden = fixture.insiden();
        TingkatRisiko risikoSebelum = insiden.getTingkatRisiko();

        expect(InsidenTidakValidException.class,
                () -> fixture.manager().konfirmasi(
                        insiden.getId(), false, " ", fixture.pelapor()));
        check(insiden.getStatus() == StatusInsiden.SELESAI,
                "Penolakan tanpa alasan tidak mengubah status");
        fixture.manager().konfirmasi(
                insiden.getId(), false, " Tindakan belum cukup ", fixture.pelapor());

        check(insiden.getStatus() == StatusInsiden.DIBUKA_KEMBALI,
                "Penolakan membuka kembali insiden");
        check(insiden.getTingkatRisiko() == risikoSebelum,
                "Tingkat risiko tidak berubah saat insiden dibuka kembali");
        check(insiden.getRiwayat().get(insiden.getRiwayat().size() - 1)
                        .getCatatan().equals("Tindakan belum cukup"),
                "Alasan penolakan disimpan di riwayat");

        InsidenManager setelahMuatUlang = new InsidenManager(
                fixture.insidenRepository(),
                new MemoryAnalisRepository(List.of(new AnalisSenior(2, "Analis Senior Baru"))));
        check(setelahMuatUlang.filterInsiden(StatusInsiden.DIBUKA_KEMBALI, null).size() == 1,
                "Insiden dibuka kembali masuk antrean setelah dimuat ulang");
        Insiden ditugaskanUlang = setelahMuatUlang.tugaskanInsidenBerikutnya();
        check(ditugaskanUlang == insiden, "Insiden dibuka kembali dapat ditugaskan lagi");
        check(insiden.getStatus() == StatusInsiden.DITUGASKAN,
                "Status berubah menjadi ditugaskan");
        check(insiden.getTingkatRisiko() == risikoSebelum,
                "Risiko dipertahankan setelah penugasan ulang");
        check(insiden.getRingkasanPenyelesaian() == null,
                "Ringkasan lama dibersihkan untuk penanganan ulang");
    }

    private static Fixture buatInsidenDalamPenanganan() throws Exception {
        Pelapor pelapor = new Pelapor(1, "Pelapor Asal", "IT");
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        AnalisSenior analis = new AnalisSenior(2, "Analis Senior");
        InsidenManager manager = new InsidenManager(
                insidenRepository, new MemoryAnalisRepository(List.of(analis)));
        Insiden insiden = manager.laporInsiden(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing", "Akun terpapar",
                        3, 3, Map.of(
                                "emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "true")),
                pelapor);
        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), analis);
        return new Fixture(manager, insidenRepository, pelapor, insiden);
    }

    private static Fixture buatInsidenDitugaskan() throws Exception {
        Pelapor pelapor = new Pelapor(1, "Pelapor Asal", "IT");
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        AnalisSenior analis = new AnalisSenior(2, "Analis Senior");
        InsidenManager manager = new InsidenManager(
                insidenRepository, new MemoryAnalisRepository(List.of(analis)));
        Insiden insiden = manager.laporInsiden(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing", "Akun terpapar",
                        3, 3, Map.of(
                                "emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "true")),
                pelapor);
        manager.tugaskanInsidenBerikutnya();
        return new Fixture(manager, insidenRepository, pelapor, insiden);
    }

    private static Fixture buatInsidenSelesai() throws Exception {
        Fixture fixture = buatInsidenDalamPenanganan();
        Analis analis = fixture.insiden().getAnalis();
        fixture.manager().catatTindakan(
                fixture.insiden().getId(),
                JenisTindakan.RESET_KREDENSIAL,
                "Kredensial direset",
                analis);
        fixture.manager().selesaikan(
                fixture.insiden().getId(), "Akun diamankan", analis);
        return fixture;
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

    private record Fixture(
            InsidenManager manager,
            MemoryInsidenRepository insidenRepository,
            Pelapor pelapor,
            Insiden insiden) {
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
