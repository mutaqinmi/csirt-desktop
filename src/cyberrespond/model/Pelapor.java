package cyberrespond.model;

import java.util.List;

public class Pelapor extends Pengguna {

    private final String departemen;

    public Pelapor(int id, String nama, String departemen) {
        super(id, nama);
        this.departemen = departemen == null ? "" : departemen.trim();
    }

    @Override
    public PeranPengguna getPeran() {
        return PeranPengguna.PELAPOR;
    }

    @Override
    public boolean boleh(Aksi aksi) {
        if (aksi == null) {
            return false;
        }
        return switch (aksi) {
            case BUAT_LAPORAN, LIHAT_LAPORAN_SAYA, BALAS_INFO, KONFIRMASI -> true;
            case TUGASKAN, MULAI_PENANGANAN, CATAT_TINDAKAN, ESKALASI, SELESAIKAN,
                    MINTA_INFO, LIHAT_TIM, UBAH_STRATEGI, EKSPOR -> false;
        };
    }

    @Override
    public List<MenuUtama> menuTersedia() {
        return List.of(MenuUtama.BUAT_LAPORAN, MenuUtama.LAPORAN_SAYA, MenuUtama.NOTIFIKASI);
    }

    public String getDepartemen() {
        return departemen;
    }
}
