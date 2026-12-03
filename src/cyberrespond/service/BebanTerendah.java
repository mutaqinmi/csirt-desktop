package cyberrespond.service;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.TingkatRisiko;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class BebanTerendah implements StrategiPenugasan {

    @Override
    public String getNama() {
        return "Beban Terendah";
    }

    @Override
    public String getDeskripsi() {
        return "Memilih analis yang memenuhi syarat dengan beban terendah.";
    }

    @Override
    public Analis pilih(Insiden insiden, List<Analis> kandidat)
            throws AnalisTidakTersediaException {
        Objects.requireNonNull(insiden, "Insiden wajib diisi.");
        Objects.requireNonNull(kandidat, "Daftar analis wajib diisi.");

        TingkatRisiko risiko = insiden.getTingkatRisiko();
        if (risiko == null) {
            throw new AnalisTidakTersediaException(
                    "Insiden harus melalui triase sebelum analis dapat dipilih.");
        }

        return kandidat.stream()
                .filter(Objects::nonNull)
                .filter(Analis::tersedia)
                .filter(analis -> analis.bisaMenangani(risiko))
                .min(Comparator.comparingInt(Analis::getBebanKerja)
                        .thenComparingInt(analis -> analis.getLevel().equals("JUNIOR") ? 0 : 1)
                        .thenComparingInt(Analis::getId))
                .orElseThrow(() -> new AnalisTidakTersediaException(
                        "Analis tidak tersedia untuk menangani insiden " + insiden.getId() + "."));
    }
}
