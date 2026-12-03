package cyberrespond.service;

import cyberrespond.model.Insiden;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.PeranPengguna;
import cyberrespond.model.StatusInsiden;
import cyberrespond.repository.NotifikasiRepository;
import java.util.Objects;

public class PencatatNotifikasi implements PengamatInsiden {

    private final NotifikasiRepository notifikasiRepository;

    public PencatatNotifikasi(NotifikasiRepository notifikasiRepository) {
        this.notifikasiRepository = Objects.requireNonNull(
                notifikasiRepository, "NotifikasiRepository wajib diisi.");
    }

    @Override
    public void diperbarui(Insiden insiden, StatusInsiden lama, StatusInsiden baru, String pesan) {
        Objects.requireNonNull(insiden, "Insiden wajib diisi.");
        Objects.requireNonNull(lama, "Status lama wajib diisi.");
        Objects.requireNonNull(baru, "Status baru wajib diisi.");
        Objects.requireNonNull(pesan, "Pesan notifikasi wajib diisi.");

        switch (baru) {
            case DITRIAGE -> {
                if (lama == StatusInsiden.BARU) {
                    catatUntukPelapor(insiden, pesan);
                    catatUntukSoc(insiden, pesan);
                }
            }
            case DITUGASKAN, MENUNGGU_INFO, DIESKALASI, SELESAI, DITUTUP ->
                catatUntukPelapor(insiden, pesan);
            case DALAM_PENANGANAN -> {
                if (lama == StatusInsiden.DITUGASKAN) {
                    catatUntukPelapor(insiden, pesan);
                } else if (lama == StatusInsiden.MENUNGGU_INFO) {
                    catatUntukSoc(insiden, pesan);
                }
            }
            case DIBUKA_KEMBALI -> catatUntukSoc(insiden, pesan);
            case BARU -> {
            }
        }
    }

    private void catatUntukPelapor(Insiden insiden, String pesan) {
        notifikasiRepository.simpan(new Notifikasi(
                insiden.getId(),
                PeranPengguna.PELAPOR,
                insiden.getPelapor().getNama(),
                pesan));
    }

    private void catatUntukSoc(Insiden insiden, String pesan) {
        notifikasiRepository.simpan(new Notifikasi(
                insiden.getId(), PeranPengguna.PETUGAS_SOC, null, pesan));
    }
}
