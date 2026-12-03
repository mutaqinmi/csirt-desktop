package cyberrespond.service;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import java.util.List;

public interface StrategiPenugasan {

    String getNama();

    String getDeskripsi();

    Analis pilih(Insiden insiden, List<Analis> kandidat)
            throws AnalisTidakTersediaException;
}
