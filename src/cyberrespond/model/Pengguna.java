package cyberrespond.model;

import java.util.List;
import java.util.Objects;

public abstract class Pengguna {

    private final int id;
    private final String nama;

    protected Pengguna(int id, String nama) {
        if (id < 0) {
            throw new IllegalArgumentException("ID pengguna tidak boleh negatif.");
        }
        this.id = id;
        this.nama = Objects.requireNonNull(nama, "Nama pengguna wajib diisi.").trim();
        if (this.nama.isEmpty()) {
            throw new IllegalArgumentException("Nama pengguna wajib diisi.");
        }
    }

    public abstract PeranPengguna getPeran();

    public abstract boolean boleh(Aksi aksi);

    public abstract List<MenuUtama> menuTersedia();

    public int getId() {
        return id;
    }

    public String getNama() {
        return nama;
    }
}
