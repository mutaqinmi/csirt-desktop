package cyberrespond.service;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.exception.EksporGagalException;
import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.Pelapor;
import cyberrespond.model.PetugasSOC;
import cyberrespond.model.PeranPengguna;
import cyberrespond.model.RiwayatPenanganan;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.repository.AnalisRepository;
import cyberrespond.repository.InsidenRepository;
import cyberrespond.repository.NotifikasiRepository;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.CopyOnWriteArrayList;

public class InsidenManager {

    private static final List<StrategiPenugasan> STRATEGI_PENUGASAN =
            List.of(new BebanTerendah(), new Spesialisasi());
    private final PriorityQueue<Insiden> antrean = new PriorityQueue<>();
    private final Map<Integer, Insiden> daftarInsiden = new HashMap<>();
    private final InsidenRepository insidenRepository;
    private final AnalisRepository analisRepository;
    private final InsidenFactory factory;
    private final LayananPenugasan layananPenugasan;
    private final CopyOnWriteArrayList<PengamatInsiden> pengamat = new CopyOnWriteArrayList<>();
    private NotifikasiRepository notifikasiRepository;

    public InsidenManager(InsidenRepository insidenRepository, AnalisRepository analisRepository) {
        this.insidenRepository = Objects.requireNonNull(
                insidenRepository, "InsidenRepository wajib diisi.");
        this.analisRepository = Objects.requireNonNull(
                analisRepository, "AnalisRepository wajib diisi.");
        this.layananPenugasan = new LayananPenugasan();

        List<Insiden> tersimpan = Objects.requireNonNull(
                insidenRepository.semua(), "Repository mengembalikan daftar insiden kosong.");
        int idBerikutnya = 1;
        for (Insiden insiden : tersimpan) {
            if (insiden == null) {
                throw new IllegalStateException("Repository berisi insiden kosong.");
            }
            if (daftarInsiden.put(insiden.getId(), insiden) != null) {
                throw new IllegalStateException("Repository berisi ID insiden duplikat.");
            }
            if (insiden.getId() == Integer.MAX_VALUE) {
                throw new IllegalStateException("Tidak tersedia ID baru untuk insiden.");
            }
            idBerikutnya = Math.max(idBerikutnya, insiden.getId() + 1);
            if (masukAntrean(insiden.getStatus())) {
                antrean.add(insiden);
            }
        }
        Map<Integer, Analis> analisTersimpan = new HashMap<>();
        for (Analis analis : Objects.requireNonNull(
                analisRepository.semuaAnalis(),
                "Repository mengembalikan daftar analis kosong.")) {
            if (analis == null || analisTersimpan.put(analis.getId(), analis) != null) {
                throw new IllegalStateException("Repository berisi analis kosong atau ID duplikat.");
            }
        }
        Map<Integer, List<Insiden>> tugasAktif = new HashMap<>();
        for (Insiden insiden : tersimpan) {
            if (insiden.getStatus() == StatusInsiden.DITUGASKAN
                    || insiden.getStatus() == StatusInsiden.DALAM_PENANGANAN
                    || insiden.getStatus() == StatusInsiden.MENUNGGU_INFO) {
                Analis penanggungJawab = insiden.getAnalis();
                if (penanggungJawab == null || !analisTersimpan.containsKey(penanggungJawab.getId())) {
                    throw new IllegalStateException(
                            "Analis penanggung jawab insiden tersimpan tidak ditemukan.");
                }
                tugasAktif.computeIfAbsent(penanggungJawab.getId(), id -> new ArrayList<>())
                        .add(insiden);
            }
        }
        for (Analis analis : analisTersimpan.values()) {
            analis.pulihkanTugasAktif(tugasAktif.getOrDefault(analis.getId(), List.of()));
        }
        this.factory = new InsidenFactory(idBerikutnya);
    }

    public InsidenManager(
            InsidenRepository insidenRepository,
            AnalisRepository analisRepository,
            NotifikasiRepository notifikasiRepository) {
        this(insidenRepository, analisRepository);
        this.notifikasiRepository = Objects.requireNonNull(
                notifikasiRepository, "NotifikasiRepository wajib diisi.");
        tambahPengamat(new PencatatNotifikasi(notifikasiRepository));
    }

