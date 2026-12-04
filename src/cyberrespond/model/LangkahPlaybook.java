package cyberrespond.model;

import java.util.Objects;

public record LangkahPlaybook(int urutan, JenisTindakan jenis, String instruksi, boolean wajib) {

    public LangkahPlaybook {
        if (urutan < 1) {
            throw new IllegalArgumentException("Urutan langkah harus positif.");
        }
        Objects.requireNonNull(jenis, "Jenis tindakan wajib diisi.");
        Objects.requireNonNull(instruksi, "Instruksi langkah wajib diisi.");
        instruksi = instruksi.trim();
        if (instruksi.isEmpty()) {
            throw new IllegalArgumentException("Instruksi langkah wajib diisi.");
        }
    }
}
