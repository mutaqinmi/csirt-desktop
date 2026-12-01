import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.Pelapor;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import cyberrespond.model.TingkatRisiko;

public class DomainModelTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testTingkatRisikoDariSkor();
        testBonusDanBatasSkor();
        testTransisiStatus();
        testPrioritasAntrean();
        testPenugasanDanKapasitasAnalis();
        testPenyelesaianDanRiwayat();
        testValidasiInsiden();
        System.out.println("Lulus: " + checks + " pemeriksaan model domain.");
    }

    private static void testTingkatRisikoDariSkor() {
        check(TingkatRisiko.dariSkor(0) == TingkatRisiko.RENDAH, "Skor 0 harus RENDAH");
        check(TingkatRisiko.dariSkor(24) == TingkatRisiko.RENDAH, "Skor 24 harus RENDAH");
        check(TingkatRisiko.dariSkor(25) == TingkatRisiko.SEDANG, "Skor 25 harus SEDANG");
        check(TingkatRisiko.dariSkor(49) == TingkatRisiko.SEDANG, "Skor 49 harus SEDANG");
        check(TingkatRisiko.dariSkor(50) == TingkatRisiko.TINGGI, "Skor 50 harus TINGGI");
        check(TingkatRisiko.dariSkor(74) == TingkatRisiko.TINGGI, "Skor 74 harus TINGGI");
        check(TingkatRisiko.dariSkor(75) == TingkatRisiko.KRITIS, "Skor 75 harus KRITIS");
        check(TingkatRisiko.dariSkor(100) == TingkatRisiko.KRITIS, "Skor 100 harus KRITIS");
        check(TingkatRisiko.KRITIS.naik() == TingkatRisiko.KRITIS, "KRITIS tidak boleh melewati batas");
        expect(IllegalArgumentException.class, () -> TingkatRisiko.dariSkor(101));
    }

    private static void testBonusDanBatasSkor() throws Exception {
        Pelapor pelapor = pelapor();
        InsidenMalware contohDokumen = new InsidenMalware(
                1, "Ransomware", "Perangkat terinfeksi", 5, 4, pelapor, 1, true);
        contohDokumen.triase();
        check(contohDokumen.getSkorRisiko() == 95,
                "Contoh ransomware dampak 5 dan kemungkinan 4 harus berskor 95");

        InsidenMalware malware = new InsidenMalware(
                1, "Ransomware", "Perangkat terinfeksi", 5, 4, pelapor, 5, true);
        malware.triase();
        check(malware.getSkorRisiko() == 100,
                "Skor malware 5x4 + dua bonus harus dibatasi menjadi 100");
        check(malware.getTingkatRisiko() == TingkatRisiko.KRITIS,
                "Malware dengan skor maksimum harus KRITIS");

        InsidenPhishing phishing = new InsidenPhishing(
                2, "Email palsu", "Kredensial terkirim", 3, 3,
                pelapor, "soc@example.test", true);
        phishing.triase();
        check(phishing.getSkorRisiko() == 51,
                "Phishing 3x3 dengan kredensial terkirim harus berskor 51");
        check(phishing.getTingkatRisiko() == TingkatRisiko.TINGGI,
                "Skor phishing 51 harus TINGGI");

        InsidenDDoS ddos = new InsidenDDoS(
                4, "DDoS", "Lonjakan trafik", 3, 3, pelapor, 1000, 60);
        ddos.triase();
        check(ddos.getSkorRisiko() == 51, "DDoS harus mendapat bonus durasi dan trafik");

        InsidenKebocoranData kebocoran = new InsidenKebocoranData(
                5, "Kebocoran", "Data sensitif bocor", 2, 2, pelapor, 1000, true);
        kebocoran.triase();
        check(kebocoran.getSkorRisiko() == 46,
                "Kebocoran data harus mendapat bonus data sensitif dan jumlah record");
    }

    private static void testTransisiStatus() throws Exception {
        check(StatusInsiden.BARU.bolehKe(StatusInsiden.DITRIAGE),
                "BARU boleh berubah menjadi DITRIAGE");
        check(!StatusInsiden.BARU.bolehKe(StatusInsiden.SELESAI),
                "BARU tidak boleh langsung menjadi SELESAI");
        check(StatusInsiden.DIESKALASI.bolehKe(StatusInsiden.DITUGASKAN),
                "DIESKALASI boleh ditugaskan ulang");
        check(!StatusInsiden.SELESAI.bolehKe(StatusInsiden.DITUGASKAN),
                "SELESAI merupakan status akhir");

        Insiden insiden = phishing(3, 3, false);
        expect(TransisiStatusTidakValidException.class,
                () -> insiden.ubahStatus(StatusInsiden.SELESAI, "SOC", "Langsung selesai"));
        check(insiden.getStatus() == StatusInsiden.BARU,
                "Status tidak berubah setelah transisi ditolak");
    }

    private static void testPrioritasAntrean() throws Exception {
        Insiden sedang = new InsidenPhishing(
                10, "Sedang", "Laporan sedang", 3, 3, pelapor(), "sender@example.test", false);
        Insiden tinggi = phishing(3, 3, true);
        sedang.triase();
        tinggi.triase();
        check(tinggi.compareTo(sedang) < 0,
                "Insiden dengan risiko lebih tinggi harus lebih dahulu di antrean");
    }

    private static void testPenugasanDanKapasitasAnalis() throws Exception {
        AnalisJunior junior = new AnalisJunior(1, "Junior");
        AnalisSenior senior = new AnalisSenior(2, "Senior");
        Insiden risikoTinggi = phishing(3, 3, true);
        risikoTinggi.triase();
        expect(InsidenTidakValidException.class, () -> risikoTinggi.tugaskan(junior));
        risikoTinggi.tugaskan(senior);
        check(senior.getBebanKerja() == 1, "Tugas harus menambah beban analis");
        check(risikoTinggi.getStatus() == StatusInsiden.DITUGASKAN,
                "Penugasan harus mengubah status insiden");

        Insiden insidenSatu = new InsidenMalware(
                20, "Satu", "Rendah", 1, 1, pelapor(), 1, false);
        Insiden insidenDua = new InsidenMalware(
                21, "Dua", "Rendah", 1, 1, pelapor(), 1, false);
        Insiden insidenTiga = new InsidenMalware(
                22, "Tiga", "Rendah", 1, 1, pelapor(), 1, false);
        insidenSatu.triase();
        insidenDua.triase();
        insidenTiga.triase();
        insidenSatu.tugaskan(junior);
        insidenDua.tugaskan(junior);
        check(!junior.tersedia(), "Junior tidak boleh menerima lebih dari dua tugas aktif");
        expect(InsidenTidakValidException.class, () -> insidenTiga.tugaskan(junior));
    }

    private static void testPenyelesaianDanRiwayat() throws Exception {
        AnalisSenior senior = new AnalisSenior(5, "Senior SOC");
        Insiden insiden = phishing(2, 2, false);
        insiden.triase();
        insiden.tugaskan(senior);
        insiden.ubahStatus(StatusInsiden.DALAM_PENANGANAN, senior.getNama(), "Mulai ditangani");

        expect(InsidenTidakValidException.class,
                () -> insiden.selesaikan("Selesai", senior.getNama()));
        insiden.tambahTindakan(new TindakanPenanganan(
                JenisTindakan.RESET_KREDENSIAL, "Kredensial direset", senior));
        expect(InsidenTidakValidException.class,
                () -> insiden.selesaikan("Selesai", "Petugas lain"));
        insiden.selesaikan("Akun dipulihkan", senior.getNama());

        check(insiden.getStatus() == StatusInsiden.SELESAI,
                "Insiden dengan tindakan harus dapat diselesaikan");
        check(insiden.getTindakan().size() == 1, "Tindakan harus tercatat");
        check(insiden.getRiwayat().size() == 5,
                "Riwayat harus mencatat triase, penugasan, tindakan, dan penyelesaian");
        check(senior.getBebanKerja() == 0, "Analis harus dilepas setelah penyelesaian");
        expect(UnsupportedOperationException.class,
                () -> insiden.getRiwayat().add(insiden.getRiwayat().get(0)));
        expect(TransisiStatusTidakValidException.class,
                () -> insiden.ubahStatus(StatusInsiden.DITUGASKAN, "SOC", "Coba ubah"));
    }

    private static void testValidasiInsiden() {
        expect(InsidenTidakValidException.class, () -> new InsidenMalware(
                1, "Judul", "Deskripsi", 6, 1, pelapor(), 1, false));
        expect(InsidenTidakValidException.class, () -> new InsidenMalware(
                1, " ", "Deskripsi", 1, 1, pelapor(), 1, false));
    }

    private static Pelapor pelapor() {
        return new Pelapor(1, "Pelapor Uji", "IT");
    }

    private static InsidenPhishing phishing(int dampak, int kemungkinan, boolean kredensial)
            throws InsidenTidakValidException {
        return new InsidenPhishing(
                100 + dampak + kemungkinan, "Phishing", "Email mencurigakan",
                dampak, kemungkinan, pelapor(), "sender@example.test", kredensial);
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
}
