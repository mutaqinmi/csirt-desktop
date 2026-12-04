package cyberrespond.model;

import java.util.List;

public class PlaybookDDoS extends Playbook {

    private static final List<LangkahPlaybook> LANGKAH = List.of(
            new LangkahPlaybook(1, JenisTindakan.AKTIFKAN_RATE_LIMIT,
                    "Aktifkan pembatasan laju trafik.", true),
            new LangkahPlaybook(2, JenisTindakan.BLOKIR_IP,
                    "Blokir sumber trafik berbahaya.", true),
            new LangkahPlaybook(3, JenisTindakan.PATCH_SISTEM,
                    "Terapkan patch pada sistem terdampak.", true));

    @Override
    public String getNama() {
        return "Penanganan DDoS";
    }

    @Override
    public List<LangkahPlaybook> getLangkah() {
        return LANGKAH;
    }
}
