package ui.komponen;

import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;
import ui.Tema;

public class Badge extends JLabel {

    public Badge(String teks, Color latar, Color teksWarna) {
        super(teks);
        setFont(Tema.FONT.deriveFont(java.awt.Font.BOLD, 11f));
        setHorizontalAlignment(CENTER);
        setForeground(teksWarna);
        setBackground(latar);
        setBorder(new EmptyBorder(5, 10, 5, 10));
        setOpaque(false);
    }

    public static Badge untukRisiko(TingkatRisiko risiko) {
        return switch (risiko) {
            case RENDAH -> new Badge(risiko.name(), new Color(225, 244, 232), Tema.RISIKO_RENDAH);
            case SEDANG -> new Badge(risiko.name(), new Color(255, 242, 204), new Color(144, 99, 0));
            case TINGGI -> new Badge(risiko.name(), new Color(255, 232, 218), Tema.RISIKO_TINGGI);
            case KRITIS -> new Badge(risiko.name(), new Color(255, 224, 228), Tema.RISIKO_KRITIS);
        };
    }

    public static Badge untukStatus(StatusInsiden status) {
        return switch (status) {
            case BARU, DITRIAGE -> new Badge(status.name(),
                    new Color(231, 240, 234), Tema.TEKS_REDUP);
            case DITUGASKAN -> new Badge(status.name(),
                    new Color(225, 237, 255), new Color(41, 91, 158));
            case DALAM_PENANGANAN -> new Badge(status.name(),
                    new Color(255, 242, 204), new Color(144, 99, 0));
            case DIESKALASI -> new Badge(status.name(),
                    new Color(255, 232, 218), Tema.RISIKO_TINGGI);
            case MENUNGGU_INFO -> new Badge(status.name(),
                    new Color(255, 242, 204), new Color(144, 99, 0));
            case SELESAI -> new Badge(status.name(),
                    new Color(225, 244, 232), Tema.RISIKO_RENDAH);
            case DITUTUP -> new Badge(status.name(),
                    new Color(231, 240, 234), Tema.TEKS_REDUP);
            case DIBUKA_KEMBALI -> new Badge(status.name(),
                    new Color(255, 232, 218), Tema.RISIKO_TINGGI);
        };
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(graphics);
    }
}
