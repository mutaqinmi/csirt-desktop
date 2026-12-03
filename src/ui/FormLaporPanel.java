package ui;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Insiden;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import ui.komponen.KartuPanel;
import ui.komponen.InputModern;
import ui.komponen.TombolPrimer;

public class FormLaporPanel extends JPanel {

    private final InsidenManager manager;
    private final Consumer<String> onSubmitted;
    private final Pelapor pelaporAktif;
    private final JTextField namaPelapor = new JTextField();
    private final JTextField departemen = new JTextField();
    private final JComboBox<String> kategori = new JComboBox<>(
            new String[]{"Pilih kategori", "Malware", "Phishing", "DDoS", "Kebocoran Data"});
    private final JTextField judul = new JTextField();
    private final JComboBox<String> dampak = new JComboBox<>(
            new String[]{"Pilih nilai", "1", "2", "3", "4", "5"});
    private final JComboBox<String> kemungkinan = new JComboBox<>(
            new String[]{"Pilih nilai", "1", "2", "3", "4", "5"});
    private final JTextArea deskripsi = new JTextArea(4, 30);
    private final JPanel categoryFields = new JPanel(new GridBagLayout());
    private final Map<String, Component> detailInputs = new LinkedHashMap<>();
    private final JLabel notification = new JLabel(" ");

    public FormLaporPanel(InsidenManager manager, Consumer<String> onSubmitted) {
        this(manager, onSubmitted, null);
    }

