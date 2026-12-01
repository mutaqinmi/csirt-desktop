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
                    bilangan(form, "jumlahPerangkatTerinfeksi"),
                    parseBoolean(form, "ransomware"));
            case PHISHING -> new InsidenPhishing(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    teks(form, "emailPengirim"),
                    parseBoolean(form, "kredensialTerkirim"));
            case DDOS -> new InsidenDDoS(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    bilangan(form, "trafikPuncakMbps"),
                    bilangan(form, "durasiMenit"));
            case KEBOCORAN_DATA -> new InsidenKebocoranData(
                    id,
                    form.getJudul(),
                    form.getDeskripsi(),
                    form.getDampak(),
                    form.getKemungkinan(),
                    pelapor,
                    bilangan(form, "jumlahRecordBocor"),
                    parseBoolean(form, "dataSensitif"));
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
                bilangan(form, "jumlahPerangkatTerinfeksi");
                parseBoolean(form, "ransomware");
            }
            case PHISHING -> {
                teks(form, "emailPengirim");
                parseBoolean(form, "kredensialTerkirim");
            }
            case DDOS -> {
                bilangan(form, "trafikPuncakMbps");
                bilangan(form, "durasiMenit");
            }
            case KEBOCORAN_DATA -> {
                bilangan(form, "jumlahRecordBocor");
                parseBoolean(form, "dataSensitif");
            }
        }
    }

    private static void wajib(String nilai, String pesan) throws InsidenTidakValidException {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException(pesan);
        }
    }

    private static String teks(FormLaporan form, String kunci)
            throws InsidenTidakValidException {
        String nilai = form.getDetail().get(kunci);
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException("Detail laporan wajib diisi: " + kunci + ".");
        }
        return nilai.trim();
    }

    private static int bilangan(FormLaporan form, String kunci)
            throws InsidenTidakValidException {
        String nilai = form.getDetail().get(kunci);
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException("Detail laporan wajib diisi: " + kunci + ".");
        }
        try {
            int hasil = Integer.parseInt(nilai.trim());
            if (hasil < 0) {
                throw new InsidenTidakValidException(
                        "Detail laporan tidak boleh negatif: " + kunci + ".");
            }
            return hasil;
        } catch (NumberFormatException ex) {
            throw new InsidenTidakValidException(
                    "Detail laporan harus berupa bilangan bulat: " + kunci + ".");
        }
    }

    private static boolean parseBoolean(FormLaporan form, String kunci)
            throws InsidenTidakValidException {
        String nilai = form.getDetail().get(kunci);
        if (nilai == null || (!nilai.equalsIgnoreCase("true") && !nilai.equalsIgnoreCase("false"))) {
            throw new InsidenTidakValidException(
                    "Detail laporan harus bernilai true atau false: " + kunci + ".");
        }
        return Boolean.parseBoolean(nilai);
    }
}
