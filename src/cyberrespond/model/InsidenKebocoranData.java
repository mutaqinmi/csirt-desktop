package cyberrespond.model;

import cyberrespond.exception.InsidenTidakValidException;
import java.util.List;

public class InsidenKebocoranData extends Insiden {

    private final int jumlahRecordBocor;
    private final boolean dataSensitif;

    public InsidenKebocoranData(
            int id,
            String judul,
            String deskripsi,
            int dampak,
            int kemungkinan,
            Pelapor pelapor,
            int jumlahRecordBocor,
            boolean dataSensitif) throws InsidenTidakValidException {
        super(id, judul, deskripsi, dampak, kemungkinan, pelapor);
        if (jumlahRecordBocor < 0) {
            throw new InsidenTidakValidException("Jumlah record bocor tidak boleh negatif.");
        }
        this.jumlahRecordBocor = jumlahRecordBocor;
        this.dataSensitif = dataSensitif;
    }

    @Override
    public int hitungSkorRisiko() {
        int bonus = (dataSensitif ? 20 : 0)
                + (jumlahRecordBocor >= 1000 ? 10 : 0);
        return batasiSkor(hitungSkorDasar() + bonus);
    }

    @Override
    public KategoriAncaman getKategori() {
        return KategoriAncaman.KEBOCORAN_DATA;
    }

    @Override
    public Playbook getPlaybook() {
        return new PlaybookKebocoranData();
    }

    @Override
    public List<JenisTindakan> rekomendasiTindakan() {
        return List.of(
                JenisTindakan.RESET_KREDENSIAL,
                JenisTindakan.ANALISIS_FORENSIK,
                JenisTindakan.NOTIFIKASI_PENGGUNA);
    }

    public int getJumlahRecordBocor() {
        return jumlahRecordBocor;
    }

    public boolean isDataSensitif() {
        return dataSensitif;
    }
}
