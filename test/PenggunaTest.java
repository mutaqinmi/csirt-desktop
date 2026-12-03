import cyberrespond.model.Aksi;
import cyberrespond.model.MenuUtama;
import cyberrespond.model.Pelapor;
import cyberrespond.model.PetugasSOC;
import cyberrespond.model.PeranPengguna;
import cyberrespond.model.Pengguna;
import java.util.List;

public class PenggunaTest {

    private static int checks;

    public static void main(String[] args) {
        testHakAksiPeran();
        testMenuPeran();
        testIdentitasTurunan();
        testValidasiPengguna();
        System.out.println("Lulus: " + checks + " pemeriksaan pengguna.");
    }

    private static void testHakAksiPeran() {
        Pengguna pelapor = new Pelapor(1, " Pelapor Uji ", "IT");
        Pengguna petugas = new PetugasSOC(2, " Petugas Uji ");
        check(pelapor.boleh(Aksi.BUAT_LAPORAN), "Pelapor dapat membuat laporan");
        check(pelapor.boleh(Aksi.KONFIRMASI), "Pelapor dapat mengonfirmasi penyelesaian");
        check(!pelapor.boleh(Aksi.TUGASKAN), "Pelapor tidak dapat menugaskan insiden");
        check(!pelapor.boleh(null), "Aksi kosong tidak diizinkan untuk pelapor");
        check(petugas.boleh(Aksi.MINTA_INFO), "Petugas SOC dapat meminta informasi");
        check(petugas.boleh(Aksi.EKSPOR), "Petugas SOC dapat mengekspor laporan");
        check(!petugas.boleh(Aksi.BALAS_INFO), "Petugas SOC tidak membalas sebagai pelapor");
        check(!petugas.boleh(null), "Aksi kosong tidak diizinkan untuk petugas");
        check(pelapor.getPeran() == PeranPengguna.PELAPOR, "Peran pelapor dikenali");
        check(petugas.getPeran() == PeranPengguna.PETUGAS_SOC, "Peran petugas dikenali");
    }

    private static void testMenuPeran() {
        check(new Pelapor(1, "Pelapor", "").menuTersedia().equals(List.of(
                MenuUtama.BUAT_LAPORAN, MenuUtama.LAPORAN_SAYA, MenuUtama.NOTIFIKASI)),
                "Menu pelapor sesuai perannya");
        check(new PetugasSOC(2, "Petugas").menuTersedia().equals(List.of(
                MenuUtama.ANTREAN, MenuUtama.TIM_ANALIS, MenuUtama.NOTIFIKASI)),
                "Menu Petugas SOC sesuai perannya");
    }

    private static void testIdentitasTurunan() {
        Pelapor pelapor = new Pelapor(3, " Nama Pelapor ", " Unit IT ");
        check(pelapor.getId() == 3, "Getter ID lama tetap tersedia");
        check(pelapor.getNama().equals("Nama Pelapor"), "Getter nama lama tetap tersedia");
        check(pelapor.getDepartemen().equals("Unit IT"), "Departemen tetap dinormalisasi");
        check(new PetugasSOC(4, " Nama Petugas ").getNama().equals("Nama Petugas"),
                "Nama Petugas SOC dinormalisasi");
    }

    private static void testValidasiPengguna() {
        expect(IllegalArgumentException.class, () -> new Pelapor(-1, "Nama", ""));
        expect(IllegalArgumentException.class, () -> new Pelapor(1, " ", ""));
        expect(IllegalArgumentException.class, () -> new PetugasSOC(1, ""));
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
