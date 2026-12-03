package cyberrespond.model;

public class AnalisSenior extends Analis {

    public AnalisSenior(int id, String nama) {
        super(id, nama);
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
