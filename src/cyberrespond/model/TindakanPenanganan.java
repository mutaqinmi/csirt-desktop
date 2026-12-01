package cyberrespond.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class TindakanPenanganan {

    private final int id;
    private final JenisTindakan jenis;
    private final String deskripsi;
    private final LocalDateTime waktu;
    private final Analis pelaksana;

    public TindakanPenanganan(JenisTindakan jenis, String deskripsi, Analis pelaksana) {
        this(0, jenis, deskripsi, LocalDateTime.now(), pelaksana);
    }

    public TindakanPenanganan(
            int id, JenisTindakan jenis, String deskripsi, LocalDateTime waktu, Analis pelaksana) {
        if (id < 0) {
            throw new IllegalArgumentException("ID tindakan tidak boleh negatif.");
        }
        this.id = id;
        this.jenis = Objects.requireNonNull(jenis, "Jenis tindakan wajib dipilih.");
        this.deskripsi = wajib(deskripsi, "Deskripsi tindakan wajib diisi.");
        this.waktu = Objects.requireNonNull(waktu, "Waktu tindakan wajib diisi.");
        this.pelaksana = Objects.requireNonNull(pelaksana, "Analis pelaksana wajib diisi.");
    }

    private static String wajib(String nilai, String pesan) {
        Objects.requireNonNull(nilai, pesan);
        String hasil = nilai.trim();
        if (hasil.isEmpty()) {
            throw new IllegalArgumentException(pesan);
        }
        return hasil;
    }

    public String ringkas() {
        return jenis + ": " + deskripsi;
    }

    public int getId() {
        return id;
    }

    public JenisTindakan getJenis() {
        return jenis;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public Analis getPelaksana() {
        return pelaksana;
    }
}
