import cyberrespond.model.AnalisJunior;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.Pelapor;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;

public class StatusInsidenTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testTransisiStatusBaru();
        testMenungguInfoMempertahankanAnalis();
        testPenugasanUlangInsidenDibukaKembali();
        System.out.println("Lulus: " + checks + " pemeriksaan status insiden.");
    }

    private static void testTransisiStatusBaru() {
        check(StatusInsiden.DALAM_PENANGANAN.bolehKe(StatusInsiden.MENUNGGU_INFO),
                "Insiden yang ditangani dapat menunggu informasi");
        check(StatusInsiden.MENUNGGU_INFO.bolehKe(StatusInsiden.DALAM_PENANGANAN),
                "Balasan informasi dapat mengembalikan penanganan");
        check(StatusInsiden.SELESAI.bolehKe(StatusInsiden.DITUTUP),
                "Insiden selesai dapat ditutup");
        check(StatusInsiden.SELESAI.bolehKe(StatusInsiden.DIBUKA_KEMBALI),
                "Insiden selesai dapat dibuka kembali");
        check(StatusInsiden.DIBUKA_KEMBALI.bolehKe(StatusInsiden.DITUGASKAN),
                "Insiden dibuka kembali dapat ditugaskan");
        check(!StatusInsiden.DITUTUP.bolehKe(StatusInsiden.DITUGASKAN),
                "Insiden ditutup tidak dapat berubah lagi");
        check(!StatusInsiden.MENUNGGU_INFO.bolehKe(StatusInsiden.SELESAI),
                "Insiden menunggu informasi hanya dapat kembali ke penanganan");
        check(!StatusInsiden.SELESAI.bolehKe(StatusInsiden.DALAM_PENANGANAN),
                "Insiden selesai harus ditutup atau dibuka kembali");
    }

    private static void testMenungguInfoMempertahankanAnalis() throws Exception {
        Insiden insiden = new InsidenMalware(
                2, "Malware", "Perangkat terinfeksi", 1, 1, new Pelapor(1, "Pelapor", "IT"),
                1, false);
        AnalisJunior analis = new AnalisJunior(2, "Analis");
        insiden.triase();
        insiden.tugaskan(analis);
        insiden.ubahStatus(StatusInsiden.DALAM_PENANGANAN, analis.getNama(), "Mulai");
        insiden.ubahStatus(StatusInsiden.MENUNGGU_INFO, "Petugas SOC", "Informasi diminta");

        check(insiden.getAnalis() == analis, "Analis tetap terpasang saat menunggu informasi");
        check(analis.getBebanKerja() == 1, "Beban analis tetap dihitung saat menunggu informasi");
        insiden.ubahStatus(StatusInsiden.DALAM_PENANGANAN, "Pelapor", "Informasi diberikan");
        check(insiden.getStatus() == StatusInsiden.DALAM_PENANGANAN,
                "Balasan mengembalikan insiden ke status penanganan");
    }

    private static void testPenugasanUlangInsidenDibukaKembali() throws Exception {
        Insiden insiden = new InsidenMalware(
                1, "Malware", "Perangkat terinfeksi", 1, 1, new Pelapor(1, "Pelapor", "IT"),
                1, false);
        AnalisJunior analis = new AnalisJunior(1, "Analis");
        insiden.triase();
        insiden.tugaskan(analis);
        insiden.ubahStatus(StatusInsiden.DALAM_PENANGANAN, analis.getNama(), "Mulai");
        insiden.tambahTindakan(new TindakanPenanganan(
                JenisTindakan.ISOLASI_PERANGKAT, "Perangkat diisolasi", analis));
        insiden.selesaikan("Insiden tertangani", analis.getNama());
        insiden.ubahStatus(StatusInsiden.DIBUKA_KEMBALI, "Pelapor", "Belum selesai");
        insiden.tugaskan(analis);

        check(insiden.getStatus() == StatusInsiden.DITUGASKAN,
                "Insiden dibuka kembali harus dapat ditugaskan ulang");
        check(insiden.getAnalis() == analis, "Analis harus menerima penugasan ulang");
        check(insiden.getRingkasanPenyelesaian() == null,
                "Ringkasan lama harus dihapus ketika penanganan dibuka kembali");
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }
}
