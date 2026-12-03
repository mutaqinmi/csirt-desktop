package cyberrespond.service;

import cyberrespond.exception.EksporGagalException;
import cyberrespond.model.Insiden;
import java.nio.file.Path;
import java.util.List;

public interface EksportLaporan {

    void ekspor(List<Insiden> data, Path tujuan) throws EksporGagalException;

    String ekstensi();
}
