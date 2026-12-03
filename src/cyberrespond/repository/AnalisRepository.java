package cyberrespond.repository;

import cyberrespond.model.Analis;
import java.util.List;
import java.util.Optional;

public interface AnalisRepository {

    Optional<Analis> cariById(int id);

    List<Analis> semuaAnalis();
}
