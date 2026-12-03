package ui.komponen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import ui.Tema;

public class SidebarItem extends JButton {

    private final String ikon;
    private boolean aktif;
    private String badgeText = "";
    private Color warnaSekarang = Tema.KARTU;
    private Timer transisi;

    public SidebarItem(String ikon, String teks) {
        super(teks);
        this.ikon = ikon;
        setHorizontalAlignment(SwingConstants.LEFT);
        setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(true);
        setOpaque(true);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 38, 12, 32));
        setPreferredSize(new java.awt.Dimension(200, 44));
        setMinimumSize(new java.awt.Dimension(0, 44));
        setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 44));
        putClientProperty("FlatLaf.style",
                "arc: 14; focusWidth: 0; hoverBackground: #F0F4F1");
        setAktif(false);
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                animasikan(aktif ? Tema.AKSEN_MUDA : Tema.LATAR_HOVER);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent event) {
                animasikan(aktif ? Tema.AKSEN_MUDA : Tema.KARTU);
            }
        });
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
        animasikan(aktif ? Tema.AKSEN_MUDA : Tema.KARTU);
        setForeground(aktif ? Tema.AKSEN_GELAP : Tema.TEKS_REDUP);
        repaint();
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setBadgeText(String badgeText) {
        this.badgeText = badgeText == null ? "" : badgeText;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        setBackground(warnaSekarang);
        super.paintComponent(graphics);
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isAktif() ? Tema.AKSEN_GELAP : Tema.TEKS_REDUP);
        int centerY = getHeight() / 2;
        switch (ikon) {
            case "laporan" -> {
                g2.drawRoundRect(15, centerY - 9, 14, 18, 3, 3);
                g2.drawLine(18, centerY - 4, 26, centerY - 4);
                g2.drawLine(18, centerY, 26, centerY);
                g2.drawLine(18, centerY + 4, 24, centerY + 4);
            }
            case "riwayat" -> {
                g2.drawOval(14, centerY - 9, 18, 18);
                g2.drawLine(23, centerY - 5, 23, centerY);
                g2.drawLine(23, centerY, 27, centerY + 3);
            }
            case "antrean" -> {
                for (int line = -1; line <= 1; line++) {
                    int y = centerY + line * 6;
                    g2.fillOval(15, y - 1, 3, 3);
                    g2.drawLine(21, y, 31, y);
                }
            }
            case "notifikasi" -> {
                g2.drawArc(15, centerY - 9, 17, 18, 0, 180);
                g2.drawLine(15, centerY, 15, centerY + 5);
                g2.drawLine(32, centerY, 32, centerY + 5);
                g2.drawLine(15, centerY + 5, 32, centerY + 5);
                g2.fillOval(21, centerY + 7, 5, 4);
            }
            case "tim" -> {
                g2.drawOval(14, centerY - 9, 8, 8);
                g2.drawOval(25, centerY - 7, 7, 7);
                g2.drawArc(11, centerY - 1, 15, 13, 0, 180);
                g2.drawArc(23, centerY, 13, 11, 0, 180);
            }
            default -> g2.fillOval(19, centerY - 3, 8, 8);
        }
        g2.dispose();
        if (badgeText.isEmpty()) {
            return;
        }
        g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = 28;
        int height = 22;
        int x = getWidth() - width - 6;
        int y = (getHeight() - height) / 2;
        g2.setColor(aktif ? Tema.KARTU : new Color(238, 243, 239));
        g2.fillRoundRect(x, y, width, height, height, height);
        g2.setFont(Tema.FONT.deriveFont(Font.BOLD, 10f));
        g2.setColor(Tema.TEKS);
        int textX = x + (width - g2.getFontMetrics().stringWidth(badgeText)) / 2;
        int textY = y + (height - g2.getFontMetrics().getHeight()) / 2
                + g2.getFontMetrics().getAscent();
        g2.drawString(badgeText, textX, textY);
        g2.dispose();
    }

    private void animasikan(Color tujuan) {
        if (transisi != null && transisi.isRunning()) {
            transisi.stop();
        }
        Color awal = warnaSekarang;
        long mulai = System.nanoTime();
        transisi = new Timer(15, event -> {
            float progres = Math.min(1f, (System.nanoTime() - mulai) / 120_000_000f);
            warnaSekarang = campur(awal, tujuan, progres);
            setBackground(warnaSekarang);
            repaint();
            if (progres >= 1f) {
                ((Timer) event.getSource()).stop();
            }
        });
        transisi.start();
    }

    private static Color campur(Color awal, Color akhir, float progres) {
        return new Color(
                Math.round(awal.getRed() + (akhir.getRed() - awal.getRed()) * progres),
                Math.round(awal.getGreen() + (akhir.getGreen() - awal.getGreen()) * progres),
                Math.round(awal.getBlue() + (akhir.getBlue() - awal.getBlue()) * progres));
    }
}
