package cyberrespond.service;

import cyberrespond.exception.EksporGagalException;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.RiwayatPenanganan;
import cyberrespond.model.TindakanPenanganan;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public class EksportTeks implements EksportLaporan {

    @Override
    public void ekspor(List<Insiden> data, Path tujuan) throws EksporGagalException {
        Objects.requireNonNull(data, "Data insiden wajib diisi.");
        Objects.requireNonNull(tujuan, "Tujuan ekspor wajib diisi.");
        if (data.size() != 1) {
            throw new IllegalArgumentException("Ekspor teks harus berisi tepat satu insiden.");
        }
        Insiden insiden = Objects.requireNonNull(data.get(0), "Insiden wajib diisi.");

        try (BufferedWriter writer = Files.newBufferedWriter(tujuan, StandardCharsets.UTF_8)) {
            tulisRingkasan(writer, insiden);
        } catch (IOException ex) {
            throw new EksporGagalException("Gagal mengekspor ringkasan insiden ke TXT.", ex);
        }
    }

    @Override
    public String ekstensi() {
        return "txt";
    }

    private static void tulisRingkasan(BufferedWriter writer, Insiden insiden)
            throws IOException {
        baris(writer, "Ringkasan Insiden");
        baris(writer, "ID: " + insiden.getId());
        baris(writer, "Judul: " + insiden.getJudul());
        baris(writer, "Kategori: " + insiden.getKategori());
        baris(writer, "Deskripsi: " + insiden.getDeskripsi());
        baris(writer, "Pelapor: " + insiden.getPelapor().getNama());
        baris(writer, "Waktu lapor: " + insiden.getWaktuLapor());
        baris(writer, "Dampak: " + insiden.getDampak());
        baris(writer, "Kemungkinan: " + insiden.getKemungkinan());
        baris(writer, "Skor risiko: " + insiden.getSkorRisiko());
        baris(writer, "Tingkat risiko: "
                + (insiden.getTingkatRisiko() == null ? "-" : insiden.getTingkatRisiko()));
        baris(writer, "Status: " + insiden.getStatus());
        baris(writer, "Analis: "
                + (insiden.getAnalis() == null ? "-" : insiden.getAnalis().getNama()));

        baris(writer, "");
        baris(writer, "Detail kategori:");
        tulisDetailKategori(writer, insiden);
        baris(writer, "");
        baris(writer, "Tindakan penanganan:");
        if (insiden.getTindakan().isEmpty()) {
            baris(writer, "- Tidak ada tindakan.");
        } else {
            for (TindakanPenanganan tindakan : insiden.getTindakan()) {
                baris(writer, "- " + tindakan.getWaktu() + " | " + tindakan.ringkas()
                        + " | Pelaksana: " + tindakan.getPelaksana().getNama());
            }
        }

        baris(writer, "");
        baris(writer, "Riwayat penanganan:");
        if (insiden.getRiwayat().isEmpty()) {
            baris(writer, "- Tidak ada riwayat.");
        } else {
            for (RiwayatPenanganan riwayat : insiden.getRiwayat()) {
                baris(writer, "- " + riwayat);
            }
        }
        baris(writer, "");
        baris(writer, "Ringkasan penyelesaian: "
                + (insiden.getRingkasanPenyelesaian() == null
                        ? "-" : insiden.getRingkasanPenyelesaian()));
    }

    private static void tulisDetailKategori(BufferedWriter writer, Insiden insiden)
            throws IOException {
        if (insiden instanceof InsidenMalware malware) {
            baris(writer, "- Perangkat terinfeksi: " + malware.getJumlahPerangkatTerinfeksi());
            baris(writer, "- Ransomware: " + malware.isRansomware());
        } else if (insiden instanceof InsidenPhishing phishing) {
            baris(writer, "- Email pengirim: " + phishing.getEmailPengirim());
            baris(writer, "- Kredensial terkirim: " + phishing.isKredensialTerkirim());
        } else if (insiden instanceof InsidenDDoS ddos) {
            baris(writer, "- Trafik puncak (Mbps): " + ddos.getTrafikPuncakMbps());
            baris(writer, "- Durasi (menit): " + ddos.getDurasiMenit());
        } else if (insiden instanceof InsidenKebocoranData kebocoran) {
            baris(writer, "- Jumlah record bocor: " + kebocoran.getJumlahRecordBocor());
            baris(writer, "- Data sensitif: " + kebocoran.isDataSensitif());
        } else {
            throw new IllegalArgumentException("Tipe insiden tidak didukung untuk ekspor teks.");
        }
    }

    private static void baris(BufferedWriter writer, String nilai) throws IOException {
        writer.write(nilai);
        writer.newLine();
    }
}
