package cyberrespond.repository;

import cyberrespond.model.Insiden;
import java.util.List;
import java.util.Optional;

public interface InsidenRepository {

    void simpan(Insiden insiden);

    Optional<Insiden> cariById(int id);

    List<Insiden> semua();
}
