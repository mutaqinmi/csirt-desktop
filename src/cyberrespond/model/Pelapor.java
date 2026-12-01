package cyberrespond.model;

import java.util.Objects;

public class Pelapor {

    private final int id;
    private final String nama;
    private final String departemen;

    public Pelapor(int id, String nama, String departemen) {
        if (id < 0) {
            throw new IllegalArgumentException("ID pelapor tidak boleh negatif.");
        }
        this.id = id;
        this.nama = wajib(nama, "Nama pelapor wajib diisi.");
        this.departemen = departemen == null ? "" : departemen.trim();
    }

    private static String wajib(String nilai, String pesan) {
        Objects.requireNonNull(nilai, pesan);
        String hasil = nilai.trim();
        if (hasil.isEmpty()) {
            throw new IllegalArgumentException(pesan);
        }
        return hasil;
    }

    public int getId() {
        return id;
    }

    public String getNama() {
        return nama;
    }

    public String getDepartemen() {
        return departemen;
    }
}