    public void setStrategiPenugasan(StrategiPenugasan strategi) {
        layananPenugasan.setStrategi(strategi);
    }

    public StrategiPenugasan getStrategiPenugasan() {
        return layananPenugasan.getStrategi();
    }

    public List<StrategiPenugasan> daftarStrategi() {
        return STRATEGI_PENUGASAN;
    }

    public List<Analis> daftarAnalis() {
        return Objects.requireNonNull(
                analisRepository.semuaAnalis(), "Repository mengembalikan daftar analis kosong.");
    }

    public List<Notifikasi> notifikasiUntuk(PeranPengguna peran, String nama) {
        return ambilNotifikasiRepository().untuk(peran, nama);
    }

    public int jumlahNotifikasiBelumDibaca(PeranPengguna peran, String nama) {
        return ambilNotifikasiRepository().jumlahBelumDibaca(peran, nama);
    }

    public void tandaiNotifikasiDibaca(int id) {
        ambilNotifikasiRepository().tandaiDibaca(id);
    }

    public void tandaiSemuaNotifikasiDibaca(PeranPengguna peran, String nama) {
        NotifikasiRepository repository = ambilNotifikasiRepository();
        for (Notifikasi notifikasi : repository.untuk(peran, nama)) {
            if (!notifikasi.isDibaca()) {
                repository.tandaiDibaca(notifikasi.getId());
            }
        }
    }

    public void eksporCsv(List<Insiden> data, Path tujuan) throws EksporGagalException {
        new EksportCsv().ekspor(data, tujuan);
    }

    public void eksporRingkasan(int idInsiden, Path tujuan)
            throws InsidenTidakValidException, EksporGagalException {
        new EksportTeks().ekspor(List.of(ambilInsiden(idInsiden)), tujuan);
    }

    private NotifikasiRepository ambilNotifikasiRepository() {
        if (notifikasiRepository == null) {
            throw new IllegalStateException("NotifikasiRepository belum dikonfigurasi.");
        }
        return notifikasiRepository;
    }

    public void tambahPengamat(PengamatInsiden pengamatBaru) {
        pengamat.addIfAbsent(Objects.requireNonNull(
                pengamatBaru, "Pengamat insiden wajib diisi."));
    }

    public void hapusPengamat(PengamatInsiden pengamatDihapus) {
        pengamat.remove(Objects.requireNonNull(pengamatDihapus, "Pengamat insiden wajib diisi."));
    }

