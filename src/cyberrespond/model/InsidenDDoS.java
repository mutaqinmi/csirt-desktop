package cyberrespond.model;

import cyberrespond.exception.InsidenTidakValidException;
import java.util.List;

public class InsidenDDoS extends Insiden {

    private final int trafikPuncakMbps;
    private final int durasiMenit;

    public InsidenDDoS(
            int id,
            String judul,
            String deskripsi,
            int dampak,
            int kemungkinan,
            Pelapor pelapor,
            int trafikPuncakMbps,
            int durasiMenit) throws InsidenTidakValidException {
        super(id, judul, deskripsi, dampak, kemungkinan, pelapor);
        if (trafikPuncakMbps < 0 || durasiMenit < 0) {
            throw new InsidenTidakValidException(
                    "Trafik puncak dan durasi tidak boleh negatif.");
        }
        this.trafikPuncakMbps = trafikPuncakMbps;
        this.durasiMenit = durasiMenit;
    }

    @Override
    public int hitungSkorRisiko() {
        int bonus = (durasiMenit >= 60 ? 10 : 0)
                + (trafikPuncakMbps >= 1000 ? 5 : 0);
        return batasiSkor(hitungSkorDasar() + bonus);
    }

    @Override
    public KategoriAncaman getKategori() {
        return KategoriAncaman.DDOS;
    }

    @Override
    public Playbook getPlaybook() {
        return new PlaybookDDoS();
    }

    @Override
    public List<JenisTindakan> rekomendasiTindakan() {
        return List.of(
                JenisTindakan.AKTIFKAN_RATE_LIMIT,
                JenisTindakan.BLOKIR_IP,
                JenisTindakan.PATCH_SISTEM);
    }

    public int getTrafikPuncakMbps() {
        return trafikPuncakMbps;
    }

    public int getDurasiMenit() {
        return durasiMenit;
    }
}
