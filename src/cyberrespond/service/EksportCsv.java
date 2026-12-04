package cyberrespond.service;

import cyberrespond.exception.EksporGagalException;
import cyberrespond.model.Insiden;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public class EksportCsv implements EksportLaporan {

    private static final List<String> HEADER = List.of(
            "ID", "Judul", "Kategori", "Tingkat Risiko", "Skor", "Status",
            "Analis", "Waktu Lapor", "Jumlah Tindakan");

    @Override
    public void ekspor(List<Insiden> data, Path tujuan) throws EksporGagalException {
        Objects.requireNonNull(data, "Data insiden wajib diisi.");
        Objects.requireNonNull(tujuan, "Tujuan ekspor wajib diisi.");
        try (BufferedWriter writer = Files.newBufferedWriter(tujuan, StandardCharsets.UTF_8)) {
            tulisBaris(writer, HEADER);
            for (Insiden insiden : data) {
                Objects.requireNonNull(insiden, "Daftar ekspor tidak boleh berisi insiden kosong.");
                tulisBaris(writer, List.of(
                        Integer.toString(insiden.getId()),
                        insiden.getJudul(),
                        insiden.getKategori().name(),
                        insiden.getTingkatRisiko() == null
                                ? "" : insiden.getTingkatRisiko().name(),
                        Integer.toString(insiden.getSkorRisiko()),
                        insiden.getStatus().name(),
                        insiden.getAnalis() == null ? "" : insiden.getAnalis().getNama(),
                        insiden.getWaktuLapor().toString(),
                        Integer.toString(insiden.getTindakan().size())));
            }
        } catch (IOException ex) {
            throw new EksporGagalException("Gagal mengekspor daftar insiden ke CSV.", ex);
        }
    }

    @Override
    public String ekstensi() {
        return "csv";
    }

    private static void tulisBaris(BufferedWriter writer, List<String> kolom)
            throws IOException {
        for (int i = 0; i < kolom.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write(escape(kolom.get(i)));
        }
        writer.newLine();
    }

    private static String escape(String nilai) {
        if (nilai.indexOf(',') < 0 && nilai.indexOf('"') < 0
                && nilai.indexOf('\n') < 0 && nilai.indexOf('\r') < 0) {
            return nilai;
        }
        return "\"" + nilai.replace("\"", "\"\"") + "\"";
    }
}
