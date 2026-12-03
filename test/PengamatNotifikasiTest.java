import cyberrespond.exception.TransisiStatusTidakValidException;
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
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenManager;
import cyberrespond.service.PencatatNotifikasi;
import cyberrespond.service.PengamatInsiden;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PengamatNotifikasiTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        testNotifikasiAlurStatus();
        testPengamatDikelolaManager();
        System.out.println("Lulus: " + checks + " pemeriksaan observer dan notifikasi.");
    }

    private static void testNotifikasiAlurStatus() throws Exception {
        Pelapor pelapor = new Pelapor(1, "Pelapor Asal", "IT");
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        MemoryNotifikasiRepository notifikasiRepository = new MemoryNotifikasiRepository();
        AnalisSenior analis = new AnalisSenior(2, "Analis Senior");
        InsidenManager manager = new InsidenManager(
                insidenRepository, new MemoryAnalisRepository(List.of(analis)));
        manager.tambahPengamat(new PencatatNotifikasi(notifikasiRepository));

        List<Perubahan> perubahan = new ArrayList<>();
        PengamatInsiden pelacak = (insiden, lama, baru, pesan) -> {
            check(insidenRepository.cariById(insiden.getId()).isPresent(),
                    "Insiden tersimpan sebelum observer dipanggil");
            check(insiden.getStatus() == baru, "Observer menerima status baru tersimpan");
            perubahan.add(new Perubahan(lama, baru, pesan));
        };
        manager.tambahPengamat(pelacak);
        manager.tambahPengamat(pelacak);

        Insiden insiden = manager.laporInsiden(
                new FormLaporan(KategoriAncaman.PHISHING, "Phishing", "Email mencurigakan",
                        3, 3, Map.of(
                                "emailPengirim", "sender@example.test",
                                "kredensialTerkirim", "false")),
                pelapor);
        check(notifikasiRepository.semua.size() == 1
                        && notifikasiRepository.semua.get(0).getPeranTujuan()
                        == PeranPengguna.PETUGAS_SOC,
                "Laporan diterima hanya memberi notifikasi ke SOC");
        expect(TransisiStatusTidakValidException.class,
                () -> manager.mintaInfo(
                        insiden.getId(), "Terlalu awal", new PetugasSOC(8, "Petugas")));
        check(notifikasiRepository.semua.size() == 1,
                "Operasi yang gagal tidak membuat notifikasi");

        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), analis);
        manager.mintaInfo(insiden.getId(), "Sejak kapan?", new PetugasSOC(8, "Petugas"));
        manager.balasInfo(insiden.getId(), "Pagi ini", new Pelapor(3, "pelapor asal", "IT"));
        manager.eskalasi(insiden.getId(), "Perlu tinjauan senior", "Petugas");
        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), analis);
        manager.catatTindakan(insiden.getId(), JenisTindakan.RESET_KREDENSIAL,
                "Kredensial direset", analis);
        manager.selesaikan(insiden.getId(), "Akun diamankan", analis);
        manager.konfirmasi(insiden.getId(), false, "Belum tuntas", pelapor);
        manager.tugaskanInsidenBerikutnya();
        manager.mulaiPenanganan(insiden.getId(), analis);
        manager.catatTindakan(insiden.getId(), JenisTindakan.ANALISIS_FORENSIK,
                "Pemeriksaan ulang", analis);
        manager.selesaikan(insiden.getId(), "Pemeriksaan selesai", analis);
        manager.konfirmasi(insiden.getId(), true, null, pelapor);

        List<Notifikasi> notifikasi = notifikasiRepository.semua;
        check(notifikasi.size() == 14, "Semua peristiwa aturan notifikasi tercatat");
        check(notifikasi.get(0).getPeranTujuan() == PeranPengguna.PETUGAS_SOC
                        && notifikasi.get(0).getNamaPenerima() == null,
                "Laporan diterima memberi tahu SOC tanpa nama penerima");
        check(notifikasi.get(3).getPeranTujuan() == PeranPengguna.PELAPOR,
                "Permintaan informasi memberi tahu pelapor");
        check(notifikasi.get(4).getPeranTujuan() == PeranPengguna.PETUGAS_SOC,
                "Balasan informasi memberi tahu SOC");
        check(notifikasi.get(9).getPeranTujuan() == PeranPengguna.PETUGAS_SOC,
                "Penolakan konfirmasi memberi tahu SOC");
        check(notifikasi.get(13).getPeranTujuan() == PeranPengguna.PETUGAS_SOC,
                "Persetujuan penyelesaian memberi tahu SOC");
        check(notifikasi.stream().filter(n -> n.getPeranTujuan() == PeranPengguna.PELAPOR)
                        .allMatch(n -> n.getNamaPenerima().equals("Pelapor Asal")),
                "Semua notifikasi pelapor memiliki penerima yang benar");
        check(perubahan.size() == 16,
                "Observer menerima semua perubahan status dan pencatatan tindakan");
        check(perubahan.get(8).lama() == StatusInsiden.DALAM_PENANGANAN
                        && perubahan.get(8).baru() == StatusInsiden.DALAM_PENANGANAN,
                "Pencatatan tindakan juga memperbarui observer tanpa mengubah status");
        check(perubahan.get(0).pesan().equals("Laporan insiden diterima."),
                "Observer menerima pesan peristiwa");
    }

    private static void testPengamatDikelolaManager() throws Exception {
        MemoryInsidenRepository insidenRepository = new MemoryInsidenRepository();
        InsidenManager manager = new InsidenManager(
                insidenRepository,
                new MemoryAnalisRepository(List.of(new AnalisSenior(1, "Senior"))));
        int[] jumlah = {0};
        PengamatInsiden pengamat = (insiden, lama, baru, pesan) -> jumlah[0]++;

        expect(NullPointerException.class, () -> manager.tambahPengamat(null));
        expect(NullPointerException.class, () -> manager.hapusPengamat(null));
        manager.tambahPengamat(pengamat);
        manager.hapusPengamat(pengamat);
        manager.laporInsiden(new FormLaporan(
                KategoriAncaman.PHISHING, "Laporan", "Email", 1, 1,
                Map.of("emailPengirim", "sender@example.test", "kredensialTerkirim", "false")),
                new Pelapor(1, "Pelapor", "IT"));
        check(jumlah[0] == 0, "Observer yang dihapus tidak lagi menerima pembaruan");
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

    private record Perubahan(StatusInsiden lama, StatusInsiden baru, String pesan) {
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
            semua.add(notifikasi);
        }

        @Override
        public List<Notifikasi> untuk(PeranPengguna peran, String nama) {
            return semua.stream()
                    .filter(n -> n.getPeranTujuan() == peran)
                    .filter(n -> n.getPeranTujuan() == PeranPengguna.PETUGAS_SOC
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
