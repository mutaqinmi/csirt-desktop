package cyberrespond.model;

import java.util.List;

public class PlaybookPhishing extends Playbook {

    private static final List<LangkahPlaybook> LANGKAH = List.of(
            new LangkahPlaybook(1, JenisTindakan.RESET_KREDENSIAL,
                    "Reset kredensial yang terdampak.", true),
            new LangkahPlaybook(2, JenisTindakan.NOTIFIKASI_PENGGUNA,
                    "Informasikan pengguna mengenai email phishing.", true),
            new LangkahPlaybook(3, JenisTindakan.BLOKIR_IP,
                    "Blokir alamat sumber yang berbahaya.", false));

    @Override
    public String getNama() {
        return "Penanganan Phishing";
    }

    @Override
    public List<LangkahPlaybook> getLangkah() {
        return LANGKAH;
    }
}
