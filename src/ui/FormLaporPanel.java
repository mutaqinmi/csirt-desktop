package ui;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Insiden;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

public class FormLaporPanel extends JPanel {

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color FOREGROUND = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color CARD = Color.WHITE;
    private static final Color BORDER = new Color(229, 231, 235);

    private final InsidenManager manager;
    private final JTextField reporterName = new JTextField();
    private final JTextField department = new JTextField();
    private final JComboBox<String> category = new JComboBox<>(
            new String[]{"Pilih kategori", "Malware", "Phishing", "DDoS", "Kebocoran Data"});
    private final JTextField title = new JTextField();
    private final JComboBox<String> impact = new JComboBox<>(
            new String[]{"Pilih nilai (1–5)", "1", "2", "3", "4", "5"});
    private final JComboBox<String> likelihood = new JComboBox<>(
            new String[]{"Pilih nilai (1–5)", "1", "2", "3", "4", "5"});
    private final JTextArea description = new JTextArea(4, 30);
    private final JPanel categoryFields = new JPanel(new GridBagLayout());
    private final Map<String, java.awt.Component> detailInputs = new LinkedHashMap<>();
    private final DefaultTableModel reportsModel = new DefaultTableModel(
            new Object[]{"ID", "Judul", "Kategori", "Risiko", "Skor", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public FormLaporPanel(InsidenManager manager) {
        super(new BorderLayout(0, 16));
        this.manager = manager;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 12, 12, 12));

        add(createHeading(), BorderLayout.NORTH);
        JTabbedPane pages = new JTabbedPane(SwingConstants.TOP);
        pages.addTab("Buat laporan", createFormPage());
        pages.addTab("Laporan saya", createReportPage());
        pages.addChangeListener(event -> muatLaporanSaya());
        add(pages, BorderLayout.CENTER);

        category.addActionListener(event -> muatDetailKategori());
        muatDetailKategori();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);

        JLabel titleLabel = new JLabel("Ruang Pelapor");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        titleLabel.setForeground(FOREGROUND);

