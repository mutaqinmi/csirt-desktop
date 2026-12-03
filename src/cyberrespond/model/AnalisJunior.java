package cyberrespond.model;

import java.util.Set;

public class AnalisJunior extends Analis {

    public AnalisJunior(int id, String nama) {
        super(id, nama);
    }

    public AnalisJunior(int id, String nama, Set<KategoriAncaman> spesialisasi) {
        super(id, nama, spesialisasi);
    }

    @Override
    public int kapasitasMaks() {
        return 2;
    }

    @Override
    public boolean bisaMenangani(TingkatRisiko tingkatRisiko) {
        return tingkatRisiko == TingkatRisiko.RENDAH
                || tingkatRisiko == TingkatRisiko.SEDANG;
    }

    @Override
    public String getLevel() {
        return "JUNIOR";
    }
}