    public FormLaporPanel(
            InsidenManager manager, Consumer<String> onSubmitted, Pelapor pelaporAktif) {
        super(new BorderLayout(0, 20));
        this.manager = Objects.requireNonNull(manager);
        this.onSubmitted = Objects.requireNonNull(onSubmitted);
        this.pelaporAktif = pelaporAktif;
        setOpaque(false);
        InputModern.gaya(namaPelapor);
        InputModern.gaya(departemen);
        if (pelaporAktif != null) {
            namaPelapor.setText(pelaporAktif.getNama());
            namaPelapor.setEditable(false);
            departemen.setText(pelaporAktif.getDepartemen());
            departemen.setEditable(false);
        }
        InputModern.gaya(kategori);
        InputModern.gaya(judul);
        InputModern.gaya(dampak);
        InputModern.gaya(kemungkinan);
        InputModern.gaya(deskripsi);

        add(createHeading(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);
        kategori.addActionListener(event -> muatDetailKategori());
        muatDetailKategori();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Buat Laporan");
        title.setFont(Tema.judulFont(32));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Laporkan insiden agar dapat segera ditinjau oleh Petugas SOC.");
        subtitle.setFont(Tema.FONT.deriveFont(14f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);
        return heading;
    }

    private JScrollPane createBody() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(createFormCard());
        body.add(Box.createVerticalStrut(18));
        body.add(createCategoryCard());

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private KartuPanel createFormCard() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(0, 0, 16, 16);
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        tambahField(card, constraints, 0, 0, "Nama pelapor", namaPelapor);
        tambahField(card, constraints, 0, 1, "Departemen", departemen);
        tambahField(card, constraints, 1, 0, "Kategori ancaman", kategori);
        tambahField(card, constraints, 1, 1, "Judul insiden", judul);
        tambahField(card, constraints, 2, 0, "Dampak", dampak);
        tambahField(card, constraints, 2, 1, "Kemungkinan", kemungkinan);

        deskripsi.setLineWrap(true);
        deskripsi.setWrapStyleWord(true);
        deskripsi.setFont(Tema.FONT);
        deskripsi.setForeground(Tema.TEKS);
        deskripsi.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane descriptionScroll = new JScrollPane(deskripsi);
        descriptionScroll.setBorder(InputModern.batas(deskripsi, 12));
        deskripsi.setOpaque(false);
        descriptionScroll.setOpaque(false);
        descriptionScroll.setPreferredSize(new java.awt.Dimension(400, 96));
        descriptionScroll.setMinimumSize(new java.awt.Dimension(100, 96));
        descriptionScroll.getViewport().setOpaque(false);
        constraints.gridx = 0;
        constraints.gridy = 3;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(0, 0, 0, 16);
        card.add(fieldWithLabel("Deskripsi", descriptionScroll), constraints);
        constraints.gridx = 0;
        constraints.gridy = 4;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        constraints.weighty = 0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(16, 0, 0, 16);
        card.add(createSubmitFooter(), constraints);
        return card;
    }

    private KartuPanel createCategoryCard() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 12));
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        JLabel title = new JLabel("Detail kategori");
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 16f));
        title.setForeground(Tema.TEKS);
        JLabel hint = new JLabel("Lengkapi detail yang sesuai dengan kategori insiden.");
        hint.setFont(Tema.FONT.deriveFont(12f));
        hint.setForeground(Tema.TEKS_REDUP);
        header.add(title, BorderLayout.NORTH);
        header.add(hint, BorderLayout.CENTER);

        categoryFields.setOpaque(false);
        card.add(header, BorderLayout.NORTH);
        card.add(categoryFields, BorderLayout.CENTER);
        return card;
    }

    private JPanel createSubmitFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        notification.setFont(Tema.FONT.deriveFont(13f));
        notification.setForeground(Tema.TEKS_REDUP);
        JButton submit = new TombolPrimer("Kirim laporan");
        submit.addActionListener(event -> kirimLaporan());
        footer.add(notification, BorderLayout.CENTER);
        footer.add(submit, BorderLayout.EAST);
        return footer;
    }

    private static void tambahField(
            JPanel panel, GridBagConstraints constraints, int row, int column,
            String label, Component input) {
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.gridwidth = 1;
        constraints.weightx = 1;
        constraints.insets = new Insets(0, 0, 16, 16);
        if (input instanceof JTextField textField) {
            InputModern.gaya(textField);
        } else if (input instanceof JComboBox<?> comboBox) {
            InputModern.gaya(comboBox);
        }
        panel.add(fieldWithLabel(label, input), constraints);
    }

    private static JPanel fieldWithLabel(String teks, Component input) {
        JPanel field = new JPanel(new BorderLayout(0, 7));
        field.setOpaque(false);
        JLabel label = new JLabel(teks);
        label.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        label.setForeground(Tema.TEKS);
        field.add(label, BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        return field;
    }

    private void muatDetailKategori() {
        categoryFields.removeAll();
        detailInputs.clear();
        KategoriAncaman terpilih = kategoriTerpilih();
        if (terpilih == null) {
            JLabel petunjuk = new JLabel("Pilih kategori untuk menampilkan detail yang diperlukan.");
            petunjuk.setForeground(Tema.TEKS_REDUP);
            categoryFields.add(petunjuk);
        } else {
            switch (terpilih) {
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

    private void tambahInputBoolean(String key, String teks) {
        JCheckBox checkBox = new JCheckBox(teks);
        checkBox.setOpaque(false);
        checkBox.setFont(Tema.FONT);
        checkBox.setForeground(Tema.TEKS);
        tambahInput(key, teks, checkBox);
    }

    private void tambahInput(String key, String label, Component input) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = detailInputs.size();
        constraints.insets = new Insets(4, 0, 4, 16);
        constraints.anchor = GridBagConstraints.WEST;
        if (input instanceof JCheckBox) {
            constraints.gridx = 0;
            constraints.gridwidth = 2;
            categoryFields.add(input, constraints);
        } else {
            constraints.gridx = 0;
            constraints.gridwidth = 1;
            JLabel labelComponent = new JLabel(label);
            labelComponent.setFont(Tema.FONT.deriveFont(13f));
            labelComponent.setForeground(Tema.TEKS_REDUP);
            categoryFields.add(labelComponent, constraints);
            constraints.gridx = 1;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            categoryFields.add(input, constraints);
            styleInput(input);
        }
        detailInputs.put(key, input);
    }

    private void kirimLaporan() {
        try {
            KategoriAncaman jenisKategori = kategoriTerpilih();
            if (jenisKategori == null) {
                throw new InsidenTidakValidException("Kategori ancaman wajib dipilih.");
            }
            Pelapor pelapor = pelaporAktif == null
                    ? new Pelapor(0, namaPelapor.getText(), departemen.getText())
                    : pelaporAktif;
            FormLaporan form = new FormLaporan(
                    jenisKategori,
                    judul.getText(),
                    deskripsi.getText(),
                    nilaiPilihan(dampak, "Dampak"),
                    nilaiPilihan(kemungkinan, "Kemungkinan"),
                    bacaDetail());
            Insiden insiden = manager.laporInsiden(form, pelapor);
            notification.setForeground(Tema.RISIKO_RENDAH);
            notification.setText("Laporan #" + insiden.getId() + " terkirim - "
                    + insiden.getTingkatRisiko() + ", skor " + insiden.getSkorRisiko() + ".");
            onSubmitted.accept(pelapor.getNama());
        } catch (InsidenTidakValidException | TransisiStatusTidakValidException
                | IllegalStateException ex) {
            notification.setForeground(Tema.RISIKO_KRITIS);
            notification.setText(ex.getMessage());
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

    private static int nilaiPilihan(JComboBox<String> pilihan, String nama)
            throws InsidenTidakValidException {
        Object value = pilihan.getSelectedItem();
        if (value == null || pilihan.getSelectedIndex() == 0) {
            throw new InsidenTidakValidException(nama + " wajib dipilih.");
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            throw new InsidenTidakValidException(nama + " harus bernilai 1 sampai 5.");
        }
    }

    private KategoriAncaman kategoriTerpilih() {
        int index = kategori.getSelectedIndex();
        return index <= 0 ? null : KategoriAncaman.values()[index - 1];
    }

    private static void styleInput(Component component) {
        if (component instanceof JTextField textField) {
            InputModern.gaya(textField);
        } else if (component instanceof JComboBox<?> comboBox) {
            InputModern.gaya(comboBox);
        }
    }
}
