package ui.komponen;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComboBox;
import javax.swing.border.Border;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;
import javax.swing.text.JTextComponent;
import ui.Tema;

public final class InputModern {

    private InputModern() {
    }

    public static void gaya(JTextField field) {
        field.setFont(Tema.FONT);
        field.setForeground(Tema.TEKS);
        field.setBackground(Tema.KARTU);
        field.putClientProperty("FlatLaf.style", "arc: 12; focusWidth: 0");
        field.setBorder(batas(field, 12));
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 42));
    }

    public static void gaya(JComboBox<?> combo) {
        combo.setFont(Tema.FONT);
        combo.setForeground(Tema.TEKS);
        combo.setBackground(Tema.KARTU);
        combo.putClientProperty("FlatLaf.style",
                "arc: 12; focusWidth: 0; borderColor: #DDE6E0; "
                + "focusedBorderColor: #3BDD4E; focusedBorderWidth: 2");
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 42));
    }

    public static void gaya(JTextArea area) {
        area.setFont(Tema.FONT);
        area.setForeground(Tema.TEKS);
        area.setBackground(Tema.KARTU);
        area.setMargin(new Insets(12, 12, 12, 12));
        area.putClientProperty("FlatLaf.style", "arc: 12; focusWidth: 0");
        area.setBorder(batas(area, 12));
        area.setPreferredSize(new Dimension(area.getPreferredSize().width, 42));
    }

    public static Border batas(JTextComponent focusComponent, int radius) {
        return new BatasMembulat(focusComponent, radius);
    }

    private static final class BatasMembulat extends AbstractBorder {

        private final JTextComponent component;
        private final int radius;

        private BatasMembulat(JTextComponent component, int radius) {
            this.component = component;
            this.radius = radius;
            component.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent event) {
                    component.repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent event) {
                    component.repaint();
                }
            });
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(12, 12, 12, 12);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(12, 12, 12, 12);
            return insets;
        }

        @Override
        public void paintBorder(Component c, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean focused = component.hasFocus();
            g2.setColor(focused ? Tema.AKSEN : Tema.GARIS);
            g2.setStroke(new java.awt.BasicStroke(focused ? 2f : 1f));
            float inset = focused ? 1f : .5f;
            g2.draw(new RoundRectangle2D.Float(
                    x + inset, y + inset, width - inset * 2 - 1, height - inset * 2 - 1,
                    radius, radius));
            g2.dispose();
        }
    }
}
