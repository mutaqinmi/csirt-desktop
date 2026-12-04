package cyberrespond.service;

import cyberrespond.model.Insiden;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.PeranPengguna;
import cyberrespond.model.KategoriAncaman;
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
                    catatUntukSoc(insiden, "Laporan baru masuk");
                }
            }
            case DITUGASKAN -> catatUntukPelapor(insiden, "Insiden ditugaskan");
            case MENUNGGU_INFO -> catatUntukPelapor(insiden, "SOC meminta informasi");
            case DIESKALASI -> catatUntukPelapor(insiden, "Insiden dieskalasi");
            case SELESAI -> catatUntukPelapor(insiden, "Insiden selesai, menunggu konfirmasi");
            case DALAM_PENANGANAN -> {
                if (lama == StatusInsiden.DITUGASKAN) {
                    catatUntukPelapor(insiden, "Penanganan dimulai");
                } else if (lama == StatusInsiden.MENUNGGU_INFO) {
                    catatUntukSoc(insiden, "Pelapor membalas informasi");
                }
            }
            case DITUTUP -> catatUntukSoc(insiden, "Pelapor menyetujui penyelesaian");
            case DIBUKA_KEMBALI -> catatUntukSoc(insiden, "Pelapor menolak penyelesaian");
            case BARU -> {
            }
        }
    }

    private void catatUntukPelapor(Insiden insiden, String judul) {
        notifikasiRepository.simpan(new Notifikasi(
                insiden.getId(),
                PeranPengguna.PELAPOR,
                insiden.getPelapor().getNama(),
                pesanNotifikasi(insiden, judul)));
    }

    private void catatUntukSoc(Insiden insiden, String judul) {
        notifikasiRepository.simpan(new Notifikasi(
                insiden.getId(), PeranPengguna.PETUGAS_SOC, null,
                pesanNotifikasi(insiden, judul)));
    }

    private static String pesanNotifikasi(Insiden insiden, String judul) {
        return judul + "\n#" + insiden.getId()
                + " · " + insiden.getJudul()
                + " · " + labelKategori(insiden.getKategori())
                + " · " + insiden.getTingkatRisiko().name()
                + " · " + insiden.getStatus().name();
    }

    private static String labelKategori(KategoriAncaman kategori) {
        return switch (kategori) {
            case MALWARE -> "Malware";
            case PHISHING -> "Phishing";
            case DDOS -> "DDoS";
            case KEBOCORAN_DATA -> "Kebocoran data";
        };
    }
}
