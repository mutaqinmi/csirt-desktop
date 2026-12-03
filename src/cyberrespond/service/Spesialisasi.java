package cyberrespond.service;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.TingkatRisiko;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Spesialisasi implements StrategiPenugasan {

    @Override
    public String getNama() {
        return "Spesialisasi";
    }

    @Override
    public String getDeskripsi() {
        return "Memilih analis tersedia yang menguasai kategori insiden, lalu beban terendah.";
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

        Optional<Analis> analisSpesialis = kandidat.stream()
                .filter(Objects::nonNull)
                .filter(Analis::tersedia)
                .filter(analis -> analis.bisaMenangani(risiko))
                .filter(analis -> analis.menguasai(insiden.getKategori()))
                .min(Comparator.comparingInt(Analis::getBebanKerja)
                        .thenComparingInt(Analis::getId));
        if (analisSpesialis.isPresent()) {
            return analisSpesialis.get();
        }
        return new BebanTerendah().pilih(insiden, kandidat);
    }
}
