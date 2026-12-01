package cyberrespond.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class RiwayatPenanganan {

    private final LocalDateTime waktu;
    private final String aktor;
    private final StatusInsiden statusLama;
    private final StatusInsiden statusBaru;
    private final String catatan;

    public RiwayatPenanganan(
            String aktor, StatusInsiden statusLama, StatusInsiden statusBaru, String catatan) {
        this(aktor, statusLama, statusBaru, catatan, LocalDateTime.now());
    }

    public RiwayatPenanganan(
            String aktor,
            StatusInsiden statusLama,
            StatusInsiden statusBaru,
            String catatan,
            LocalDateTime waktu) {
        this.aktor = wajib(aktor, "Aktor riwayat wajib diisi.");
        this.statusLama = statusLama;
        this.statusBaru = Objects.requireNonNull(statusBaru, "Status baru wajib diisi.");
        this.catatan = catatan == null ? "" : catatan.trim();
        this.waktu = Objects.requireNonNull(waktu, "Waktu riwayat wajib diisi.");
    }

    private static String wajib(String nilai, String pesan) {
        Objects.requireNonNull(nilai, pesan);
        String hasil = nilai.trim();
        if (hasil.isEmpty()) {
            throw new IllegalArgumentException(pesan);
        }
        return hasil;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public String getAktor() {
        return aktor;
    }

    public StatusInsiden getStatusLama() {
        return statusLama;
    }

    public StatusInsiden getStatusBaru() {
        return statusBaru;
    }

    public String getCatatan() {
        return catatan;
    }

    @Override
    public String toString() {
        String perubahan = statusLama == null
                ? statusBaru.toString()
                : statusLama + " → " + statusBaru;
        return waktu + " | " + aktor + " | " + perubahan
                + (catatan.isEmpty() ? "" : " | " + catatan);
    }
}