    public Insiden laporInsiden(FormLaporan form, Pelapor pelapor)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        Insiden insiden = factory.buat(form, pelapor);
        insidenRepository.simpan(insiden);
        daftarInsiden.put(insiden.getId(), insiden);
        antrean.add(insiden);
        beriTahuPengamat(insiden, StatusInsiden.BARU, insiden.getStatus(),
                "Laporan insiden diterima.");
        return insiden;
    }

    public Insiden tugaskanInsidenBerikutnya()
            throws InsidenTidakValidException,
            AnalisTidakTersediaException,
            TransisiStatusTidakValidException {
        Insiden berikutnya = antrean.peek();
        if (berikutnya == null) {
            throw new InsidenTidakValidException("Antrean insiden sedang kosong.");
        }

        List<Analis> kandidat = Objects.requireNonNull(
                analisRepository.semuaAnalis(), "Repository mengembalikan daftar analis kosong.");
        Analis analis = layananPenugasan.pilihAnalis(berikutnya, kandidat);
        StatusInsiden statusLama = berikutnya.getStatus();
        berikutnya.tugaskan(analis);
        insidenRepository.simpan(berikutnya);
        antrean.remove(berikutnya);
        beriTahuPengamat(berikutnya, statusLama, berikutnya.getStatus(),
                "Insiden ditugaskan kepada " + analis.getNama() + ".");
        return berikutnya;
    }

    public void mulaiPenanganan(int idInsiden, Analis analis)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        Insiden insiden = ambilInsiden(idInsiden);
        periksaPenanggungJawab(insiden, analis);
        StatusInsiden statusLama = insiden.getStatus();
        insiden.ubahStatus(
                StatusInsiden.DALAM_PENANGANAN,
                insiden.getAnalis().getNama(),
                "Penanganan dimulai");
        insidenRepository.simpan(insiden);
        beriTahuPengamat(insiden, statusLama, insiden.getStatus(), "Penanganan insiden dimulai.");
    }

    public void mintaInfo(int idInsiden, String pertanyaan, PetugasSOC petugas)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        if (petugas == null) {
            throw new InsidenTidakValidException("Petugas SOC wajib diisi.");
        }
        if (pertanyaan == null || pertanyaan.trim().isEmpty()) {
            throw new InsidenTidakValidException("Pertanyaan informasi wajib diisi.");
        }

        Insiden insiden = ambilInsiden(idInsiden);
        StatusInsiden statusLama = insiden.getStatus();
        insiden.ubahStatus(
                StatusInsiden.MENUNGGU_INFO,
                petugas.getNama(),
                "Pertanyaan: " + pertanyaan.trim());
        insidenRepository.simpan(insiden);
        beriTahuPengamat(insiden, statusLama, insiden.getStatus(),
                "Informasi tambahan diminta: " + pertanyaan.trim());
    }

    public void balasInfo(int idInsiden, String jawaban, Pelapor pelapor)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        Insiden insiden = ambilInsiden(idInsiden);
        periksaPemilik(insiden, pelapor);
        if (jawaban == null || jawaban.trim().isEmpty()) {
            throw new InsidenTidakValidException("Jawaban informasi wajib diisi.");
        }

        insiden.ubahStatus(
                StatusInsiden.DALAM_PENANGANAN,
                pelapor.getNama(),
                "Jawaban: " + jawaban.trim());
        insidenRepository.simpan(insiden);
        beriTahuPengamat(insiden, StatusInsiden.MENUNGGU_INFO, insiden.getStatus(),
                "Balasan informasi diterima: " + jawaban.trim());
    }

    public void konfirmasi(int idInsiden, boolean setuju, String alasan, Pelapor pelapor)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        Insiden insiden = ambilInsiden(idInsiden);
        periksaPemilik(insiden, pelapor);
        if (insiden.getStatus() != StatusInsiden.SELESAI) {
            throw new TransisiStatusTidakValidException(
                    "Konfirmasi hanya dapat dilakukan pada insiden selesai.");
        }
        if (!setuju && (alasan == null || alasan.trim().isEmpty())) {
            throw new InsidenTidakValidException("Alasan penolakan penyelesaian wajib diisi.");
        }

        StatusInsiden statusBaru = setuju
                ? StatusInsiden.DITUTUP
                : StatusInsiden.DIBUKA_KEMBALI;
        StatusInsiden statusLama = insiden.getStatus();
        String catatan = setuju ? "Penyelesaian dikonfirmasi" : alasan.trim();
        insiden.ubahStatus(statusBaru, pelapor.getNama(), catatan);
        insidenRepository.simpan(insiden);
        if (!setuju) {
            antrean.add(insiden);
        }
        beriTahuPengamat(insiden, statusLama, statusBaru,
                setuju
                        ? "Pelapor mengonfirmasi penyelesaian insiden."
                        : "Pelapor menolak penyelesaian: " + alasan.trim());
    }

    public TindakanPenanganan catatTindakan(
            int idInsiden, JenisTindakan jenis, String deskripsi, Analis analis)
            throws InsidenTidakValidException {
        Insiden insiden = ambilInsiden(idInsiden);
        periksaPenanggungJawab(insiden, analis);
        if (jenis == null) {
            throw new InsidenTidakValidException("Jenis tindakan wajib dipilih.");
        }
        if (deskripsi == null || deskripsi.trim().isEmpty()) {
            throw new InsidenTidakValidException("Deskripsi tindakan wajib diisi.");
        }

        TindakanPenanganan tindakan = new TindakanPenanganan(
                jenis, deskripsi, insiden.getAnalis());
        insiden.tambahTindakan(tindakan);
        insidenRepository.simpan(insiden);
        beriTahuPengamat(insiden, insiden.getStatus(), insiden.getStatus(),
                "Tindakan dicatat: " + tindakan.ringkas());
        return tindakan;
    }

    public void eskalasi(int idInsiden, String alasan, String aktor)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        if (alasan == null || alasan.trim().isEmpty()) {
            throw new InsidenTidakValidException("Alasan eskalasi wajib diisi.");
        }
        if (aktor == null || aktor.trim().isEmpty()) {
            throw new InsidenTidakValidException("Nama petugas yang mengeskalasi wajib diisi.");
        }

        Insiden insiden = ambilInsiden(idInsiden);
        StatusInsiden statusLama = insiden.getStatus();
        insiden.ubahStatus(StatusInsiden.DIESKALASI, aktor, alasan.trim());
        insiden.lepaskanAnalis();
        insiden.naikkanTingkat();
        insidenRepository.simpan(insiden);
        antrean.add(insiden);
        beriTahuPengamat(insiden, statusLama, insiden.getStatus(),
                "Insiden dieskalasi: " + alasan.trim());
    }

    public void selesaikan(int idInsiden, String ringkasan, Analis analis)
            throws InsidenTidakValidException, TransisiStatusTidakValidException {
        Insiden insiden = ambilInsiden(idInsiden);
        periksaPenanggungJawab(insiden, analis);
        StatusInsiden statusLama = insiden.getStatus();
        insiden.selesaikan(ringkasan, insiden.getAnalis().getNama());
        insidenRepository.simpan(insiden);
        beriTahuPengamat(insiden, statusLama, insiden.getStatus(),
                "Insiden selesai dan menunggu konfirmasi pelapor.");
    }

    public List<Insiden> filterInsiden(StatusInsiden status, TingkatRisiko tingkat) {
        return daftarInsiden.values().stream()
                .filter(insiden -> status == null || insiden.getStatus() == status)
                .filter(insiden -> tingkat == null || insiden.getTingkatRisiko() == tingkat)
                .sorted()
                .toList();
    }

    public List<RiwayatPenanganan> riwayatInsiden(int idInsiden)
            throws InsidenTidakValidException {
        return ambilInsiden(idInsiden).getRiwayat();
    }

    private Insiden ambilInsiden(int id) throws InsidenTidakValidException {
        Insiden insiden = daftarInsiden.get(id);
        if (insiden == null) {
            throw new InsidenTidakValidException("Insiden dengan ID " + id + " tidak ditemukan.");
        }
        return insiden;
    }

    private void periksaPenanggungJawab(Insiden insiden, Analis analis)
            throws InsidenTidakValidException {
        if (analis == null || insiden.getAnalis() == null
                || insiden.getAnalis().getId() != analis.getId()) {
            throw new InsidenTidakValidException(
                    "Operasi hanya dapat dilakukan oleh analis penanggung jawab.");
        }
    }

    private void periksaPemilik(Insiden insiden, Pelapor pelapor)
            throws InsidenTidakValidException {
        if (pelapor == null || !insiden.getPelapor().getNama().equalsIgnoreCase(pelapor.getNama())) {
            throw new InsidenTidakValidException(
                    "Operasi hanya dapat dilakukan oleh pelapor pemilik insiden.");
        }
    }

    private void beriTahuPengamat(
            Insiden insiden, StatusInsiden lama, StatusInsiden baru, String pesan) {
        for (PengamatInsiden pengamatInsiden : pengamat) {
            pengamatInsiden.diperbarui(insiden, lama, baru, pesan);
        }
    }

    private static boolean masukAntrean(StatusInsiden status) {
        return status == StatusInsiden.DITRIAGE
                || status == StatusInsiden.DIESKALASI
                || status == StatusInsiden.DIBUKA_KEMBALI;
    }
}
