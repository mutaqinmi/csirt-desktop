package cyberrespond.model;

import cyberrespond.exception.InsidenTidakValidException;
import java.util.List;
import java.util.Objects;

public class InsidenPhishing extends Insiden {

    private final String emailPengirim;
    private final boolean kredensialTerkirim;

    public InsidenPhishing(
            int id,
            String judul,
            String deskripsi,
            int dampak,
            int kemungkinan,
            Pelapor pelapor,
            String emailPengirim,
            boolean kredensialTerkirim) throws InsidenTidakValidException {
        super(id, judul, deskripsi, dampak, kemungkinan, pelapor);
        if (emailPengirim == null || emailPengirim.trim().isEmpty()) {
            throw new InsidenTidakValidException("Email pengirim wajib diisi.");
        }
        this.emailPengirim = Objects.requireNonNull(emailPengirim).trim();
        this.kredensialTerkirim = kredensialTerkirim;
    }

    @Override
    public int hitungSkorRisiko() {
        return batasiSkor(hitungSkorDasar() + (kredensialTerkirim ? 15 : 0));
    }

    @Override
    public KategoriAncaman getKategori() {
        return KategoriAncaman.PHISHING;
    }

    @Override
    public Playbook getPlaybook() {
        return new PlaybookPhishing();
    }

    @Override
    public List<JenisTindakan> rekomendasiTindakan() {
        return List.of(
                JenisTindakan.RESET_KREDENSIAL,
                JenisTindakan.NOTIFIKASI_PENGGUNA,
                JenisTindakan.BLOKIR_IP);
    }

    public String getEmailPengirim() {
        return emailPengirim;
    }

    public boolean isKredensialTerkirim() {
        return kredensialTerkirim;
    }
}
