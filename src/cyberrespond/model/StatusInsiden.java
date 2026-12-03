package cyberrespond.model;

public enum StatusInsiden {
    BARU,
    DITRIAGE,
    DITUGASKAN,
    DALAM_PENANGANAN,
    DIESKALASI,
    MENUNGGU_INFO,
    SELESAI,
    DITUTUP,
    DIBUKA_KEMBALI;

    public boolean bolehKe(StatusInsiden tujuan) {
        if (tujuan == null || tujuan == this) {
            return false;
        }

        return switch (this) {
            case BARU -> tujuan == DITRIAGE;
            case DITRIAGE -> tujuan == DITUGASKAN;
            case DITUGASKAN -> tujuan == DALAM_PENANGANAN || tujuan == DIESKALASI;
            case DALAM_PENANGANAN ->
                tujuan == SELESAI || tujuan == DIESKALASI || tujuan == MENUNGGU_INFO;
            case DIESKALASI -> tujuan == DITUGASKAN;
            case MENUNGGU_INFO -> tujuan == DALAM_PENANGANAN;
            case SELESAI -> tujuan == DITUTUP || tujuan == DIBUKA_KEMBALI;
            case DITUTUP -> false;
            case DIBUKA_KEMBALI -> tujuan == DITUGASKAN;
        };
    }
}
