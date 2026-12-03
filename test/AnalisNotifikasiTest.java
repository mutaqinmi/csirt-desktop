import cyberrespond.model.Analis;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.PeranPengguna;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class AnalisNotifikasiTest {

    private static int checks;

    public static void main(String[] args) {
        testSpesialisasiAnalis();
        testNotifikasiBaruDanPemulihan();
        testValidasiNotifikasi();
        System.out.println("Lulus: " + checks + " pemeriksaan analis dan notifikasi.");
    }

    private static void testSpesialisasiAnalis() {
        AnalisJunior juniorLama = new AnalisJunior(1, "Junior Lama");
        AnalisSenior seniorLama = new AnalisSenior(2, "Senior Lama");
        AnalisJunior junior = new AnalisJunior(
                3, "Junior", Set.of(KategoriAncaman.PHISHING, KategoriAncaman.DDOS));
        AnalisSenior senior = new AnalisSenior(
                4, "Senior", Set.of(KategoriAncaman.MALWARE));

        check(juniorLama.getSpesialisasi().isEmpty(),
                "Konstruktor lama menginisialisasi spesialisasi kosong");
        check(seniorLama.getSpesialisasi().isEmpty(),
                "Konstruktor lama analis senior tetap tersedia");
        check(junior.menguasai(KategoriAncaman.PHISHING),
                "Spesialisasi analis junior dapat diperiksa");
        check(junior.menguasai(KategoriAncaman.DDOS),
                "Analis dapat memiliki lebih dari satu spesialisasi");
        check(!junior.menguasai(KategoriAncaman.MALWARE),
                "Kategori di luar spesialisasi tidak dikuasai");
        check(!junior.menguasai(null), "Kategori kosong tidak dikuasai");
        check(senior.menguasai(KategoriAncaman.MALWARE),
                "Overload analis senior menyimpan spesialisasi");
        expect(UnsupportedOperationException.class,
                () -> junior.getSpesialisasi().add(KategoriAncaman.MALWARE));
        Set<KategoriAncaman> spesialisasiTidakValid = new HashSet<>();
        spesialisasiTidakValid.add(null);
        expect(NullPointerException.class,
                () -> new AnalisJunior(5, "Tidak valid", spesialisasiTidakValid));
    }

    private static void testNotifikasiBaruDanPemulihan() {
        Notifikasi baru = new Notifikasi(10, PeranPengguna.PELAPOR, " Pelapor ", " Pesan ");
        check(baru.getId() == 0, "Notifikasi baru memakai ID awal sebelum disimpan");
        check(baru.getIdInsiden() == 10, "ID insiden tersimpan");
        check(baru.getNamaPenerima().equals("Pelapor"), "Nama penerima dinormalisasi");
        check(baru.getPesan().equals("Pesan"), "Pesan notifikasi dinormalisasi");
        check(!baru.isDibaca(), "Notifikasi baru belum dibaca");
        check(baru.getWaktu() != null, "Notifikasi baru memiliki waktu");
        baru.tandaiDibaca();
        check(baru.isDibaca(), "Notifikasi dapat ditandai dibaca");

        LocalDateTime waktu = LocalDateTime.of(2026, 12, 3, 10, 0);
        Notifikasi pulih = new Notifikasi(
                7, 11, PeranPengguna.PETUGAS_SOC, null, "Balasan masuk", waktu, true);
        check(pulih.getId() == 7, "ID database dipulihkan");
        check(pulih.getPeranTujuan() == PeranPengguna.PETUGAS_SOC,
                "Peran tujuan dipulihkan");
        check(pulih.getNamaPenerima() == null, "Penerima SOC tidak memakai nama");
        check(pulih.getWaktu().equals(waktu), "Waktu database dipulihkan");
        check(pulih.isDibaca(), "Status baca database dipulihkan");
    }

    private static void testValidasiNotifikasi() {
        expect(IllegalArgumentException.class,
                () -> new Notifikasi(-1, PeranPengguna.PELAPOR, "Nama", "Pesan"));
        expect(IllegalArgumentException.class,
                () -> new Notifikasi(1, PeranPengguna.PELAPOR, " ", "Pesan"));
        expect(IllegalArgumentException.class,
                () -> new Notifikasi(1, PeranPengguna.PETUGAS_SOC, "SOC", "Pesan"));
        expect(NullPointerException.class,
                () -> new Notifikasi(1, null, null, "Pesan"));
        expect(IllegalArgumentException.class,
                () -> new Notifikasi(1, PeranPengguna.PELAPOR, "Nama", " "));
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
