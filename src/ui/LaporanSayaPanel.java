package ui;

import cyberrespond.model.Insiden;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ui.komponen.KartuPanel;
import ui.komponen.EmptyState;
import ui.komponen.InputModern;
import ui.komponen.TabelModern;
import ui.komponen.TombolSekunder;

public class LaporanSayaPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_WAKTU
            = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id"));

    private final InsidenManager manager;
    private final JTextField pencarian = new JTextField();
    private final JPanel hasil = new JPanel(new CardLayout());
    private final CardLayout pengaturHasil = (CardLayout) hasil.getLayout();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Judul", "Kategori", "Risiko", "Status", "Waktu laporan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Integer.class;
                case 3 -> cyberrespond.model.TingkatRisiko.class;
                case 4 -> cyberrespond.model.StatusInsiden.class;
                default -> String.class;
            };
        }
    };
    private final TabelModern tabel = new TabelModern(model);

    public LaporanSayaPanel(InsidenManager manager) {
        super(new BorderLayout(0, 20));
        this.manager = manager;
        setOpaque(false);
        InputModern.gaya(pencarian);
        add(createHeading(), BorderLayout.NORTH);
        add(createTableCard(), BorderLayout.CENTER);

        pencarian.addActionListener(event -> refresh());
        refresh();
    }

    public void cariNama(String nama) {
        pencarian.setText(nama == null ? "" : nama);
        refresh();
    }

    public void refresh() {
        model.setRowCount(0);
        String query = pencarian.getText().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            tampilkanKosong("Cari laporan Anda", "Masukkan nama pelapor untuk melihat hasil.");
            return;
        }

        for (Insiden insiden : manager.filterInsiden(null, null)) {
            if (insiden.getPelapor().getNama().toLowerCase(Locale.ROOT).contains(query)) {
                model.addRow(new Object[]{
                    insiden.getId(),
                    insiden.getJudul(),
                    labelKategori(insiden),
                    insiden.getTingkatRisiko(),
                    insiden.getStatus(),
                    insiden.getWaktuLapor().format(FORMAT_WAKTU)
                });
            }
        }
        if (model.getRowCount() == 0) {
            tampilkanKosong("Laporan tidak ditemukan",
                    "Coba periksa kembali nama pelapor yang dicari.");
        } else {
            pengaturHasil.show(hasil, "tabel");
        }
    }

    private void tampilkanKosong(String judul, String keterangan) {
        hasil.remove(hasil.getComponentCount() - 1);
        hasil.add(new EmptyState(judul, keterangan), "kosong");
        pengaturHasil.show(hasil, "kosong");
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Laporan Saya");
        title.setFont(Tema.judulFont(32));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Cari dan pantau status laporan berdasarkan nama pelapor.");
        subtitle.setFont(Tema.FONT.deriveFont(14f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        heading.add(title);
        heading.add(subtitle);
        return heading;
    }

    private JPanel createTableCard() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 16));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JLabel label = new JLabel("Nama pelapor");
        label.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        label.setForeground(Tema.TEKS);
        InputModern.gaya(pencarian);
        pencarian.putClientProperty("JTextField.placeholderText", "Ketik nama untuk mencari");
        TombolSekunder cari = new TombolSekunder("Cari");
        cari.addActionListener(event -> refresh());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(cari);

        JPanel searchArea = new JPanel(new BorderLayout(8, 6));
        searchArea.setOpaque(false);
        searchArea.add(label, BorderLayout.NORTH);
        searchArea.add(pencarian, BorderLayout.CENTER);
        toolbar.add(searchArea, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        tabel.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Tema.KARTU);
        hasil.setOpaque(false);
        hasil.add(scroll, "tabel");
        hasil.add(new EmptyState("Cari laporan Anda",
                "Masukkan nama pelapor untuk melihat hasil."), "kosong");

        card.add(toolbar, BorderLayout.NORTH);
        card.add(hasil, BorderLayout.CENTER);
        return card;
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
