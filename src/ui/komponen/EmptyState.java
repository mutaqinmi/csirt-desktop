package ui.komponen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import ui.Tema;

public class EmptyState extends JPanel {

    public EmptyState(String judul, String keterangan) {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        JPanel message = new JPanel();
        message.setOpaque(false);
        message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));

        JComponent icon = new EmptyIcon();
        icon.setAlignmentX(CENTER_ALIGNMENT);
        JLabel title = new JLabel(judul, SwingConstants.CENTER);
        title.setAlignmentX(CENTER_ALIGNMENT);
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 14f));
        title.setForeground(Tema.TEKS);
        JLabel description = new JLabel(keterangan, SwingConstants.CENTER);
        description.setAlignmentX(CENTER_ALIGNMENT);
        description.setFont(Tema.FONT.deriveFont(12f));
        description.setForeground(Tema.TEKS_REDUP);
        message.add(Box.createVerticalGlue());
        message.add(icon);
        message.add(Box.createVerticalStrut(12));
        message.add(title);
        message.add(Box.createVerticalStrut(6));
        message.add(description);
        message.add(Box.createVerticalGlue());
        add(message, BorderLayout.CENTER);
    }

    private static final class EmptyIcon extends JComponent {

        private EmptyIcon() {
            setPreferredSize(new Dimension(52, 52));
            setMinimumSize(new Dimension(52, 52));
            setMaximumSize(new Dimension(52, 52));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(225, 244, 232));
            g2.fillOval(1, 1, 50, 50);
            g2.setColor(Tema.RISIKO_RENDAH);
            g2.setStroke(new java.awt.BasicStroke(1.7f));
            g2.drawRoundRect(16, 12, 20, 28, 4, 4);
            g2.drawLine(20, 20, 32, 20);
            g2.drawLine(20, 25, 32, 25);
            g2.drawLine(20, 30, 29, 30);
            g2.dispose();
        }
    }
}
