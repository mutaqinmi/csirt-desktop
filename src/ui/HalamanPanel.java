package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class HalamanPanel extends JPanel {

    private final JPanel header = new JPanel(new BorderLayout(16, 0));
    private final JPanel judulArea = new JPanel(new GridLayout(0, 1, 0, 5));
    private Component aksiHeader;

    public HalamanPanel(String judul, String subjudul) {
        super(new BorderLayout(0, 20));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        judulArea.setOpaque(false);
        JLabel labelJudul = new JLabel(judul);
        labelJudul.setFont(Tema.judulFont(32));
        labelJudul.setForeground(Tema.TEKS);
        JLabel labelSubjudul = new JLabel(subjudul);
        labelSubjudul.setFont(Tema.FONT.deriveFont(14f));
        labelSubjudul.setForeground(Tema.TEKS_REDUP);
        judulArea.add(labelJudul);
        judulArea.add(labelSubjudul);
        header.setOpaque(false);
        header.add(judulArea, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
    }

    protected final void setIsi(Component isi) {
        Objects.requireNonNull(isi, "Isi halaman wajib diisi.");
        add(isi, BorderLayout.CENTER);
    }

    protected final void setAksiHeader(Component aksi) {
        if (aksiHeader != null) {
            header.remove(aksiHeader);
        }
        aksiHeader = aksi;
        if (aksi != null) {
            header.add(aksi, BorderLayout.EAST);
        }
        header.revalidate();
        header.repaint();
    }
}
