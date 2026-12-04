package cyberrespond.model;

import java.util.List;

public class PlaybookKebocoranData extends Playbook {

    private static final List<LangkahPlaybook> LANGKAH = List.of(
            new LangkahPlaybook(1, JenisTindakan.RESET_KREDENSIAL,
                    "Reset kredensial yang mungkin terdampak.", true),
            new LangkahPlaybook(2, JenisTindakan.ANALISIS_FORENSIK,
                    "Analisis cakupan dan sumber kebocoran.", true),
            new LangkahPlaybook(3, JenisTindakan.NOTIFIKASI_PENGGUNA,
                    "Beri tahu pengguna yang terdampak.", true));

    @Override
    public String getNama() {
        return "Penanganan Kebocoran Data";
    }

    @Override
    public List<LangkahPlaybook> getLangkah() {
        return LANGKAH;
    }
}
