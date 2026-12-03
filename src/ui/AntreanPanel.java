package ui;

import cyberrespond.exception.AnalisTidakTersediaException;
import cyberrespond.exception.EksporGagalException;
import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Insiden;
import cyberrespond.model.PetugasSOC;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import ui.komponen.EmptyState;
import ui.komponen.InputModern;
import ui.komponen.KartuPanel;
import ui.komponen.TabelModern;
import ui.komponen.TombolPrimer;
import ui.komponen.TombolSekunder;

public class AntreanPanel extends HalamanPanel {

    private final InsidenManager manager;
    private final Runnable onChanged;
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
        "Semua status", "BARU", "DITRIAGE", "DITUGASKAN",
        "DALAM_PENANGANAN", "MENUNGGU_INFO", "DIESKALASI",
        "SELESAI", "DITUTUP", "DIBUKA_KEMBALI"
    });
    private final JComboBox<String> riskFilter = new JComboBox<>(
            new String[]{"Semua risiko", "RENDAH", "SEDANG", "TINGGI", "KRITIS"});
    private final JLabel notification = new JLabel(" ");
    private final JButton exportCsv = new TombolSekunder("Ekspor CSV");
    private final JLabel[] metricValues = new JLabel[4];
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Judul insiden", "Kategori", "Risiko", "Skor", "Status", "Analis"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0, 4 -> Integer.class;
                case 3 -> TingkatRisiko.class;
                case 5 -> StatusInsiden.class;
                default -> String.class;
            };
        }
    };
    private final TabelModern table = new TabelModern(tableModel);
    private final JPanel hasil = new JPanel(new CardLayout());
    private final CardLayout pengaturHasil = (CardLayout) hasil.getLayout();
    private final DetailInsidenPanel detail;
    private List<Insiden> visibleIncidents = List.of();
    private int selectedId = -1;
    private boolean sedangMemuat;

    public AntreanPanel(InsidenManager manager, PetugasSOC petugas, Runnable onChanged) {
        super("Antrean Insiden",
                "Prioritas berdasarkan tingkat risiko, skor, lalu waktu laporan.");
        this.manager = Objects.requireNonNull(manager);
        this.onChanged = Objects.requireNonNull(onChanged);
        detail = new DetailInsidenPanel(manager, Objects.requireNonNull(petugas));
        detail.setOnChanged(ignored -> {
            refresh();
            this.onChanged.run();
        });
        setOpaque(false);
        table.aturLebarKolom(56, 220, 110, 105, 72, 145, 130);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setIsi(createMainContent());
        statusFilter.addActionListener(event -> refresh());
        riskFilter.addActionListener(event -> refresh());
        table.getSelectionModel().addListSelectionListener(this::onRowSelected);
        exportCsv.addActionListener(event -> eksporCsv());
        refresh();
    }

    public void refresh() {
        refresh(selectedId);
    }

    public void pilihInsiden(int idInsiden) {
        statusFilter.setSelectedIndex(0);
        riskFilter.setSelectedIndex(0);
        refresh(idInsiden);
    }

    private JPanel createMainContent() {
        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setOpaque(false);
        content.add(createMetrics(), BorderLayout.NORTH);

        JPanel baris = new JPanel(new GridBagLayout());
        baris.setOpaque(false);
        GridBagConstraints kiri = new GridBagConstraints();
        kiri.gridx = 0;
        kiri.gridy = 0;
        kiri.weightx = 0.62;
        kiri.weighty = 1;
        kiri.fill = GridBagConstraints.BOTH;
        kiri.insets = new Insets(0, 0, 0, 20);
        baris.add(createQueueCard(), kiri);

        detail.setMinimumSize(new Dimension(380, 0));
        GridBagConstraints kanan = new GridBagConstraints();
        kanan.gridx = 1;
        kanan.gridy = 0;
        kanan.weightx = 0.38;
        kanan.weighty = 1;
        kanan.fill = GridBagConstraints.BOTH;
        baris.add(detail, kanan);
        content.add(baris, BorderLayout.CENTER);
        return content;
    }

    private JPanel createMetrics() {
        JPanel metrics = new JPanel(new GridLayout(1, 4, 20, 0));
        metrics.setOpaque(false);
        String[] labels = {"Menunggu", "Ditangani", "Dieskalasi", "Selesai"};
        String[] descriptions = {
            "<html>Perlu segera<br>ditugaskan</html>",
            "<html>Sedang dalam<br>penanganan</html>",
            "<html>Menunggu<br>penugasan ulang</html>",
            "<html>Penanganan telah<br>selesai</html>"
        };
        for (int index = 0; index < labels.length; index++) {
            Color background = index == 0 ? Tema.AKSEN_GELAP : Tema.KARTU;
            KartuPanel card = new KartuPanel(background);
            card.setLayout(new javax.swing.BoxLayout(card, javax.swing.BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
            JLabel label = new JLabel(labels[index]);
            label.setAlignmentX(Component.CENTER_ALIGNMENT);
            label.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
            label.setForeground(index == 0 ? new Color(202, 222, 207) : Tema.TEKS_REDUP);
            JLabel value = new JLabel("0");
            value.setAlignmentX(Component.CENTER_ALIGNMENT);
            value.setFont(Tema.FONT.deriveFont(Font.BOLD, 32f));
            value.setForeground(index == 0 ? Color.WHITE : Tema.TEKS);
            JLabel description = new JLabel(descriptions[index]);
            description.setAlignmentX(Component.CENTER_ALIGNMENT);
            description.setFont(Tema.FONT.deriveFont(11f));
            description.setForeground(index == 0 ? new Color(202, 222, 207) : Tema.TEKS_REDUP);
            metricValues[index] = value;
            card.add(label);
            card.add(javax.swing.Box.createVerticalStrut(6));
            card.add(value);
            card.add(javax.swing.Box.createVerticalStrut(4));
            card.add(description);
            metrics.add(card);
        }
        return metrics;
    }

    private KartuPanel createQueueCard() {
        KartuPanel card = new KartuPanel();
        card.setMinimumSize(new Dimension(360, 0));
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);
        JPanel filters = new JPanel(new GridLayout(1, 2, 8, 0));
        filters.setOpaque(false);
        InputModern.gaya(statusFilter);
        InputModern.gaya(riskFilter);
        filters.add(statusFilter);
        filters.add(riskFilter);
        TombolPrimer assign = new TombolPrimer("Tugaskan berikutnya");
        assign.addActionListener(event -> tugaskanBerikutnya());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(exportCsv);
        actions.add(assign);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(null);
        tableScroll.getViewport().setBackground(Tema.KARTU);
        hasil.setOpaque(false);
        hasil.add(tableScroll, "tabel");
        hasil.add(new EmptyState("Belum ada insiden",
                "Laporan baru akan muncul di antrean ini."), "kosong");
        notification.setFont(Tema.FONT.deriveFont(12f));
        notification.setForeground(Tema.TEKS_REDUP);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(toolbar, BorderLayout.NORTH);
        body.add(hasil, BorderLayout.CENTER);
        body.add(notification, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void refresh(int idToSelect) {
        sedangMemuat = true;
        tableModel.setRowCount(0);
        StatusInsiden status = selectedStatus();
        TingkatRisiko risk = selectedRisk();
        visibleIncidents = manager.filterInsiden(status, risk);
        exportCsv.setEnabled(!visibleIncidents.isEmpty());
        pengaturHasil.show(hasil, visibleIncidents.isEmpty() ? "kosong" : "tabel");
        int selectionRow = -1;
        for (int index = 0; index < visibleIncidents.size(); index++) {
            Insiden insiden = visibleIncidents.get(index);
            tableModel.addRow(new Object[]{
                insiden.getId(),
                insiden.getJudul(),
                labelKategori(insiden),
                insiden.getTingkatRisiko(),
                insiden.getSkorRisiko(),
                insiden.getStatus(),
                insiden.getAnalis() == null ? "-" : insiden.getAnalis().getNama()
            });
            if (insiden.getId() == idToSelect) {
                selectionRow = index;
            }
        }
        if (selectionRow >= 0) {
            selectedId = idToSelect;
            table.setRowSelectionInterval(selectionRow, selectionRow);
            detail.tampilkan(visibleIncidents.get(selectionRow));
        } else {
            selectedId = -1;
            table.clearSelection();
            detail.tampilkan(null);
        }
        sedangMemuat = false;
        perbaruiRingkasan();
        hasil.revalidate();
        hasil.repaint();
    }

    private void onRowSelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting() || sedangMemuat) {
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleIncidents.size()) {
            selectedId = -1;
            detail.tampilkan(null);
            return;
        }
        Insiden insiden = visibleIncidents.get(row);
        selectedId = insiden.getId();
        detail.tampilkan(insiden);
    }

    private StatusInsiden selectedStatus() {
        String value = (String) statusFilter.getSelectedItem();
        return value == null || value.startsWith("Semua") ? null : StatusInsiden.valueOf(value);
    }

    private TingkatRisiko selectedRisk() {
        String value = (String) riskFilter.getSelectedItem();
        return value == null || value.startsWith("Semua") ? null : TingkatRisiko.valueOf(value);
    }

    private void tugaskanBerikutnya() {
        try {
            Insiden insiden = manager.tugaskanInsidenBerikutnya();
            selectedId = insiden.getId();
            statusFilter.setSelectedIndex(0);
            riskFilter.setSelectedIndex(0);
            notification.setForeground(Tema.RISIKO_RENDAH);
            notification.setText("Insiden #" + insiden.getId() + " ditugaskan ke "
                    + insiden.getAnalis().getNama() + ".");
            refresh(insiden.getId());
            onChanged.run();
        } catch (InsidenTidakValidException | AnalisTidakTersediaException
                | TransisiStatusTidakValidException | IllegalStateException ex) {
            notification.setForeground(Tema.RISIKO_KRITIS);
            notification.setText(ex.getMessage());
            refresh();
        }
    }

    private void eksporCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("insiden.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            manager.eksporCsv(visibleIncidents, chooser.getSelectedFile().toPath());
            notification.setForeground(Tema.RISIKO_RENDAH);
            notification.setText("Daftar insiden berhasil diekspor.");
        } catch (EksporGagalException | IllegalArgumentException | IllegalStateException ex) {
            notification.setForeground(Tema.RISIKO_KRITIS);
            notification.setText(ex.getMessage());
        }
    }

    private void perbaruiRingkasan() {
        int menunggu = jumlah(StatusInsiden.DITRIAGE)
                + jumlah(StatusInsiden.DIESKALASI)
                + jumlah(StatusInsiden.DIBUKA_KEMBALI);
        int ditangani = jumlah(StatusInsiden.DITUGASKAN)
                + jumlah(StatusInsiden.DALAM_PENANGANAN)
                + jumlah(StatusInsiden.MENUNGGU_INFO);
        metricValues[0].setText(Integer.toString(menunggu));
        metricValues[1].setText(Integer.toString(ditangani));
        metricValues[2].setText(Integer.toString(jumlah(StatusInsiden.DIESKALASI)));
        metricValues[3].setText(Integer.toString(
                jumlah(StatusInsiden.SELESAI) + jumlah(StatusInsiden.DITUTUP)));
    }

    private int jumlah(StatusInsiden status) {
        return manager.filterInsiden(status, null).size();
    }

    private static String labelKategori(Insiden insiden) {
        return switch (insiden.getKategori()) {
            case MALWARE -> "Malware";
            case PHISHING -> "Phishing";
            case DDOS -> "DDoS";
            case KEBOCORAN_DATA -> "Kebocoran Data";
        };
    }
}
