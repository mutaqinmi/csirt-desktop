import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Aksi;
import cyberrespond.model.Analis;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.Insiden;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.Pelapor;
import cyberrespond.model.PetugasSOC;
import cyberrespond.model.PeranPengguna;
import cyberrespond.model.StatusInsiden;
import cyberrespond.repository.AnalisRepository;
import cyberrespond.repository.InsidenRepository;
import cyberrespond.repository.NotifikasiRepository;
import cyberrespond.service.EksportCsv;
import cyberrespond.service.EksportTeks;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenManager;
import cyberrespond.service.PencatatNotifikasi;
import cyberrespond.service.Spesialisasi;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class FiturLengkapTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testAlurLengkap();
        System.out.println("Lulus: " + checks + " pemeriksaan fitur lengkap.");
    }

    private static void testAlurLengkap() throws Exception {
        Pelapor pelapor = new Pelapor(1, "Pelapor Fitur", "IT");
        PetugasSOC petugas = new PetugasSOC(2, "Petugas Fitur");
        AnalisSenior analis = new AnalisSenior(
                3, "Analis Phishing", Set.of(KategoriAncaman.PHISHING));
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        MemoryNotifikasiRepository notifikasiRepository = new MemoryNotifikasiRepository();
        InsidenManager manager = new InsidenManager(
                insidenRepository, new MemoryAnalisRepository(List.of(analis)));
        manager.setStrategiPenugasan(new Spesialisasi());
        manager.tambahPengamat(new PencatatNotifikasi(notifikasiRepository));

        check(pelapor.getPeran() == PeranPengguna.PELAPOR
                        && pelapor.boleh(Aksi.BALAS_INFO)
                        && !pelapor.boleh(Aksi.TUGASKAN),
                "Pelapor hanya mendapat aksi perannya");
        check(petugas.getPeran() == PeranPengguna.PETUGAS_SOC
                        && petugas.boleh(Aksi.MINTA_INFO)
                        && !petugas.boleh(Aksi.BALAS_INFO),
                "Petugas SOC hanya mendapat aksi perannya");

        Insiden insiden = manager.laporInsiden(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing, \"uji\"", "Akun terpapar",
                        3, 3, Map.of(
                                "emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "false")),
                pelapor);
        check(insiden.getStatus() == StatusInsiden.DITRIAGE,
                "Laporan masuk ke status triase");
        check(insiden.getPlaybook().persenProgres(insiden) == 0,
                "Progres playbook dimulai dari nol");
        check(notifikasiRepository.semua.size() == 1
                        && notifikasiRepository.semua.get(0).getPeranTujuan()
                        == PeranPengguna.PETUGAS_SOC,
                "Laporan baru hanya memberi notifikasi kepada SOC");
        check(notifikasiRepository.semua.get(0).getPesan().contains(
                        "#" + insiden.getId() + " · " + insiden.getJudul())
                        && notifikasiRepository.semua.get(0).getPesan().contains(
                                insiden.getTingkatRisiko().name())
                        && notifikasiRepository.semua.get(0).getPesan().contains(
                                insiden.getStatus().name()),
                "Notifikasi menyertakan identitas insiden");

        manager.tugaskanInsidenBerikutnya();
        check(insiden.getAnalis() == analis, "Strategi memilih analis spesialis kategori");
        manager.mulaiPenanganan(insiden.getId(), analis);
        manager.mintaInfo(insiden.getId(), "Kapan insiden dimulai?", petugas);
        check(insiden.getStatus() == StatusInsiden.MENUNGGU_INFO
                        && analis.getBebanKerja() == 1,
                "Minta info menahan status dan beban analis tetap aktif");
        manager.balasInfo(insiden.getId(), "Pagi ini", new Pelapor(5, "pelapor fitur", "IT"));
        check(insiden.getStatus() == StatusInsiden.DALAM_PENANGANAN,
                "Balasan pemilik mengembalikan penanganan");

        manager.catatTindakan(insiden.getId(), JenisTindakan.RESET_KREDENSIAL,
                "Kredensial direset", analis);
        check(insiden.getPlaybook().persenProgres(insiden) == 33,
                "Tindakan tercatat menaikkan progres playbook");
        check(insiden.getPlaybook().langkahBelumSelesai(insiden).size() == 2,
                "Playbook menyisakan dua langkah");
        manager.eskalasi(insiden.getId(), "Perlu tinjauan senior", petugas.getNama());
        check(insiden.getStatus() == StatusInsiden.DIESKALASI && analis.getBebanKerja() == 0,
                "Eskalasi melepas analis dan mengantrekan insiden");

        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), analis);
        manager.selesaikan(insiden.getId(), "Pemulihan selesai", analis);
        check(insiden.getStatus() == StatusInsiden.SELESAI,
                "Insiden dapat diselesaikan meski playbook belum lengkap");
        expect(InsidenTidakValidException.class,
                () -> manager.konfirmasi(insiden.getId(), false, " ", pelapor));
        manager.konfirmasi(insiden.getId(), false, "Masih perlu pemeriksaan", pelapor);
        check(insiden.getStatus() == StatusInsiden.DIBUKA_KEMBALI,
                "Penolakan membuka kembali insiden");

        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), analis);
        manager.catatTindakan(insiden.getId(), JenisTindakan.NOTIFIKASI_PENGGUNA,
                "Pengguna diberi tahu", analis);
        manager.selesaikan(insiden.getId(), "Semua langkah selesai", analis);
        manager.konfirmasi(insiden.getId(), true, null, pelapor);
        check(insiden.getStatus() == StatusInsiden.DITUTUP,
                "Konfirmasi pelapor menutup insiden");
        check(analis.getBebanKerja() == 0, "Analis tidak lagi memiliki tugas aktif");
        expect(TransisiStatusTidakValidException.class,
                () -> manager.konfirmasi(insiden.getId(), true, null, pelapor));

        List<Notifikasi> untukPelapor =
                notifikasiRepository.untuk(PeranPengguna.PELAPOR, pelapor.getNama());
        List<Notifikasi> untukSoc =
                notifikasiRepository.untuk(PeranPengguna.PETUGAS_SOC, null);
        check(untukPelapor.size() == 10 && untukSoc.size() == 4,
                "Notifikasi peristiwa dan penerimanya sesuai alur");
        int belumDibaca = notifikasiRepository.jumlahBelumDibaca(
                PeranPengguna.PELAPOR, pelapor.getNama());
        notifikasiRepository.tandaiDibaca(untukPelapor.get(0).getId());
        check(notifikasiRepository.jumlahBelumDibaca(
                        PeranPengguna.PELAPOR, pelapor.getNama()) == belumDibaca - 1,
                "Tandai dibaca mengurangi hitungan notifikasi");

        Path directory = Files.createTempDirectory("cyberrespond-fitur-lengkap-");
        try {
            Path csv = directory.resolve("laporan.csv");
            new EksportCsv().ekspor(List.of(insiden), csv);
            String isiCsv = Files.readString(csv, StandardCharsets.UTF_8);
            check(Files.exists(csv) && isiCsv.contains("\"Phishing, \"\"uji\"\"\""),
                    "CSV tersedia dan karakter khusus ter-escape");

            Path teks = directory.resolve("ringkasan.txt");
            new EksportTeks().ekspor(List.of(insiden), teks);
            String isiTeks = Files.readString(teks, StandardCharsets.UTF_8);
            check(isiTeks.contains("Riwayat penanganan:")
                            && isiTeks.contains("RESET_KREDENSIAL: Kredensial direset")
                            && isiTeks.contains("Ringkasan penyelesaian: Semua langkah selesai"),
                    "TXT memuat riwayat, tindakan, dan ringkasan");
        } finally {
            try (var files = Files.list(directory)) {
                for (Path file : files.toList()) {
                    Files.deleteIfExists(file);
                }
            }
            Files.deleteIfExists(directory);
        }
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }

    private static void expect(Class<? extends Throwable> tipe, ThrowingRunnable aksi) {
        checks++;
        try {
            aksi.run();
        } catch (Exception ex) {
            if (tipe.isInstance(ex)) {
                return;
            }
            throw new AssertionError(
                    "Diharapkan " + tipe.getSimpleName() + ", tetapi terjadi "
                    + ex.getClass().getSimpleName(), ex);
        }
        throw new AssertionError("Diharapkan exception " + tipe.getSimpleName());
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static final class MemoryInsidenRepository implements InsidenRepository {

        private final Map<Integer, Insiden> data = new HashMap<>();

        @Override
        public void simpan(Insiden insiden) {
            data.put(insiden.getId(), insiden);
        }

        @Override
        public Optional<Insiden> cariById(int id) {
            return Optional.ofNullable(data.get(id));
        }

        @Override
        public List<Insiden> semua() {
            return new ArrayList<>(data.values());
        }
    }

    private static final class MemoryAnalisRepository implements AnalisRepository {

        private final List<Analis> data;

        private MemoryAnalisRepository(List<Analis> data) {
            this.data = new ArrayList<>(data);
        }

        @Override
        public Optional<Analis> cariById(int id) {
            return data.stream().filter(analis -> analis.getId() == id).findFirst();
        }

        @Override
        public List<Analis> semuaAnalis() {
            return new ArrayList<>(data);
        }
    }

    private static final class MemoryNotifikasiRepository implements NotifikasiRepository {

        private final List<Notifikasi> semua = new ArrayList<>();

        @Override
        public void simpan(Notifikasi notifikasi) {
            notifikasi = new Notifikasi(
                    semua.size() + 1,
                    notifikasi.getIdInsiden(),
                    notifikasi.getPeranTujuan(),
                    notifikasi.getNamaPenerima(),
                    notifikasi.getPesan(),
                    notifikasi.getWaktu(),
                    notifikasi.isDibaca());
            semua.add(notifikasi);
        }

        @Override
        public List<Notifikasi> untuk(PeranPengguna peran, String nama) {
            return semua.stream()
                    .filter(n -> n.getPeranTujuan() == peran)
                    .filter(n -> peran == PeranPengguna.PETUGAS_SOC
                            || n.getNamaPenerima().equalsIgnoreCase(nama))
                    .toList();
        }

        @Override
        public void tandaiDibaca(int id) {
            semua.stream().filter(n -> n.getId() == id).findFirst()
                    .ifPresent(Notifikasi::tandaiDibaca);
        }

        @Override
        public int jumlahBelumDibaca(PeranPengguna peran, String nama) {
            return (int) untuk(peran, nama).stream().filter(n -> !n.isDibaca()).count();
        }
    }
}
