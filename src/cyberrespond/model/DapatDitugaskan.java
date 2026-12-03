package cyberrespond.model;

public interface DapatDitugaskan {

    boolean tersedia();

    void terimaTugas(Insiden insiden);

    void lepaskanTugas(Insiden insiden);
}
