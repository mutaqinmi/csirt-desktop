package ui.komponen;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import ui.Tema;

public class KartuPanel extends JPanel {

    private static final int RADIUS = 24;
    private static final int SHADOW_GAP = 5;

    public KartuPanel() {
        this(Tema.KARTU);
    }

    public KartuPanel(Color warnaLatar) {
        setOpaque(false);
        setBackground(warnaLatar);
        setBorder(new EmptyBorder(24 + SHADOW_GAP, 28 + SHADOW_GAP,
                24 + SHADOW_GAP, 28 + SHADOW_GAP));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float width = getWidth() - SHADOW_GAP * 2f - 1;
        float height = getHeight() - SHADOW_GAP * 2f - 1;
        g2.setColor(new Color(20, 32, 26, 8));
        g2.fill(new RoundRectangle2D.Float(SHADOW_GAP, SHADOW_GAP + 3, width, height,
                RADIUS, RADIUS));
        g2.setColor(new Color(20, 32, 26, 13));
        g2.fill(new RoundRectangle2D.Float(SHADOW_GAP, SHADOW_GAP + 2, width, height,
                RADIUS, RADIUS));
        g2.setColor(new Color(20, 32, 26, 20));
        g2.fill(new RoundRectangle2D.Float(SHADOW_GAP, SHADOW_GAP + 1, width, height,
                RADIUS, RADIUS));
        g2.setColor(Tema.GARIS);
        g2.fill(new RoundRectangle2D.Float(SHADOW_GAP, SHADOW_GAP, width, height,
                RADIUS, RADIUS));
        g2.setColor(getBackground());
        g2.fill(new RoundRectangle2D.Float(SHADOW_GAP + 1, SHADOW_GAP + 1,
                width - 2, height - 2, RADIUS - 1, RADIUS - 1));
        g2.dispose();
        super.paintComponent(graphics);
    }
}
