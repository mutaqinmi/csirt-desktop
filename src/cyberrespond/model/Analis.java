package cyberrespond.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public abstract class Analis implements DapatDitugaskan {

    private final int id;
    private final String nama;
    private final Set<KategoriAncaman> spesialisasi;
    private final List<Insiden> tugasAktif = new ArrayList<>();

    protected Analis(int id, String nama) {
        this(id, nama, Set.of());
    }

    protected Analis(int id, String nama, Set<KategoriAncaman> spesialisasi) {
        if (id < 0) {
            throw new IllegalArgumentException("ID analis tidak boleh negatif.");
        }
        this.id = id;
        this.nama = Objects.requireNonNull(nama, "Nama analis wajib diisi.").trim();
        if (this.nama.isEmpty()) {
            throw new IllegalArgumentException("Nama analis wajib diisi.");
        }
        this.spesialisasi = Set.copyOf(
                Objects.requireNonNull(spesialisasi, "Spesialisasi wajib diisi."));
    }

    public abstract int kapasitasMaks();

    public abstract boolean bisaMenangani(TingkatRisiko tingkatRisiko);

    public abstract String getLevel();

    @Override
    public boolean tersedia() {
        return tugasAktif.size() < kapasitasMaks();
    }

    @Override
    public void terimaTugas(Insiden insiden) {
        Objects.requireNonNull(insiden, "Insiden wajib diisi.");
        if (!tersedia()) {
            throw new IllegalStateException("Kapasitas analis sudah penuh.");
        }
        if (tugasAktif.contains(insiden)) {
            throw new IllegalStateException("Insiden sudah ditugaskan kepada analis ini.");
        }
        tugasAktif.add(insiden);
    }

    @Override
    public void lepaskanTugas(Insiden insiden) {
        tugasAktif.remove(insiden);
    }

    public int getBebanKerja() {
        return tugasAktif.size();
    }

    public int getId() {
        return id;
    }

    public String getNama() {
        return nama;
    }

    public Set<KategoriAncaman> getSpesialisasi() {
        return spesialisasi;
    }

    public boolean menguasai(KategoriAncaman kategori) {
        return kategori != null && spesialisasi.contains(kategori);
    }

    public List<Insiden> getTugasAktif() {
        return Collections.unmodifiableList(new ArrayList<>(tugasAktif));
    }

    public void pulihkanTugasAktif(List<Insiden> tugas) {
        Objects.requireNonNull(tugas, "Daftar tugas aktif wajib diisi.");
        if (tugas.size() > kapasitasMaks()) {
            throw new IllegalArgumentException("Data tugas melebihi kapasitas analis.");
        }
        for (Insiden insiden : tugas) {
            if (insiden == null || insiden.getAnalis() == null
                    || insiden.getAnalis().getId() != id
                    || (insiden.getStatus() != StatusInsiden.DITUGASKAN
                    && insiden.getStatus() != StatusInsiden.DALAM_PENANGANAN
                    && insiden.getStatus() != StatusInsiden.MENUNGGU_INFO)) {
                throw new IllegalArgumentException("Data tugas aktif analis tidak valid.");
            }
        }
        tugasAktif.clear();
        tugasAktif.addAll(tugas);
    }
}
