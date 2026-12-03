package cyberrespond.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public abstract class Playbook {

    public abstract String getNama();

    public abstract List<LangkahPlaybook> getLangkah();

    public int hitungSelesai(Insiden insiden) {
        Objects.requireNonNull(insiden, "Insiden wajib diisi.");
        List<JenisTindakan> tindakanTercatat = insiden.getTindakan().stream()
                .map(TindakanPenanganan::getJenis)
                .toList();
        return (int) getLangkah().stream()
                .filter(langkah -> tindakanTercatat.contains(langkah.jenis()))
                .count();
    }

    public int persenProgres(Insiden insiden) {
        int jumlahLangkah = getLangkah().size();
        if (jumlahLangkah == 0) {
            return 0;
        }
        return hitungSelesai(insiden) * 100 / jumlahLangkah;
    }

    public List<LangkahPlaybook> langkahBelumSelesai(Insiden insiden) {
        Objects.requireNonNull(insiden, "Insiden wajib diisi.");
        List<JenisTindakan> tindakanTercatat = insiden.getTindakan().stream()
                .map(TindakanPenanganan::getJenis)
                .toList();
        List<LangkahPlaybook> belumSelesai = new ArrayList<>();
        for (LangkahPlaybook langkah : getLangkah()) {
            if (!tindakanTercatat.contains(langkah.jenis())) {
                belumSelesai.add(langkah);
            }
        }
        return List.copyOf(belumSelesai);
    }
}
