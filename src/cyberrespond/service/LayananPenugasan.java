package cyberrespond.service;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import java.util.List;
import java.util.Objects;

public class LayananPenugasan {

    private StrategiPenugasan strategi = new BebanTerendah();

    public Analis pilihAnalis(Insiden insiden, List<Analis> kandidat)
            throws AnalisTidakTersediaException {
        return strategi.pilih(insiden, kandidat);
    }

    public void setStrategi(StrategiPenugasan strategi) {
        this.strategi = Objects.requireNonNull(strategi, "Strategi penugasan wajib diisi.");
    }

    public StrategiPenugasan getStrategi() {
        return strategi;
    }
}
