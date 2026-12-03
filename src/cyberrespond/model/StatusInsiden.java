package cyberrespond.model;

public enum StatusInsiden {
    BARU,
    DITRIAGE,
    DITUGASKAN,
    DALAM_PENANGANAN,
    DIESKALASI,
    SELESAI;

    public boolean bolehKe(StatusInsiden tujuan) {
        if (tujuan == null || tujuan == this) {
            return false;
        }

        return switch (this) {
            case BARU -> tujuan == DITRIAGE;
            case DITRIAGE -> tujuan == DITUGASKAN;
            case DITUGASKAN -> tujuan == DALAM_PENANGANAN || tujuan == DIESKALASI;
            case DALAM_PENANGANAN -> tujuan == SELESAI || tujuan == DIESKALASI;
            case DIESKALASI -> tujuan == DITUGASKAN;
            case SELESAI -> false;
        };
    }
}
