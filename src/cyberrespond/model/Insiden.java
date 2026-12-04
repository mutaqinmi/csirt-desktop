package cyberrespond.model;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class Insiden implements Comparable<Insiden> {

    private final int id;
    private final String judul;
    private final String deskripsi;
    private LocalDateTime waktuLapor;
    private final int dampak;
    private final int kemungkinan;
    private int skorRisiko;
    private TingkatRisiko tingkatRisiko;
    private StatusInsiden status = StatusInsiden.BARU;
    private String ringkasanPenyelesaian;
    private final Pelapor pelapor;
    private Analis analis;
    private final List<TindakanPenanganan> tindakan = new ArrayList<>();
    private final List<RiwayatPenanganan> riwayat = new ArrayList<>();

    protected Insiden(
            int id,
            String judul,
            String deskripsi,
            int dampak,
            int kemungkinan,
            Pelapor pelapor) throws InsidenTidakValidException {
        this(id, judul, deskripsi, dampak, kemungkinan, pelapor, LocalDateTime.now());
    }

    protected Insiden(
            int id,
            String judul,
            String deskripsi,
            int dampak,
            int kemungkinan,
            Pelapor pelapor,
            LocalDateTime waktuLapor) throws InsidenTidakValidException {
        if (id < 0) {
            throw new InsidenTidakValidException("ID insiden tidak boleh negatif.");
        }
        this.id = id;
        this.judul = wajib(judul, "Judul insiden wajib diisi.");
        this.deskripsi = wajib(deskripsi, "Deskripsi insiden wajib diisi.");
        if (dampak < 1 || dampak > 5) {
            throw new InsidenTidakValidException("Dampak harus bernilai 1 sampai 5.");
        }
        if (kemungkinan < 1 || kemungkinan > 5) {
            throw new InsidenTidakValidException("Kemungkinan harus bernilai 1 sampai 5.");
        }
        this.dampak = dampak;
        this.kemungkinan = kemungkinan;
        if (pelapor == null) {
            throw new InsidenTidakValidException("Pelapor wajib diisi.");
        }
        this.pelapor = pelapor;
        if (waktuLapor == null) {
            throw new InsidenTidakValidException("Waktu laporan wajib diisi.");
        }
        this.waktuLapor = waktuLapor;
    }

    private static String wajib(String nilai, String pesan) throws InsidenTidakValidException {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new InsidenTidakValidException(pesan);
        }
        return nilai.trim();
    }

    public abstract int hitungSkorRisiko();

    public abstract KategoriAncaman getKategori();

    public abstract Playbook getPlaybook();

    public abstract List<JenisTindakan> rekomendasiTindakan();

    protected int hitungSkorDasar() {
        return dampak * kemungkinan * 4;
    }

    protected final int batasiSkor(int skor) {
        return Math.min(100, skor);
    }

    public void triase()
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        if (status != StatusInsiden.BARU) {
            throw new InsidenTidakValidException("Triase hanya dapat dilakukan pada insiden baru.");
        }
        skorRisiko = validasiSkor(hitungSkorRisiko());
        tingkatRisiko = TingkatRisiko.dariSkor(skorRisiko);
        ubahStatus(StatusInsiden.DITRIAGE, "SISTEM", "Triase otomatis");
    }

    private int validasiSkor(int skor) throws InsidenTidakValidException {
        if (skor < 0) {
            throw new InsidenTidakValidException("Skor risiko tidak boleh negatif.");
        }
        return batasiSkor(skor);
    }

    public void ubahStatus(StatusInsiden baru, String aktor, String catatan)
            throws TransisiStatusTidakValidException {
        Objects.requireNonNull(baru, "Status baru wajib diisi.");
        if (!status.bolehKe(baru)) {
            throw new TransisiStatusTidakValidException(
                    "Transisi status tidak valid: " + status + " → " + baru + ".");
        }
        if (aktor == null || aktor.trim().isEmpty()) {
            throw new IllegalArgumentException("Aktor perubahan status wajib diisi.");
        }

        StatusInsiden lama = status;
        status = baru;
        riwayat.add(new RiwayatPenanganan(aktor, lama, baru, catatan));
    }

    public void tugaskan(Analis analis)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        Objects.requireNonNull(analis, "Analis wajib dipilih.");
        if (tingkatRisiko == null) {
            throw new InsidenTidakValidException("Insiden harus melalui triase sebelum ditugaskan.");
        }
        if (status != StatusInsiden.DITRIAGE
                && status != StatusInsiden.DIESKALASI
                && status != StatusInsiden.DIBUKA_KEMBALI) {
            throw new InsidenTidakValidException("Status insiden belum dapat ditugaskan.");
        }
        if (!analis.tersedia()) {
            throw new InsidenTidakValidException("Kapasitas analis sudah penuh.");
        }
        if (!analis.bisaMenangani(tingkatRisiko)) {
            throw new InsidenTidakValidException("Level analis tidak sesuai dengan tingkat risiko.");
        }

        boolean penugasanUlang = status == StatusInsiden.DIBUKA_KEMBALI;
        analis.terimaTugas(this);
        this.analis = analis;
        ubahStatus(StatusInsiden.DITUGASKAN, "SISTEM", "Ditugaskan ke " + analis.getNama());
        if (penugasanUlang) {
            ringkasanPenyelesaian = null;
        }
    }

    public void lepaskanAnalis() {
        if (analis != null) {
            analis.lepaskanTugas(this);
            analis = null;
        }
    }

    public void tambahTindakan(TindakanPenanganan tindakanBaru)
            throws InsidenTidakValidException {
        Objects.requireNonNull(tindakanBaru, "Tindakan wajib diisi.");
        if (status != StatusInsiden.DALAM_PENANGANAN) {
            throw new InsidenTidakValidException(
                    "Tindakan hanya dapat dicatat saat insiden sedang ditangani.");
        }
        if (analis == null || tindakanBaru.getPelaksana() != analis) {
            throw new InsidenTidakValidException(
                    "Tindakan harus dicatat oleh analis penanggung jawab.");
        }
        tindakan.add(tindakanBaru);
        riwayat.add(new RiwayatPenanganan(
                analis.getNama(), status, status, tindakanBaru.ringkas()));
    }

    public void naikkanTingkat() throws InsidenTidakValidException {
        if (tingkatRisiko == null) {
            throw new InsidenTidakValidException("Insiden belum melalui triase.");
        }
        tingkatRisiko = tingkatRisiko.naik();
    }

    public void selesaikan(String ringkasan, String aktor)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        if (tindakan.isEmpty()) {
            throw new InsidenTidakValidException(
                    "Catat minimal satu tindakan sebelum menyelesaikan insiden.");
        }
        if (analis == null || aktor == null || !analis.getNama().equals(aktor.trim())) {
            throw new InsidenTidakValidException(
                    "Insiden hanya dapat diselesaikan oleh analis penanggung jawab.");
        }
        String ringkasanValid = wajib(ringkasan, "Ringkasan penyelesaian wajib diisi.");
        ubahStatus(StatusInsiden.SELESAI, aktor, ringkasanValid);
        ringkasanPenyelesaian = ringkasanValid;
        lepaskanAnalis();
    }

    public void pulihkanKeadaan(
            LocalDateTime waktuLapor,
            int skorRisiko,
            TingkatRisiko tingkatRisiko,
            StatusInsiden status,
            String ringkasanPenyelesaian,
            Analis analis,
            List<TindakanPenanganan> tindakan,
            List<RiwayatPenanganan> riwayat) throws InsidenTidakValidException {
        if (this.status != StatusInsiden.BARU || this.skorRisiko != 0
                || this.tingkatRisiko != null || !this.tindakan.isEmpty() || !this.riwayat.isEmpty()) {
            throw new InsidenTidakValidException("Keadaan insiden hanya dapat dipulihkan satu kali.");
        }
        if (waktuLapor == null || skorRisiko < 0 || skorRisiko > 100 || status == null
                || tindakan == null || riwayat == null) {
            throw new InsidenTidakValidException("Keadaan tersimpan insiden tidak valid.");
        }
        if ((status == StatusInsiden.BARU) != (tingkatRisiko == null)) {
            throw new InsidenTidakValidException("Skor dan tingkat risiko tersimpan tidak konsisten.");
        }
        if (status == StatusInsiden.BARU && (skorRisiko != 0 || !riwayat.isEmpty())) {
            throw new InsidenTidakValidException("Insiden baru tidak boleh memiliki triase atau riwayat.");
        }
        boolean membutuhkanAnalis = status == StatusInsiden.DITUGASKAN
                || status == StatusInsiden.DALAM_PENANGANAN
                || status == StatusInsiden.MENUNGGU_INFO;
        if (membutuhkanAnalis != (analis != null)) {
            throw new InsidenTidakValidException("Analis tersimpan tidak sesuai dengan status insiden.");
        }
        boolean sudahDiselesaikan = status == StatusInsiden.SELESAI
                || status == StatusInsiden.DITUTUP
                || status == StatusInsiden.DIBUKA_KEMBALI;
        if (sudahDiselesaikan
                && (ringkasanPenyelesaian == null || ringkasanPenyelesaian.trim().isEmpty()
                || tindakan.isEmpty())) {
            throw new InsidenTidakValidException(
                    "Insiden selesai harus memiliki ringkasan dan minimal satu tindakan.");
        }
        if (!sudahDiselesaikan && ringkasanPenyelesaian != null) {
            throw new InsidenTidakValidException(
                    "Ringkasan penyelesaian hanya boleh ada pada insiden yang selesai.");
        }

        StatusInsiden statusRiwayat = StatusInsiden.BARU;
        TingkatRisiko risikoRiwayat = status == StatusInsiden.BARU
                ? null
                : TingkatRisiko.dariSkor(skorRisiko);
        for (RiwayatPenanganan entri : riwayat) {
            if (entri == null || entri.getStatusLama() != statusRiwayat) {
                throw new InsidenTidakValidException("Urutan riwayat insiden tidak valid.");
            }
            StatusInsiden statusBaru = entri.getStatusBaru();
            if (statusBaru != statusRiwayat && !statusRiwayat.bolehKe(statusBaru)) {
                throw new InsidenTidakValidException("Riwayat berisi transisi status yang tidak sah.");
            }
            if (statusBaru == StatusInsiden.DIESKALASI) {
                risikoRiwayat = risikoRiwayat.naik();
            }
            statusRiwayat = statusBaru;
        }
        if (statusRiwayat != status) {
            throw new InsidenTidakValidException("Status terakhir tidak cocok dengan riwayat.");
        }
        if (risikoRiwayat != tingkatRisiko) {
            throw new InsidenTidakValidException("Tingkat risiko tersimpan tidak cocok dengan riwayat.");
        }
        for (TindakanPenanganan entri : tindakan) {
            if (entri == null) {
                throw new InsidenTidakValidException("Daftar tindakan tersimpan tidak valid.");
            }
        }

        this.waktuLapor = waktuLapor;
        this.skorRisiko = skorRisiko;
        this.tingkatRisiko = tingkatRisiko;
        this.status = status;
        this.ringkasanPenyelesaian = ringkasanPenyelesaian;
        this.analis = analis;
        this.tindakan.addAll(tindakan);
        this.riwayat.addAll(riwayat);
    }

    @Override
    public int compareTo(Insiden lain) {
        Objects.requireNonNull(lain, "Insiden pembanding wajib diisi.");
        int perbandinganRisiko = Integer.compare(
                nilaiRisiko(lain.tingkatRisiko), nilaiRisiko(tingkatRisiko));
        if (perbandinganRisiko != 0) {
            return perbandinganRisiko;
        }
        int perbandinganSkor = Integer.compare(lain.skorRisiko, skorRisiko);
        if (perbandinganSkor != 0) {
            return perbandinganSkor;
        }
        int perbandinganWaktu = waktuLapor.compareTo(lain.waktuLapor);
        if (perbandinganWaktu != 0) {
            return perbandinganWaktu;
        }
        return Integer.compare(id, lain.id);
    }

    private static int nilaiRisiko(TingkatRisiko tingkat) {
        return tingkat == null ? -1 : tingkat.ordinal();
    }

    public int getId() {
        return id;
    }

    public String getJudul() {
        return judul;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public LocalDateTime getWaktuLapor() {
        return waktuLapor;
    }

    public int getDampak() {
        return dampak;
    }

    public int getKemungkinan() {
        return kemungkinan;
    }

    public StatusInsiden getStatus() {
        return status;
    }

    public TingkatRisiko getTingkatRisiko() {
        return tingkatRisiko;
    }

    public int getSkorRisiko() {
        return skorRisiko;
    }

    public String getRingkasanPenyelesaian() {
        return ringkasanPenyelesaian;
    }

    public Analis getAnalis() {
        return analis;
    }

    public Pelapor getPelapor() {
        return pelapor;
    }

    public List<TindakanPenanganan> getTindakan() {
        return Collections.unmodifiableList(new ArrayList<>(tindakan));
    }

    public List<RiwayatPenanganan> getRiwayat() {
        return Collections.unmodifiableList(new ArrayList<>(riwayat));
    }
}
