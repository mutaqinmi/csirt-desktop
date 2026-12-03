package cyberrespond.service;

import java.util.Arrays;

public enum DetailLaporan {
    JUMLAH_PERANGKAT_TERINFEKSI(
            "jumlahPerangkatTerinfeksi", "Jumlah perangkat terinfeksi"),
    RANSOMWARE("ransomware", "Ransomware"),
    EMAIL_PENGIRIM("emailPengirim", "Email pengirim"),
    KREDENSIAL_TERKIRIM("kredensialTerkirim", "Kredensial terkirim"),
    TRAFIK_PUNCAK_MBPS("trafikPuncakMbps", "Trafik puncak (Mbps)"),
    DURASI_MENIT("durasiMenit", "Durasi serangan (menit)"),
    JUMLAH_RECORD_BOCOR("jumlahRecordBocor", "Jumlah record bocor"),
    DATA_SENSITIF("dataSensitif", "Data sensitif");

    private final String kunci;
    private final String label;

    DetailLaporan(String kunci, String label) {
        this.kunci = kunci;
        this.label = label;
    }

    public String getKunci() {
        return kunci;
    }

    public String getLabel() {
        return label;
    }

    public static DetailLaporan dariKunci(String kunci) {
        return Arrays.stream(values())
                .filter(detail -> detail.kunci.equals(kunci))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Kunci detail laporan tidak dikenal."));
    }
}
