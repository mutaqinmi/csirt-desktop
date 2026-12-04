package cyberrespond.model;

import java.util.Set;

public class AnalisSenior extends Analis {

    public AnalisSenior(int id, String nama) {
        super(id, nama);
    }

    public AnalisSenior(int id, String nama, Set<KategoriAncaman> spesialisasi) {
        super(id, nama, spesialisasi);
    }

    @Override
    public int kapasitasMaks() {
        return 4;
    }

    @Override
    public boolean bisaMenangani(TingkatRisiko tingkatRisiko) {
        return tingkatRisiko != null;
    }

    @Override
    public String getLevel() {
        return "SENIOR";
    }
}
