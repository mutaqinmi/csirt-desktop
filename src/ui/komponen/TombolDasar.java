package ui.komponen;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.Timer;
import ui.Tema;

abstract class TombolDasar extends JButton {

    private final Color warnaNormal;
    private final Color warnaHover;
    private final Color warnaTekan;
    private Timer transisi;

    TombolDasar(String teks, Color normal, Color hover, Color tekan, Color warnaTeks) {
        super(teks);
        warnaNormal = normal;
        warnaHover = hover;
        warnaTekan = tekan;
        setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        setForeground(warnaTeks);
        setBackground(normal);
        setMargin(new Insets(0, 16, 0, 16));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(true);
        setOpaque(true);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        putClientProperty("FlatLaf.style", "arc: 12; focusWidth: 0; borderWidth: 0");
        int width = getFontMetrics(getFont()).stringWidth(teks) + 40;
        setPreferredSize(new Dimension(width, 42));
        setMinimumSize(new Dimension(70, 42));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                if (isEnabled()) {
                    animasikan(warnaHover);
                }
            }

            @Override
            public void mouseExited(MouseEvent event) {
                if (isEnabled()) {
                    animasikan(warnaNormal);
                }
            }

            @Override
            public void mousePressed(MouseEvent event) {
                if (isEnabled()) {
                    animasikan(warnaTekan);
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (isEnabled()) {
                    animasikan(contains(event.getPoint()) ? warnaHover : warnaNormal);
                }
            }
        });
        addPropertyChangeListener("enabled", event -> {
            if (!isEnabled()) {
                hentikanTransisi();
                setBackground(Tema.NONAKTIF);
                setForeground(Tema.NONAKTIF_TEKS);
            } else {
                setBackground(warnaNormal);
                setForeground(warnaTeks);
            }
        });
    }

    private void animasikan(Color tujuan) {
        hentikanTransisi();
        Color awal = getBackground();
        long mulai = System.nanoTime();
        transisi = new Timer(15, event -> {
            float progres = Math.min(1f, (System.nanoTime() - mulai) / 120_000_000f);
            setBackground(campur(awal, tujuan, progres));
            if (progres >= 1f) {
                ((Timer) event.getSource()).stop();
            }
        });
        transisi.start();
    }

    private void hentikanTransisi() {
        if (transisi != null && transisi.isRunning()) {
            transisi.stop();
        }
    }

    private static Color campur(Color awal, Color akhir, float progres) {
        return new Color(
                Math.round(awal.getRed() + (akhir.getRed() - awal.getRed()) * progres),
                Math.round(awal.getGreen() + (akhir.getGreen() - awal.getGreen()) * progres),
                Math.round(awal.getBlue() + (akhir.getBlue() - awal.getBlue()) * progres));
    }
}
