package ui;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Insiden;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;

public class AntreanPanel extends JPanel {

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color FOREGROUND = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color CARD = Color.WHITE;
    private static final Color BORDER = new Color(229, 231, 235);

    private final InsidenManager manager;
    private final Consumer<Insiden> onSelected;
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
        "Semua status", "BARU", "DITRIAGE", "DITUGASKAN",
        "DALAM_PENANGANAN", "DIESKALASI", "SELESAI"
    });
    private final JComboBox<String> riskFilter = new JComboBox<>(
            new String[]{"Semua risiko", "RENDAH", "SEDANG", "TINGGI", "KRITIS"});
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Judul insiden", "Kategori", "Risiko", "Skor", "Status", "Analis"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel emptyState = new JLabel("Belum ada insiden untuk filter ini.");
    private List<Insiden> visibleIncidents = List.of();
    private int selectedId = -1;

    public AntreanPanel(InsidenManager manager, Consumer<Insiden> onSelected) {
        super(new BorderLayout(0, 14));
        this.manager = manager;
        this.onSelected = onSelected;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 12, 12, 0));

        add(createHeading(), BorderLayout.NORTH);
        add(createQueueCard(), BorderLayout.CENTER);

        statusFilter.addActionListener(event -> refresh());
        riskFilter.addActionListener(event -> refresh());
        table.getSelectionModel().addListSelectionListener(this::onRowSelected);
        refresh();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);

        JLabel title = new JLabel("Antrean insiden");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(FOREGROUND);

        JLabel description = new JLabel(
                "Insiden diprioritaskan menurut risiko, skor, lalu waktu laporan.");
        description.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        description.setForeground(MUTED);
        heading.add(title, BorderLayout.NORTH);
        heading.add(description, BorderLayout.CENTER);
        return heading;
    }

    private JPanel createQueueCard() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(16, 16, 14, 16)));

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);
        JPanel filters = new JPanel(new BorderLayout(8, 0));
        filters.setOpaque(false);
        filters.add(statusFilter, BorderLayout.WEST);
        filters.add(riskFilter, BorderLayout.CENTER);
        JButton assign = new JButton("Tugaskan berikutnya");
        assign.addActionListener(event -> tugaskanBerikutnya());
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(assign, BorderLayout.EAST);

        table.setRowHeight(34);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        emptyState.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        emptyState.setForeground(MUTED);
        emptyState.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        JPanel tableArea = new JPanel(new BorderLayout(0, 10));
        tableArea.setOpaque(false);
        tableArea.add(new JScrollPane(table), BorderLayout.CENTER);
        tableArea.add(emptyState, BorderLayout.SOUTH);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(tableArea, BorderLayout.CENTER);
        return card;
    }

    public void refresh() {
        refresh(selectedId);
    }

    public void pilihInsiden(Insiden insiden) {
        selectedId = insiden == null ? -1 : insiden.getId();
        refresh(selectedId);
    }

    private void refresh(int idToSelect) {
        tableModel.setRowCount(0);
        StatusInsiden status = selectedStatus();
        TingkatRisiko risk = selectedRisk();
        visibleIncidents = manager.filterInsiden(status, risk);
        int selectionRow = -1;
        for (int index = 0; index < visibleIncidents.size(); index++) {
            Insiden insiden = visibleIncidents.get(index);
            tableModel.addRow(new Object[]{
                insiden.getId(),
                insiden.getJudul(),
                insiden.getKategori(),
                insiden.getTingkatRisiko(),
                insiden.getSkorRisiko(),
                insiden.getStatus(),
                insiden.getAnalis() == null ? "—" : insiden.getAnalis().getNama()
            });
            if (insiden.getId() == idToSelect) {
                selectionRow = index;
            }
        }
        emptyState.setVisible(visibleIncidents.isEmpty());
        if (selectionRow >= 0) {
            table.setRowSelectionInterval(selectionRow, selectionRow);
        } else {
            selectedId = -1;
            table.clearSelection();
            onSelected.accept(null);
        }
    }

    private void onRowSelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleIncidents.size()) {
            selectedId = -1;
            onSelected.accept(null);
            return;
        }
        Insiden insiden = visibleIncidents.get(row);
        selectedId = insiden.getId();
        onSelected.accept(insiden);
    }

    private StatusInsiden selectedStatus() {
        String value = (String) statusFilter.getSelectedItem();
        return value == null || value.startsWith("Semua")
                ? null
                : StatusInsiden.valueOf(value);
    }

    private TingkatRisiko selectedRisk() {
        String value = (String) riskFilter.getSelectedItem();
        return value == null || value.startsWith("Semua")
                ? null
                : TingkatRisiko.valueOf(value);
    }

    private void tugaskanBerikutnya() {
        try {
            Insiden insiden = manager.tugaskanInsidenBerikutnya();
            selectedId = insiden.getId();
            statusFilter.setSelectedIndex(0);
            riskFilter.setSelectedIndex(0);
            onSelected.accept(insiden);
            refresh(insiden.getId());
        } catch (InsidenTidakValidException | AnalisTidakTersediaException
                | TransisiStatusTidakValidException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(
                    this, ex.getMessage(), "Penugasan gagal", JOptionPane.ERROR_MESSAGE);
            refresh();
        }
    }
}
