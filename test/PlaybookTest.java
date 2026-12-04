import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.LangkahPlaybook;
import cyberrespond.model.Pelapor;
import cyberrespond.model.Playbook;
import cyberrespond.model.PlaybookDDoS;
import cyberrespond.model.PlaybookKebocoranData;
import cyberrespond.model.PlaybookMalware;
import cyberrespond.model.PlaybookPhishing;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import java.util.List;

public class PlaybookTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testPlaybookKategoriDanLangkah();
        testProgresTurunanDariTindakan();
        testValidasiLangkah();
        System.out.println("Lulus: " + checks + " pemeriksaan playbook.");
    }

    private static void testPlaybookKategoriDanLangkah() throws Exception {
        Insiden malware = malware();
        Insiden phishing = phishing();
        Insiden ddos = ddos();
        Insiden kebocoran = kebocoran();

        periksaPlaybook(malware.getPlaybook(), PlaybookMalware.class,
                new JenisTindakan[]{JenisTindakan.ISOLASI_PERANGKAT,
                    JenisTindakan.ANALISIS_FORENSIK, JenisTindakan.PULIHKAN_BACKUP,
                    JenisTindakan.NOTIFIKASI_PENGGUNA},
                new boolean[]{true, true, true, false});
        periksaPlaybook(phishing.getPlaybook(), PlaybookPhishing.class,
                new JenisTindakan[]{JenisTindakan.RESET_KREDENSIAL,
                    JenisTindakan.NOTIFIKASI_PENGGUNA, JenisTindakan.BLOKIR_IP},
                new boolean[]{true, true, false});
        periksaPlaybook(ddos.getPlaybook(), PlaybookDDoS.class,
                new JenisTindakan[]{JenisTindakan.AKTIFKAN_RATE_LIMIT,
                    JenisTindakan.BLOKIR_IP, JenisTindakan.PATCH_SISTEM},
                new boolean[]{true, true, true});
        periksaPlaybook(kebocoran.getPlaybook(), PlaybookKebocoranData.class,
                new JenisTindakan[]{JenisTindakan.RESET_KREDENSIAL,
                    JenisTindakan.ANALISIS_FORENSIK, JenisTindakan.NOTIFIKASI_PENGGUNA},
                new boolean[]{true, true, true});
        check(malware.rekomendasiTindakan().contains(JenisTindakan.ISOLASI_PERANGKAT),
                "Rekomendasi tindakan lama tetap tersedia");
    }

    private static void testProgresTurunanDariTindakan() throws Exception {
        Insiden insiden = malware();
        Playbook playbook = insiden.getPlaybook();
        check(playbook.hitungSelesai(insiden) == 0, "Progres awal kosong");
        check(playbook.persenProgres(insiden) == 0, "Progres awal 0 persen");
        check(playbook.langkahBelumSelesai(insiden).size() == 4,
                "Semua langkah awalnya belum selesai");

        AnalisJunior analis = new AnalisJunior(1, "Analis");
        insiden.triase();
        insiden.tugaskan(analis);
        insiden.ubahStatus(StatusInsiden.DALAM_PENANGANAN, analis.getNama(), "Mulai");
        insiden.tambahTindakan(new TindakanPenanganan(
                JenisTindakan.ISOLASI_PERANGKAT, "Perangkat diisolasi", analis));

        check(playbook.hitungSelesai(insiden) == 1, "Tindakan yang cocok menandai satu langkah");
        check(playbook.persenProgres(insiden) == 25, "Satu dari empat langkah adalah 25 persen");
        check(playbook.langkahBelumSelesai(insiden).size() == 3,
                "Langkah yang belum dicatat tersisa tiga");
        expect(UnsupportedOperationException.class,
                () -> playbook.langkahBelumSelesai(insiden).clear());
    }

    private static void testValidasiLangkah() {
        expect(IllegalArgumentException.class,
                () -> new LangkahPlaybook(0, JenisTindakan.BLOKIR_IP, "Blokir IP", true));
        expect(IllegalArgumentException.class,
                () -> new LangkahPlaybook(1, JenisTindakan.BLOKIR_IP, " ", true));
    }

    private static void periksaPlaybook(
            Playbook playbook,
            Class<? extends Playbook> tipe,
            JenisTindakan[] jenis,
            boolean[] wajib) {
        check(tipe.isInstance(playbook), "Jenis playbook cocok dengan kategori insiden");
        List<LangkahPlaybook> langkah = playbook.getLangkah();
        check(langkah.size() == jenis.length && wajib.length == jenis.length,
                "Jumlah langkah playbook sesuai");
        for (int i = 0; i < jenis.length; i++) {
            check(langkah.get(i).urutan() == i + 1, "Urutan langkah playbook berurutan");
            check(langkah.get(i).jenis() == jenis[i], "Jenis tindakan dan urutan sesuai spesifikasi");
            check(langkah.get(i).wajib() == wajib[i], "Penanda wajib sesuai spesifikasi");
        }
        expect(UnsupportedOperationException.class,
                () -> langkah.add(langkah.get(0)));
    }

    private static Insiden malware() throws InsidenTidakValidException {
        return new InsidenMalware(1, "Malware", "Terinfeksi", 1, 1, pelapor(), 1, false);
    }

    private static Insiden phishing() throws InsidenTidakValidException {
        return new InsidenPhishing(
                2, "Phishing", "Email mencurigakan", 1, 1, pelapor(), "a@example.test", false);
    }

    private static Insiden ddos() throws InsidenTidakValidException {
        return new InsidenDDoS(3, "DDoS", "Trafik tinggi", 1, 1, pelapor(), 100, 10);
    }

    private static Insiden kebocoran() throws InsidenTidakValidException {
        return new InsidenKebocoranData(4, "Kebocoran", "Data bocor", 1, 1, pelapor(), 10, false);
    }

    private static Pelapor pelapor() {
        return new Pelapor(1, "Pelapor", "IT");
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
