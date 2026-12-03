package ui.komponen;

import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.Locale;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import ui.Tema;

public class TabelModern extends JTable {

    public TabelModern(TableModel model) {
        super(model);
        setRowHeight(48);
        setFont(Tema.FONT.deriveFont(13f));
        setForeground(Tema.TEKS);
        setBackground(Tema.KARTU);
        setSelectionBackground(Tema.AKSEN_MUDA);
        setSelectionForeground(Tema.TEKS);
        setShowGrid(true);
        setGridColor(Tema.GARIS);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setIntercellSpacing(new java.awt.Dimension(0, 1));
        setFillsViewportHeight(true);

        JTableHeader header = getTableHeader();
        header.setPreferredSize(new java.awt.Dimension(header.getPreferredSize().width, 42));
        header.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        header.setForeground(Tema.TEKS_REDUP);
        header.setBackground(Tema.LATAR);
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        setDefaultRenderer(Object.class, new TextRenderer());
        setDefaultRenderer(TingkatRisiko.class, new RiskRenderer());
        setDefaultRenderer(StatusInsiden.class, new StatusRenderer());
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {

        private HeaderRenderer() {
            setHorizontalAlignment(LEFT);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table,
                    value == null ? "" : value.toString().toUpperCase(Locale.ROOT),
                    selected, focused, row, column);
            setBackground(Tema.LATAR);
            setForeground(Tema.TEKS_REDUP);
            return this;
        }
    }

    private static class TextRenderer extends DefaultTableCellRenderer {

        private TextRenderer() {
            setBorder(new EmptyBorder(0, 12, 0, 12));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setForeground(Tema.TEKS);
            setBackground(selected ? Tema.AKSEN_MUDA : Tema.KARTU);
            return this;
        }
    }

    private static class RiskRenderer extends Badge implements TableCellRenderer {

        private RiskRenderer() {
            super("", Color.WHITE, Tema.TEKS);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            if (value instanceof TingkatRisiko risiko) {
                Badge badge = Badge.untukRisiko(risiko);
                setText(badge.getText());
                setBackground(badge.getBackground());
                setForeground(badge.getForeground());
            }
            return this;
        }
    }

    private static class StatusRenderer extends Badge implements TableCellRenderer {

        private StatusRenderer() {
            super("", Color.WHITE, Tema.TEKS);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            if (value instanceof StatusInsiden status) {
                Badge badge = Badge.untukStatus(status);
                setText(badge.getText());
                setBackground(badge.getBackground());
                setForeground(badge.getForeground());
            }
            return this;
        }
    }
}
