package cyberrespond.model;

public enum TingkatRisiko {
    RENDAH,
    SEDANG,
    TINGGI,
    KRITIS;

    public TingkatRisiko naik() {
        return this == KRITIS ? KRITIS : values()[ordinal() + 1];
    }

    public static TingkatRisiko dariSkor(int skor) {
        if (skor < 0 || skor > 100) {
            throw new IllegalArgumentException("Skor risiko harus berada pada rentang 0–100.");
        }
        if (skor <= 24) {
            return RENDAH;
        }
        if (skor <= 49) {
            return SEDANG;
        }
        if (skor <= 74) {
            return TINGGI;
        }
        return KRITIS;
    }
}
