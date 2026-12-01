package cyberrespond.service;

import cyberrespond.model.KategoriAncaman;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class FormLaporan {

    private final KategoriAncaman kategori;
    private final String judul;
    private final String deskripsi;
    private final int dampak;
    private final int kemungkinan;
    private final Map<String, String> detail;

    public FormLaporan(
            KategoriAncaman kategori,
            String judul,
            String deskripsi,
            int dampak,
            int kemungkinan,
            Map<String, String> detail) {
        this.kategori = kategori;
        this.judul = judul;
        this.deskripsi = deskripsi;
        this.dampak = dampak;
        this.kemungkinan = kemungkinan;
        this.detail = detail == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(detail));
    }

    public KategoriAncaman getKategori() {
        return kategori;
    }

    public String getJudul() {
        return judul;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public int getDampak() {
        return dampak;
    }

    public int getKemungkinan() {
        return kemungkinan;
    }

    public Map<String, String> getDetail() {
        return detail;
    }
}