        JLabel descriptionLabel = new JLabel(
                "Laporkan insiden dan pantau status laporan Anda.");
        descriptionLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        descriptionLabel.setForeground(MUTED);

        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(descriptionLabel, BorderLayout.CENTER);
        return heading;
    }

    private JScrollPane createFormPage() {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(18, 20, 16, 20)));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(0, 0, 11, 12);
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        addField(fields, constraints, 0, "Nama pelapor", reporterName);
        addField(fields, constraints, 1, "Departemen", department);
        addField(fields, constraints, 2, "Kategori ancaman", category);
        addField(fields, constraints, 3, "Judul insiden", title);
        addField(fields, constraints, 4, "Dampak", impact);
        addField(fields, constraints, 5, "Kemungkinan", likelihood);

        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        addField(fields, constraints, 6, "Deskripsi", new JScrollPane(description));
        categoryFields.setOpaque(false);
        addField(fields, constraints, 7, "Detail kategori", categoryFields);
        constraints.gridx = 1;
        constraints.gridy = 8;
        constraints.gridwidth = 1;
        constraints.weightx = 1;
        constraints.weighty = 1;
        fields.add(Box.createVerticalGlue(), constraints);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        JLabel note = new JLabel("Kolom detail menyesuaikan kategori insiden.");
        note.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        note.setForeground(MUTED);
        JButton submit = new JButton("Kirim laporan");
        submit.setPreferredSize(new java.awt.Dimension(150, 38));
        submit.addActionListener(event -> kirimLaporan());
        footer.add(note, BorderLayout.CENTER);
        footer.add(submit, BorderLayout.EAST);

        card.add(fields, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return new JScrollPane(card);
    }

    private JScrollPane createReportPage() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));

        JLabel note = new JLabel(
                "Daftar difilter memakai nama pelapor dari tab Buat laporan.");
        note.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        note.setForeground(MUTED);
        JTable table = new JTable(reportsModel);
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        card.add(note, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return new JScrollPane(card);
    }

    private void addField(
            JPanel fields, GridBagConstraints constraints, int row, String labelText,
            java.awt.Component input) {
        JLabel label = new JLabel(labelText);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        label.setForeground(FOREGROUND);

        constraints.gridy = row;
        constraints.gridx = 0;
        constraints.weightx = 0;
        constraints.weighty = 0;
        constraints.gridwidth = 1;
        fields.add(label, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.gridwidth = 2;
        fields.add(input, constraints);
    }

    private void muatDetailKategori() {
        categoryFields.removeAll();
        detailInputs.clear();
        KategoriAncaman selected = kategoriTerpilih();
        if (selected != null) {
            switch (selected) {
                case MALWARE -> {
                    tambahInputAngka("jumlahPerangkatTerinfeksi", "Perangkat terinfeksi");
                    tambahInputBoolean("ransomware", "Ransomware");
                }
                case PHISHING -> {
                    tambahInputTeks("emailPengirim", "Email pengirim");
                    tambahInputBoolean("kredensialTerkirim", "Kredensial sudah terkirim");
                }
                case DDOS -> {
                    tambahInputAngka("trafikPuncakMbps", "Trafik puncak (Mbps)");
                    tambahInputAngka("durasiMenit", "Durasi (menit)");
                }
                case KEBOCORAN_DATA -> {
                    tambahInputAngka("jumlahRecordBocor", "Jumlah record bocor");
                    tambahInputBoolean("dataSensitif", "Mengandung data sensitif");
                }
            }
        } else {
            JLabel hint = new JLabel("Pilih kategori untuk mengisi detail yang diperlukan.");
            hint.setForeground(MUTED);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = 0;
            constraints.gridwidth = 2;
            constraints.anchor = GridBagConstraints.WEST;
            categoryFields.add(hint, constraints);
        }
        categoryFields.revalidate();
        categoryFields.repaint();
    }

    private void tambahInputAngka(String key, String label) {
        tambahInput(key, label, new JTextField());
    }

    private void tambahInputTeks(String key, String label) {
        tambahInput(key, label, new JTextField());
    }

    private void tambahInputBoolean(String key, String label) {
        tambahInput(key, label, new JCheckBox(label));
    }

    private void tambahInput(String key, String labelText, java.awt.Component input) {
        int row = detailInputs.size();
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.insets = new Insets(3, 0, 3, 10);
        constraints.anchor = GridBagConstraints.WEST;
        if (!(input instanceof JCheckBox)) {
            JLabel label = new JLabel(labelText);
            label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            label.setForeground(FOREGROUND);
            constraints.gridx = 0;
            constraints.weightx = 0;
            categoryFields.add(label, constraints);
        }
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        if (input instanceof JCheckBox checkBox) {
            constraints.gridwidth = 2;
            categoryFields.add(checkBox, constraints);
        } else {
            categoryFields.add(input, constraints);
        }
        detailInputs.put(key, input);
    }

    private void kirimLaporan() {
        try {
            KategoriAncaman kategori = kategoriTerpilih();
            if (kategori == null) {
                throw new InsidenTidakValidException("Kategori ancaman wajib dipilih.");
            }
            Pelapor pelapor = new Pelapor(0, reporterName.getText(), department.getText());
            FormLaporan form = new FormLaporan(
                    kategori,
                    title.getText(),
                    description.getText(),
                    nilaiPilihan(impact, "Dampak"),
                    nilaiPilihan(likelihood, "Kemungkinan"),
                    bacaDetail());
            Insiden insiden = manager.laporInsiden(form, pelapor);
            JOptionPane.showMessageDialog(
                    this,
                    "Laporan berhasil dikirim.\nID: " + insiden.getId()
                    + "\nRisiko: " + insiden.getTingkatRisiko()
                    + " (skor " + insiden.getSkorRisiko() + ")",
                    "Laporan berhasil",
                    JOptionPane.INFORMATION_MESSAGE);
            muatLaporanSaya();
        } catch (InsidenTidakValidException | TransisiStatusTidakValidException
                | IllegalStateException ex) {
            JOptionPane.showMessageDialog(
                    this, ex.getMessage(), "Laporan gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Map<String, String> bacaDetail() {
        Map<String, String> detail = new LinkedHashMap<>();
        detailInputs.forEach((key, input) -> {
            if (input instanceof JCheckBox checkBox) {
                detail.put(key, Boolean.toString(checkBox.isSelected()));
            } else if (input instanceof JTextField textField) {
                detail.put(key, textField.getText());
            }
        });
        return detail;
    }

    private static int nilaiPilihan(JComboBox<String> comboBox, String nama)
            throws InsidenTidakValidException {
        Object value = comboBox.getSelectedItem();
        if (value == null || comboBox.getSelectedIndex() == 0) {
            throw new InsidenTidakValidException(nama + " wajib dipilih.");
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            throw new InsidenTidakValidException(nama + " harus bernilai 1 sampai 5.");
        }
    }

    private KategoriAncaman kategoriTerpilih() {
        int index = category.getSelectedIndex();
        if (index <= 0) {
            return null;
        }
        return KategoriAncaman.values()[index - 1];
    }

    private void muatLaporanSaya() {
        String nama = reporterName.getText().trim();
        reportsModel.setRowCount(0);
        if (nama.isEmpty()) {
            return;
        }
        try {
            for (Insiden insiden : manager.filterInsiden(null, null)) {
                if (insiden.getPelapor().getNama().equalsIgnoreCase(nama)) {
                    reportsModel.addRow(new Object[]{
                        insiden.getId(),
                        insiden.getJudul(),
                        insiden.getKategori(),
                        insiden.getTingkatRisiko(),
                        insiden.getSkorRisiko(),
                        insiden.getStatus()
                    });
                }
            }
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(
                    this, ex.getMessage(), "Gagal memuat laporan", JOptionPane.ERROR_MESSAGE);
        }
    }
}
