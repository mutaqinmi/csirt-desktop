package cyberrespond.model;

public class AnalisJunior extends Analis {

    public AnalisJunior(int id, String nama) {
        super(id, nama);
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
