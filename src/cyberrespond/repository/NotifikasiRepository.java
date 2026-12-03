package cyberrespond.repository;

import cyberrespond.model.Notifikasi;
import cyberrespond.model.PeranPengguna;
import java.util.List;

public interface NotifikasiRepository {

    void simpan(Notifikasi notifikasi);

    List<Notifikasi> untuk(PeranPengguna peran, String nama);

    void tandaiDibaca(int id);

    int jumlahBelumDibaca(PeranPengguna peran, String nama);
}
