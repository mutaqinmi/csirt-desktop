package ui.komponen;

import ui.Tema;

public class TombolSekunder extends TombolDasar {

    public TombolSekunder(String teks) {
        super(teks, Tema.KARTU, Tema.LATAR_HOVER, Tema.GARIS, Tema.TEKS);
        setBorderPainted(true);
        putClientProperty("FlatLaf.style",
                "arc: 12; focusWidth: 0; borderWidth: 1; borderColor: #DDE6E0");
    }
}
