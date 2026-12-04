package ui.komponen;

import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Locale;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import ui.Tema;

public class TabelModern extends JTable {

    private static final Color WARNA_SELEKSI = Color.decode("#E3F5E8");
    private static final Color WARNA_GARIS = Color.decode("#E6EDE8");

    public TabelModern(TableModel model) {
        super(model);
        setRowHeight(52);
        setFont(Tema.FONT.deriveFont(13f));
        setForeground(Tema.TEKS);
        setBackground(Tema.KARTU);
        setSelectionBackground(WARNA_SELEKSI);
        setSelectionForeground(Tema.TEKS);
        setShowGrid(true);
        setGridColor(WARNA_GARIS);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setIntercellSpacing(new java.awt.Dimension(0, 1));
        setFillsViewportHeight(true);
        setAutoResizeMode(AUTO_RESIZE_SUBSEQUENT_COLUMNS);

        JTableHeader header = getTableHeader();
        header.setPreferredSize(new java.awt.Dimension(header.getPreferredSize().width, 40));
        header.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        header.setForeground(Tema.TEKS_REDUP);
        header.setBackground(Tema.LATAR);
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        setDefaultRenderer(Object.class, new TextRenderer());
        setDefaultRenderer(TingkatRisiko.class, new BadgeRenderer());
        setDefaultRenderer(StatusInsiden.class, new BadgeRenderer());
    }

    public void aturLebarKolom(int... lebar) {
        int jumlah = Math.min(lebar.length, getColumnModel().getColumnCount());
        for (int kolom = 0; kolom < jumlah; kolom++) {
            getColumnModel().getColumn(kolom).setPreferredWidth(lebar[kolom]);
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {

        private HeaderRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table,
                    value == null ? "" : value.toString().toUpperCase(Locale.ROOT),
                    selected, focused, row, column);
            boolean tengah = rataTengah(table.getColumnName(column));
            setHorizontalAlignment(tengah ? CENTER : LEFT);
            int paddingKiri = table.getColumnClass(column) == TingkatRisiko.class
                    || table.getColumnClass(column) == StatusInsiden.class ? 8 : 12;
            setBorder(tengah
                    ? new EmptyBorder(0, 0, 0, 0)
                    : new EmptyBorder(0, paddingKiri, 0, 12));
            setBackground(Tema.LATAR);
            setForeground(Tema.TEKS_REDUP);
            return this;
        }
    }

    private static class TextRenderer extends DefaultTableCellRenderer {

        private TextRenderer() {
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            boolean tengah = rataTengah(table.getColumnName(column));
            setHorizontalAlignment(tengah ? CENTER : LEFT);
            setBorder(tengah
                    ? new EmptyBorder(0, 0, 0, 0)
                    : new EmptyBorder(0, 12, 0, 12));
            setForeground(Tema.TEKS);
            setBackground(selected ? WARNA_SELEKSI : Tema.KARTU);
            return this;
        }
    }

    private static class BadgeRenderer extends JPanel implements TableCellRenderer {

        private BadgeRenderer() {
            super(new GridBagLayout());
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            removeAll();
            Badge badge = null;
            if (value instanceof TingkatRisiko risiko) {
                badge = Badge.untukRisiko(risiko);
            } else if (value instanceof StatusInsiden status) {
                badge = Badge.untukStatus(status);
            }
            if (badge != null) {
                GridBagConstraints constraints = new GridBagConstraints();
                constraints.anchor = GridBagConstraints.WEST;
                constraints.insets = new java.awt.Insets(0, 8, 0, 0);
                add(badge, constraints);
            }
            setBackground(selected ? WARNA_SELEKSI : Tema.KARTU);
            return this;
        }
    }

    private static boolean rataTengah(String namaKolom) {
        return "ID".equalsIgnoreCase(namaKolom) || "Skor".equalsIgnoreCase(namaKolom);
    }
}
