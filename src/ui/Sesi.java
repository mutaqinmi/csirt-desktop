package ui;

import cyberrespond.model.Pengguna;
import java.util.Objects;

public class Sesi {

    private Pengguna penggunaAktif;

    public Sesi(Pengguna penggunaAktif) {
        setPenggunaAktif(penggunaAktif);
    }

    public Pengguna getPenggunaAktif() {
        return penggunaAktif;
    }

    public void setPenggunaAktif(Pengguna penggunaAktif) {
        this.penggunaAktif = Objects.requireNonNull(penggunaAktif, "Pengguna aktif wajib diisi.");
    }
}
