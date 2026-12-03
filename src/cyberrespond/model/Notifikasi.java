package cyberrespond.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Notifikasi {

    private final int id;
    private final int idInsiden;
    private final PeranPengguna peranTujuan;
    private final String namaPenerima;
    private final String pesan;
    private final LocalDateTime waktu;
    private boolean dibaca;

    public Notifikasi(
            int idInsiden, PeranPengguna peranTujuan, String namaPenerima, String pesan) {
        this(0, idInsiden, peranTujuan, namaPenerima, pesan, LocalDateTime.now(), false);
    }

    public Notifikasi(
            int id,
            int idInsiden,
            PeranPengguna peranTujuan,
            String namaPenerima,
            String pesan,
            LocalDateTime waktu,
            boolean dibaca) {
        if (id < 0 || idInsiden < 0) {
            throw new IllegalArgumentException("ID notifikasi dan insiden tidak boleh negatif.");
        }
        this.id = id;
        this.idInsiden = idInsiden;
        this.peranTujuan = Objects.requireNonNull(peranTujuan, "Peran tujuan wajib diisi.");
        if (peranTujuan == PeranPengguna.PELAPOR) {
            this.namaPenerima = wajib(namaPenerima, "Nama penerima notifikasi wajib diisi.");
        } else {
            if (namaPenerima != null) {
                throw new IllegalArgumentException("Notifikasi Petugas SOC tidak memakai nama penerima.");
            }
            this.namaPenerima = null;
        }
        this.pesan = wajib(pesan, "Pesan notifikasi wajib diisi.");
        this.waktu = Objects.requireNonNull(waktu, "Waktu notifikasi wajib diisi.");
        this.dibaca = dibaca;
    }

    private static String wajib(String nilai, String pesan) {
        Objects.requireNonNull(nilai, pesan);
        String hasil = nilai.trim();
        if (hasil.isEmpty()) {
            throw new IllegalArgumentException(pesan);
        }
        return hasil;
    }

    public void tandaiDibaca() {
        dibaca = true;
    }

    public int getId() {
        return id;
    }

    public int getIdInsiden() {
        return idInsiden;
    }

    public PeranPengguna getPeranTujuan() {
        return peranTujuan;
    }

    public String getNamaPenerima() {
        return namaPenerima;
    }

    public String getPesan() {
        return pesan;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public boolean isDibaca() {
        return dibaca;
    }
}
