package cyberrespond.service;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import java.util.concurrent.atomic.AtomicInteger;

public class InsidenFactory {

    private final AtomicInteger idBerikutnya;

    public InsidenFactory() {
        this(1);
    }

    public InsidenFactory(int idAwal) {
        if (idAwal < 1) {
            throw new IllegalArgumentException("ID awal insiden harus lebih besar dari nol.");
        }
        idBerikutnya = new AtomicInteger(idAwal);
    }

    public Insiden buat(FormLaporan form, Pelapor pelapor)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        validasi(form, pelapor);
        int id = idBerikutnya.getAndIncrement();
        if (id < 1) {
            throw new InsidenTidakValidException("Nomor ID insiden sudah melewati batas.");
        }

        Insiden insiden = buatBaru(id, form, pelapor);
        insiden.triase();
        return insiden;
    }

    public Insiden buatUntukPemulihan(int id, FormLaporan form, Pelapor pelapor)
            throws InsidenTidakValidException {
        if (id < 1) {
            throw new InsidenTidakValidException("ID insiden tersimpan harus lebih besar dari nol.");
        }
        validasi(form, pelapor);
        return buatBaru(id, form, pelapor);
    }

    private Insiden buatBaru(int id, FormLaporan form, Pelapor pelapor)
            throws InsidenTidakValidException {
        Insiden insiden = switch (form.getKategori()) {
            case MALWARE -> new InsidenMalware(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    bilangan(form, DetailLaporan.JUMLAH_PERANGKAT_TERINFEKSI),
                    parseBoolean(form, DetailLaporan.RANSOMWARE));
            case PHISHING -> new InsidenPhishing(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    teks(form, DetailLaporan.EMAIL_PENGIRIM),
                    parseBoolean(form, DetailLaporan.KREDENSIAL_TERKIRIM));
            case DDOS -> new InsidenDDoS(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    bilangan(form, DetailLaporan.TRAFIK_PUNCAK_MBPS),
                    bilangan(form, DetailLaporan.DURASI_MENIT));
            case KEBOCORAN_DATA -> new InsidenKebocoranData(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    bilangan(form, DetailLaporan.JUMLAH_RECORD_BOCOR),
                    parseBoolean(form, DetailLaporan.DATA_SENSITIF));
        };
        return insiden;
    }

    private void validasi(FormLaporan form, Pelapor pelapor)
            throws InsidenTidakValidException {
        if (form == null) {
            throw new InsidenTidakValidException("Form laporan wajib diisi.");
        }
        if (pelapor == null) {
            throw new InsidenTidakValidException("Pelapor wajib diisi.");
        }
        if (form.getKategori() == null) {
            throw new InsidenTidakValidException("Kategori ancaman wajib dipilih.");
        }
        wajib(form.getJudul(), "Judul insiden wajib diisi.");
        wajib(form.getDeskripsi(), "Deskripsi insiden wajib diisi.");
        if (form.getDampak() < 1 || form.getDampak() > 5) {
            throw new InsidenTidakValidException("Dampak harus bernilai 1 sampai 5.");
        }
        if (form.getKemungkinan() < 1 || form.getKemungkinan() > 5) {
            throw new InsidenTidakValidException("Kemungkinan harus bernilai 1 sampai 5.");
        }

        switch (form.getKategori()) {
            case MALWARE -> {
                bilangan(form, DetailLaporan.JUMLAH_PERANGKAT_TERINFEKSI);
                parseBoolean(form, DetailLaporan.RANSOMWARE);
            }
            case PHISHING -> {
                teks(form, DetailLaporan.EMAIL_PENGIRIM);
                parseBoolean(form, DetailLaporan.KREDENSIAL_TERKIRIM);
            }
            case DDOS -> {
                bilangan(form, DetailLaporan.TRAFIK_PUNCAK_MBPS);
                bilangan(form, DetailLaporan.DURASI_MENIT);
            }
            case KEBOCORAN_DATA -> {
                bilangan(form, DetailLaporan.JUMLAH_RECORD_BOCOR);
                parseBoolean(form, DetailLaporan.DATA_SENSITIF);
            }
        }
    }

    private static void wajib(String nilai, String pesan) throws InsidenTidakValidException {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException(pesan);
        }
    }

    private static String teks(FormLaporan form, DetailLaporan detail)
            throws InsidenTidakValidException {
        String nilai = form.getDetail().get(detail.getKunci());
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException(detail.getLabel() + " wajib diisi.");
        }
        return nilai.trim();
    }

    private static int bilangan(FormLaporan form, DetailLaporan detail)
            throws InsidenTidakValidException {
        String nilai = form.getDetail().get(detail.getKunci());
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException(detail.getLabel() + " wajib diisi.");
        }
        try {
            int hasil = Integer.parseInt(nilai.trim());
            if (hasil < 0) {
                throw new InsidenTidakValidException(
                        detail.getLabel() + " tidak boleh negatif.");
            }
            return hasil;
        } catch (NumberFormatException ex) {
            throw new InsidenTidakValidException(
                    detail.getLabel()
                    + " harus berupa bilangan bulat (contoh: 3).");
        }
    }

    private static boolean parseBoolean(FormLaporan form, DetailLaporan detail)
            throws InsidenTidakValidException {
        String nilai = form.getDetail().get(detail.getKunci());
        if (nilai == null || (!nilai.equalsIgnoreCase("true") && !nilai.equalsIgnoreCase("false"))) {
            throw new InsidenTidakValidException(
                    detail.getLabel() + " wajib dipilih.");
        }
        return Boolean.parseBoolean(nilai);
    }
}
