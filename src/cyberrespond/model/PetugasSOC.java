package cyberrespond.model;

import java.util.List;

public class PetugasSOC extends Pengguna {

    public PetugasSOC(int id, String nama) {
        super(id, nama);
    }

    @Override
    public PeranPengguna getPeran() {
        return PeranPengguna.PETUGAS_SOC;
    }

    @Override
    public boolean boleh(Aksi aksi) {
        if (aksi == null) {
            return false;
        }
        return switch (aksi) {
            case TUGASKAN, MULAI_PENANGANAN, CATAT_TINDAKAN, ESKALASI, SELESAIKAN,
                    MINTA_INFO, LIHAT_TIM, UBAH_STRATEGI, EKSPOR -> true;
            case BUAT_LAPORAN, LIHAT_LAPORAN_SAYA, BALAS_INFO, KONFIRMASI -> false;
        };
    }

    @Override
    public List<MenuUtama> menuTersedia() {
        return List.of(MenuUtama.ANTREAN, MenuUtama.TIM_ANALIS, MenuUtama.NOTIFIKASI);
    }
}
