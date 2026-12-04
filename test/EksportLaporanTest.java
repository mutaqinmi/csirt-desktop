import cyberrespond.exception.EksporGagalException;
import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.Pelapor;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import cyberrespond.service.EksportCsv;
import cyberrespond.service.EksportLaporan;
import cyberrespond.service.EksportTeks;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class EksportLaporanTest {

    private static int checks;

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("cyberrespond-export-");
        try {
            testEksportCsv(directory);
            testEksportTeks(directory);
            testDetailKategoriTeks(directory);
            testKegagalanEkspor(directory);
            System.out.println("Lulus: " + checks + " pemeriksaan ekspor.");
        } finally {
            try (var files = Files.list(directory)) {
                files.forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ex) {
                        throw new IllegalStateException("Gagal menghapus berkas uji.", ex);
                    }
                });
            }
            Files.deleteIfExists(directory);
        }
    }

    private static void testEksportCsv(Path directory) throws Exception {
        Insiden insiden = phishing(1, "Judul, \"kritis\"\nlanjut");
        insiden.triase();
        Path tujuan = directory.resolve("laporan.csv");
        EksportLaporan eksport = new EksportCsv();
        eksport.ekspor(List.of(insiden), tujuan);

        String isi = Files.readString(tujuan, StandardCharsets.UTF_8);
        List<List<String>> baris = bacaCsv(isi);
        check(eksport.ekstensi().equals("csv"), "Ekstensi CSV benar");
        check(baris.size() == 2, "CSV berisi satu header dan satu laporan");
        check(baris.get(0).equals(List.of(
                        "ID", "Judul", "Kategori", "Tingkat Risiko", "Skor", "Status",
                        "Analis", "Waktu Lapor", "Jumlah Tindakan")),
                "Header CSV mengikuti urutan kolom spesifikasi");
        check(baris.get(1).size() == 9, "Setiap baris berisi sembilan kolom");
        check(baris.get(1).get(1).equals(insiden.getJudul()),
                "Koma, kutip, dan baris baru ter-escape tanpa merusak judul");
        check(baris.get(1).get(5).equals(StatusInsiden.DITRIAGE.name()),
                "Status insiden diekspor");
        check(isi.contains("\"Judul, \"\"kritis\"\"\nlanjut\""),
                "CSV menggunakan kutip ganda dan penggandaan kutip");
    }

    private static void testEksportTeks(Path directory) throws Exception {
        Insiden insiden = phishing(2, "Akun dicurigai");
        insiden.triase();
        AnalisJunior analis = new AnalisJunior(1, "Analis Uji");
        insiden.tugaskan(analis);
        insiden.ubahStatus(StatusInsiden.DALAM_PENANGANAN, analis.getNama(), "Mulai");
        insiden.tambahTindakan(new TindakanPenanganan(
                JenisTindakan.RESET_KREDENSIAL, "Kredensial berhasil direset", analis));
        insiden.selesaikan("Akun aman kembali", analis.getNama());

        Path tujuan = directory.resolve("ringkasan.txt");
        EksportLaporan eksport = new EksportTeks();
        eksport.ekspor(List.of(insiden), tujuan);
        String isi = Files.readString(tujuan, StandardCharsets.UTF_8);

        check(eksport.ekstensi().equals("txt"), "Ekstensi TXT benar");
        check(isi.contains("Email pengirim: sender@example.test"),
                "Ringkasan memuat detail kategori");
        check(isi.contains("Skor risiko: " + insiden.getSkorRisiko()),
                "Ringkasan memuat skor");
        check(isi.contains("RESET_KREDENSIAL: Kredensial berhasil direset"),
                "Ringkasan memuat tindakan");
        check(isi.contains("DALAM_PENANGANAN → SELESAI"),
                "Ringkasan memuat riwayat penanganan berurutan");
        check(isi.contains("Ringkasan penyelesaian: Akun aman kembali"),
                "Ringkasan memuat penyelesaian");
        expect(IllegalArgumentException.class, () -> eksport.ekspor(List.of(), tujuan));
    }

    private static void testKegagalanEkspor(Path directory) throws Exception {
        Path tujuanTidakDapatDitulis = Files.createDirectory(directory.resolve("folder"));
        EksportCsv eksport = new EksportCsv();
        try {
            eksport.ekspor(List.of(phishing(3, "Uji")), tujuanTidakDapatDitulis);
            throw new AssertionError("Ekspor ke direktori seharusnya gagal");
        } catch (EksporGagalException ex) {
            check(ex.getCause() instanceof IOException,
                    "EksporGagalException membungkus IOException");
        }
    }

    private static void testDetailKategoriTeks(Path directory) throws Exception {
        EksportTeks eksport = new EksportTeks();
        List<Insiden> insiden = List.of(
                new InsidenMalware(4, "Malware", "Terinfeksi", 1, 1,
                        new Pelapor(1, "Pelapor", "IT"), 5, true),
                new InsidenDDoS(5, "DDoS", "Trafik tinggi", 1, 1,
                        new Pelapor(1, "Pelapor", "IT"), 1200, 60),
                new InsidenKebocoranData(6, "Kebocoran", "Data bocor", 1, 1,
                        new Pelapor(1, "Pelapor", "IT"), 1000, true));
        String[] detail = {
            "Perangkat terinfeksi: 5",
            "Trafik puncak (Mbps): 1200",
            "Jumlah record bocor: 1000"
        };
        for (int i = 0; i < insiden.size(); i++) {
            Path tujuan = directory.resolve("kategori-" + i + ".txt");
            eksport.ekspor(List.of(insiden.get(i)), tujuan);
            check(Files.readString(tujuan, StandardCharsets.UTF_8).contains(detail[i]),
                    "Ringkasan memuat detail khusus kategori " + insiden.get(i).getKategori());
        }
    }

    private static Insiden phishing(int id, String judul) throws InsidenTidakValidException {
        return new InsidenPhishing(
                id, judul, "Deskripsi uji", 2, 2,
                new Pelapor(1, "Pelapor Uji", "IT"),
                "sender@example.test", false);
    }

    private static List<List<String>> bacaCsv(String csv) {
        List<List<String>> hasil = new ArrayList<>();
        List<String> baris = new ArrayList<>();
        StringBuilder nilai = new StringBuilder();
        boolean dikutip = false;
        for (int i = 0; i < csv.length(); i++) {
            char karakter = csv.charAt(i);
            if (dikutip) {
                if (karakter == '"' && i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                    nilai.append('"');
                    i++;
                } else if (karakter == '"') {
                    dikutip = false;
                } else {
                    nilai.append(karakter);
                }
            } else if (karakter == '"' && nilai.isEmpty()) {
                dikutip = true;
            } else if (karakter == ',') {
                baris.add(nilai.toString());
                nilai.setLength(0);
            } else if (karakter == '\n') {
                baris.add(nilai.toString());
                hasil.add(List.copyOf(baris));
                baris.clear();
                nilai.setLength(0);
            } else if (karakter != '\r') {
                nilai.append(karakter);
            }
        }
        if (!baris.isEmpty() || !nilai.isEmpty()) {
            baris.add(nilai.toString());
            hasil.add(List.copyOf(baris));
        }
        return hasil;
    }

    private static void check(boolean kondisi, String pesan) {
        checks++;
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }

    private static void expect(Class<? extends Throwable> tipe, ThrowingRunnable aksi)
            throws Exception {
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
}
