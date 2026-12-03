package ui;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Aksi;
import cyberrespond.model.Insiden;
import cyberrespond.model.Pelapor;
import cyberrespond.model.RiwayatPenanganan;
import cyberrespond.model.StatusInsiden;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import ui.komponen.Badge;
import ui.komponen.EmptyState;
import ui.komponen.InputModern;
import ui.komponen.KartuPanel;
import ui.komponen.PanelScrollable;
import ui.komponen.TabelModern;
import ui.komponen.TombolPrimer;
import ui.komponen.TombolSekunder;

public class LaporanSayaPanel extends HalamanPanel {

    private static final DateTimeFormatter FORMAT_WAKTU
            = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id"));

    private final InsidenManager manager;
    private final Pelapor pelaporAktif;
    private final Runnable onChanged;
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
                case 4 -> StatusInsiden.class;
                default -> String.class;
            };
        }
    };
    private final TabelModern tabel = new TabelModern(model);
    private final JLabel labelDetail = new JLabel("Detail laporan");
    private final JTextArea judulDetail = new JTextArea(2, 24);
    private final JLabel subjudulDetail = new JLabel("Pilih laporan untuk melihat detailnya.");
    private final JPanel lencana = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
    private final JLabel skor = new JLabel("-");
    private final JLabel analis = new JLabel("-");
    private final JLabel dilaporkan = new JLabel("-");
    private final JTextArea jawaban = new JTextArea(3, 24);
    private final JLabel notifikasi = new JLabel(" ");
    private final JButton balas = new TombolPrimer("Kirim balasan");
    private final JButton setuju = new TombolSekunder("Konfirmasi selesai");
    private final JButton tolak = new TombolSekunder("Belum selesai");
    private final JPanel detailIsi = new JPanel(new CardLayout());
    private final CardLayout pengaturDetail = (CardLayout) detailIsi.getLayout();
    private final JPanel detailView = new JPanel(new BorderLayout());
    private EmptyState stateKosong;
    private List<Insiden> laporan = List.of();
    private Insiden terpilih;
    private boolean sedangMemuat;

    public LaporanSayaPanel(InsidenManager manager) {
        this(manager, null, () -> {
        });
    }

    public LaporanSayaPanel(InsidenManager manager, Pelapor pelaporAktif, Runnable onChanged) {
        super("Laporan Saya", "Pantau detail, riwayat, dan tindak lanjut laporan Anda.");
        this.manager = Objects.requireNonNull(manager);
        this.pelaporAktif = pelaporAktif;
        this.onChanged = Objects.requireNonNull(onChanged);
        setOpaque(false);
        InputModern.gaya(pencarian);
        pencarian.putClientProperty("JTextField.placeholderText", "Ketik nama untuk mencari");
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.aturLebarKolom(56, 220, 115, 100, 145, 150);
        labelDetail.setFont(Tema.judulFont(21));
        labelDetail.setForeground(Tema.AKSEN_GELAP);
        judulDetail.setEditable(false);
        judulDetail.setLineWrap(true);
        judulDetail.setWrapStyleWord(true);
        judulDetail.setOpaque(false);
        judulDetail.setBorder(BorderFactory.createEmptyBorder());
        judulDetail.setFont(Tema.judulFont(28));
        judulDetail.setForeground(Tema.TEKS);
        subjudulDetail.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        subjudulDetail.setForeground(Tema.TEKS_REDUP);
        lencana.setOpaque(false);
        aturGayaNilai(skor);
        aturGayaNilai(analis);
        aturGayaNilai(dilaporkan);
        notifikasi.setFont(Tema.FONT.deriveFont(12f));
        notifikasi.setForeground(Tema.TEKS_REDUP);
        jawaban.setLineWrap(true);
        jawaban.setWrapStyleWord(true);
        jawaban.setFont(Tema.FONT.deriveFont(13f));
        jawaban.setForeground(Tema.TEKS);
        jawaban.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
        jawaban.putClientProperty("JTextArea.placeholderText", "Jawaban atau alasan penolakan");

        setIsi(createMainContent());
        pencarian.addActionListener(event -> refresh());
        tabel.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !sedangMemuat) {
                tampilkanPilihan();
            }
        });
        balas.addActionListener(event -> jalankanBalasan());
        setuju.addActionListener(event -> jalankanKonfirmasi(true));
        tolak.addActionListener(event -> jalankanKonfirmasi(false));
        refresh();
        if (pelaporAktif != null) {
            cariNama(pelaporAktif.getNama());
        }
    }

    public void cariNama(String nama) {
        pencarian.setText(nama == null ? "" : nama);
        refresh();
    }

    public void refresh() {
        refresh(terpilih == null ? -1 : terpilih.getId());
    }

    public void pilihInsiden(int idInsiden) {
        if (pelaporAktif == null) {
            throw new IllegalStateException("Pelapor aktif diperlukan untuk membuka notifikasi.");
        }
        pencarian.setText(pelaporAktif.getNama());
        refresh(idInsiden);
    }

    private void refresh(int idTerpilih) {
        model.setRowCount(0);
        laporan = List.of();
        String query = pencarian.getText().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            tampilkanKosong("Cari laporan Anda", "Masukkan nama pelapor untuk melihat hasil.");
            tampilkanDetail(null);
            return;
        }

        laporan = manager.filterInsiden(null, null).stream()
                .filter(insiden -> insiden.getPelapor().getNama()
                        .toLowerCase(Locale.ROOT).contains(query))
                .toList();
        sedangMemuat = true;
        for (Insiden insiden : laporan) {
            model.addRow(new Object[]{
                insiden.getId(),
                insiden.getJudul(),
                labelKategori(insiden),
                insiden.getTingkatRisiko(),
                insiden.getStatus(),
                insiden.getWaktuLapor().format(FORMAT_WAKTU)
            });
        }
        if (model.getRowCount() == 0) {
            tampilkanKosong("Laporan tidak ditemukan",
                    "Coba periksa kembali nama pelapor yang dicari.");
            tampilkanDetail(null);
        } else {
            pengaturHasil.show(hasil, "tabel");
            int row = cariBaris(idTerpilih);
            if (row < 0 && pelaporAktif != null && idTerpilih < 0) {
                row = 0;
            }
            if (row >= 0) {
                tabel.setRowSelectionInterval(row, row);
                tabel.scrollRectToVisible(tabel.getCellRect(row, 0, true));
                tampilkanDetail(laporan.get(row));
            } else {
                tampilkanDetail(null);
            }
        }
        sedangMemuat = false;
    }

    private JPanel createMainContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints kiri = new GridBagConstraints();
        kiri.gridx = 0;
        kiri.gridy = 0;
        kiri.weightx = 0.62;
        kiri.weighty = 1;
        kiri.fill = GridBagConstraints.BOTH;
        kiri.insets = new Insets(0, 0, 0, 20);
        content.add(createTableCard(), kiri);
        GridBagConstraints kanan = new GridBagConstraints();
        kanan.gridx = 1;
        kanan.gridy = 0;
        kanan.weightx = 0.38;
        kanan.weighty = 1;
        kanan.fill = GridBagConstraints.BOTH;
        KartuPanel detailCard = createDetailCard();
        detailCard.setMinimumSize(new Dimension(380, 0));
        content.add(detailCard, kanan);
        return content;
    }

    private KartuPanel createTableCard() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JLabel label = new JLabel("Nama pelapor");
        label.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        label.setForeground(Tema.TEKS);
        JButton cari = new TombolSekunder("Cari");
        int tinggiInput = pencarian.getPreferredSize().height;
        cari.setPreferredSize(new Dimension(cari.getPreferredSize().width, tinggiInput));
        cari.setMinimumSize(new Dimension(cari.getMinimumSize().width, tinggiInput));
        cari.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggiInput));
        cari.addActionListener(event -> refresh());
        JPanel barisPencarian = new JPanel(new BorderLayout(8, 0));
        barisPencarian.setOpaque(false);
        barisPencarian.add(pencarian, BorderLayout.CENTER);
        barisPencarian.add(cari, BorderLayout.EAST);
        JPanel searchArea = new JPanel(new BorderLayout(0, 6));
        searchArea.setOpaque(false);
        searchArea.add(label, BorderLayout.NORTH);
        searchArea.add(barisPencarian, BorderLayout.CENTER);
        toolbar.add(searchArea, BorderLayout.CENTER);

        JScrollPane tableScroll = new JScrollPane(tabel);
        tableScroll.setBorder(null);
        tableScroll.getViewport().setBackground(Tema.KARTU);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        hasil.setOpaque(false);
        hasil.add(tableScroll, "tabel");
        stateKosong = new EmptyState("Cari laporan Anda",
                "Masukkan nama pelapor untuk melihat hasil.");
        hasil.add(stateKosong, "kosong");
        card.add(toolbar, BorderLayout.NORTH);
        card.add(hasil, BorderLayout.CENTER);
        return card;
    }

    private KartuPanel createDetailCard() {
        KartuPanel card = new KartuPanel();
        card.setPreferredSize(new Dimension(410, 0));
        card.setMinimumSize(new Dimension(380, 0));
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        detailView.setOpaque(false);
        aturTombol(balas);
        aturTombol(setuju);
        aturTombol(tolak);
        detailIsi.setOpaque(false);
        detailIsi.add(new EmptyState("Pilih laporan", "Detail laporan terpilih akan tampil di sini."),
                "kosong");
        detailIsi.add(detailView, "detail");
        card.add(detailIsi, BorderLayout.CENTER);
        aturKontrol();
        return card;
    }

    private JScrollPane buatDetailView(Insiden insiden) {
        PanelScrollable isiDetail = new PanelScrollable();
        isiDetail.setOpaque(false);
        isiDetail.setLayout(new javax.swing.BoxLayout(
                isiDetail, javax.swing.BoxLayout.Y_AXIS));
        tambahIsi(isiDetail, labelDetail, 8);
        tambahIsi(isiDetail, judulDetail, 3);
        tambahIsi(isiDetail, subjudulDetail, 8);
        tambahIsi(isiDetail, lencana, 12);
        tambahIsi(isiDetail, pemisah(), 10);
        tambahIsi(isiDetail, buatMetadata(), 12);
        tambahIsi(isiDetail, pemisah(), 10);
        tambahIsi(isiDetail, judulBagian("RIWAYAT PENANGANAN"), 6);
        tambahIsi(isiDetail, buatTimeline(insiden), 10);
        tambahIsi(isiDetail, pemisah(), 10);
        tambahIsi(isiDetail, judulBagian("PERTANYAAN DARI SOC"), 6);
        tambahIsi(isiDetail, buatKotakPertanyaan(pertanyaanTerakhir(insiden)), 12);
        tambahIsi(isiDetail, judulBagian("JAWABAN ANDA"), 6);
        tambahIsi(isiDetail, buatInputJawaban(), 8);
        tambahIsi(isiDetail, balas, 10);

        JPanel tindakanKonfirmasi = new JPanel(new GridLayout(1, 2, 8, 0));
        tindakanKonfirmasi.setOpaque(false);
        tindakanKonfirmasi.add(setuju);
        tindakanKonfirmasi.add(tolak);
        tambahIsi(isiDetail, tindakanKonfirmasi, 6);
        tambahIsi(isiDetail, notifikasi, 4);

        JScrollPane scroll = new JScrollPane(isiDetail);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        return scroll;
    }

    private JPanel buatMetadata() {
        JPanel metadata = new JPanel(new GridBagLayout());
        metadata.setOpaque(false);
        tambahMetadata(metadata, 0, "Skor risiko", skor);
        tambahMetadata(metadata, 1, "Analis", analis);
        tambahMetadata(metadata, 2, "Dilaporkan", dilaporkan);
        return metadata;
    }

    private static void tambahMetadata(JPanel panel, int baris, String label, JLabel nilai) {
        JLabel keterangan = new JLabel(label);
        keterangan.setFont(Tema.FONT.deriveFont(13f));
        keterangan.setForeground(Tema.TEKS);
        GridBagConstraints kiri = new GridBagConstraints();
        kiri.gridx = 0;
        kiri.gridy = baris;
        kiri.anchor = GridBagConstraints.NORTHWEST;
        kiri.insets = new Insets(3, 0, 3, 12);
        panel.add(keterangan, kiri);
        GridBagConstraints kanan = new GridBagConstraints();
        kanan.gridx = 1;
        kanan.gridy = baris;
        kanan.weightx = 1;
        kanan.fill = GridBagConstraints.HORIZONTAL;
        kanan.anchor = GridBagConstraints.NORTHWEST;
        kanan.insets = new Insets(3, 0, 3, 0);
        panel.add(nilai, kanan);
    }

    private static JPanel buatTimeline(Insiden insiden) {
        JPanel timeline = new JPanel();
        timeline.setOpaque(false);
        timeline.setLayout(new javax.swing.BoxLayout(
                timeline, javax.swing.BoxLayout.Y_AXIS));
        List<RiwayatPenanganan> entri = insiden.getRiwayat();
        for (int index = 0; index < entri.size(); index++) {
            RiwayatPenanganan riwayat = entri.get(index);
            String teks = riwayat.getWaktu().format(FORMAT_WAKTU) + " · "
                    + riwayat.getAktor() + " — " + riwayat.getCatatan()
                    + " (" + riwayat.getStatusBaru() + ")";
            int jumlahBaris = Math.max(2, (teks.length() + 34) / 35);
            JTextArea uraian = new JTextArea(teks, jumlahBaris, 20);
            uraian.setEditable(false);
            uraian.setLineWrap(true);
            uraian.setWrapStyleWord(true);
            uraian.setOpaque(false);
            uraian.setBorder(BorderFactory.createEmptyBorder());
            uraian.setFont(Tema.FONT.deriveFont(13f));
            uraian.setForeground(Tema.TEKS);
            JPanel baris = new JPanel(new GridBagLayout());
            baris.setOpaque(false);
            GridBagConstraints tanda = new GridBagConstraints();
            tanda.gridx = 0;
            tanda.gridy = 0;
            tanda.fill = GridBagConstraints.VERTICAL;
            tanda.anchor = GridBagConstraints.NORTH;
            tanda.insets = new Insets(3, 0, 0, 10);
            baris.add(new PenandaLinimasa(index == entri.size() - 1), tanda);
            GridBagConstraints batasUraian = new GridBagConstraints();
            batasUraian.gridx = 1;
            batasUraian.gridy = 0;
            batasUraian.weightx = 1;
            batasUraian.fill = GridBagConstraints.HORIZONTAL;
            batasUraian.anchor = GridBagConstraints.NORTHWEST;
            baris.add(uraian, batasUraian);
            tambahIsi(timeline, baris, 5);
        }
        if (entri.isEmpty()) {
            JLabel kosong = new JLabel("Belum ada riwayat penanganan.");
            kosong.setForeground(Tema.TEKS_REDUP);
            timeline.add(kosong);
        }
        return timeline;
    }

    private static JTextArea buatKotakPertanyaan(String teks) {
        int jumlahBaris = Math.max(2, (teks.length() + 34) / 35);
        JTextArea kotak = new JTextArea(teks, jumlahBaris, 20);
        kotak.setEditable(false);
        kotak.setLineWrap(true);
        kotak.setWrapStyleWord(true);
        kotak.setOpaque(true);
        kotak.setBackground(new Color(255, 247, 214));
        kotak.setForeground(new Color(91, 77, 36));
        kotak.setFont(Tema.FONT.deriveFont(13f));
        kotak.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(248, 224, 143)),
                BorderFactory.createEmptyBorder(9, 10, 9, 10)));
        return kotak;
    }

    private JScrollPane buatInputJawaban() {
        JScrollPane input = new JScrollPane(jawaban);
        input.setPreferredSize(new Dimension(300, 58));
        input.setMinimumSize(new Dimension(80, 58));
        input.setBorder(InputModern.batas(jawaban, 12));
        input.setOpaque(false);
        input.getViewport().setOpaque(false);
        input.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        input.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        return input;
    }

    private static JLabel judulBagian(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(Tema.FONT.deriveFont(Font.BOLD, 11f));
        label.setForeground(Tema.TEKS_REDUP);
        return label;
    }

    private static JSeparator pemisah() {
        JSeparator separator = new JSeparator();
        separator.setForeground(Tema.GARIS);
        return separator;
    }

    private static void tambahIsi(JPanel panel, Component isi, int jarak) {
        if (isi instanceof JComponent swing) {
            swing.setAlignmentX(Component.LEFT_ALIGNMENT);
            Dimension preferred = swing.getPreferredSize();
            swing.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
        }
        panel.add(isi);
        if (jarak > 0) {
            panel.add(javax.swing.Box.createVerticalStrut(jarak));
        }
    }

    private static void aturGayaNilai(JLabel nilai) {
        nilai.setFont(Tema.FONT.deriveFont(13f));
        nilai.setForeground(Tema.TEKS);
    }

    private static void aturTombol(JButton tombol) {
        tombol.setPreferredSize(new Dimension(300, 42));
        tombol.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        tombol.setAlignmentX(LEFT_ALIGNMENT);
    }

    private void tampilkanPilihan() {
        int row = tabel.getSelectedRow();
        tampilkanDetail(row < 0 || row >= laporan.size() ? null : laporan.get(row));
    }

    private void tampilkanDetail(Insiden insiden) {
        terpilih = insiden;
        lencana.removeAll();
        if (insiden == null) {
            judulDetail.setText("Pilih laporan");
            subjudulDetail.setText("Pilih laporan untuk melihat detailnya.");
            skor.setText("-");
            analis.setText("-");
            dilaporkan.setText("-");
            detailView.removeAll();
            pengaturDetail.show(detailIsi, "kosong");
        } else {
            judulDetail.setText(insiden.getJudul());
            judulDetail.setRows(Math.max(2, (insiden.getJudul().length() + 25) / 26));
            subjudulDetail.setText("Laporan #" + insiden.getId()
                    + " · " + labelKategori(insiden));
            lencana.add(Badge.untukStatus(insiden.getStatus()));
            lencana.add(Badge.untukRisiko(insiden.getTingkatRisiko()));
            skor.setText(Integer.toString(insiden.getSkorRisiko()));
            analis.setText(insiden.getAnalis() == null
                    ? "Belum ditugaskan" : insiden.getAnalis().getNama());
            dilaporkan.setText(insiden.getWaktuLapor().format(FORMAT_WAKTU));
            detailView.removeAll();
            detailView.add(buatDetailView(insiden), BorderLayout.CENTER);
            pengaturDetail.show(detailIsi, "detail");
        }
        notifikasi.setText(" ");
        aturKontrol();
        detailIsi.revalidate();
        detailIsi.repaint();
        detailView.revalidate();
        detailView.repaint();
    }

    private void aturKontrol() {
        boolean pemilik = terpilih != null && pelaporAktif != null
                && terpilih.getPelapor().getNama().equalsIgnoreCase(pelaporAktif.getNama());
        boolean bolehBalas = pemilik
                && pelaporAktif.boleh(Aksi.BALAS_INFO)
                && terpilih.getStatus() == StatusInsiden.MENUNGGU_INFO;
        boolean bolehKonfirmasi = pemilik
                && pelaporAktif.boleh(Aksi.KONFIRMASI)
                && terpilih.getStatus() == StatusInsiden.SELESAI;
        balas.setEnabled(bolehBalas);
        setuju.setEnabled(bolehKonfirmasi);
        tolak.setEnabled(bolehKonfirmasi);
        jawaban.setEnabled(bolehBalas || bolehKonfirmasi);
    }

    private void jalankanBalasan() {
        if (terpilih == null || pelaporAktif == null) {
            return;
        }
        jalankanOperasi(() -> manager.balasInfo(
                terpilih.getId(), jawaban.getText(), pelaporAktif), "Informasi berhasil dibalas.");
    }

    private void jalankanKonfirmasi(boolean setuju) {
        if (terpilih == null || pelaporAktif == null) {
            return;
        }
        jalankanOperasi(() -> manager.konfirmasi(
                terpilih.getId(), setuju, setuju ? "" : jawaban.getText(), pelaporAktif),
                setuju ? "Penyelesaian dikonfirmasi." : "Insiden dibuka kembali.");
    }

    private void jalankanOperasi(OperasiPelapor operasi, String pesanSukses) {
        try {
            operasi.jalankan();
            jawaban.setText("");
            refresh();
            notifikasi.setForeground(Tema.RISIKO_RENDAH);
            notifikasi.setText(pesanSukses);
            onChanged.run();
        } catch (InsidenTidakValidException | TransisiStatusTidakValidException
                | IllegalStateException ex) {
            notifikasi.setForeground(Tema.RISIKO_KRITIS);
            notifikasi.setText(ex.getMessage());
        }
    }

    private int cariBaris(int id) {
        for (int index = 0; index < laporan.size(); index++) {
            if (laporan.get(index).getId() == id) {
                return index;
            }
        }
        return -1;
    }

    private void tampilkanKosong(String judul, String keterangan) {
        hasil.remove(stateKosong);
        stateKosong = new EmptyState(judul, keterangan);
        hasil.add(stateKosong, "kosong");
        pengaturHasil.show(hasil, "kosong");
        hasil.revalidate();
        hasil.repaint();
    }

    private static String pertanyaanTerakhir(Insiden insiden) {
        List<RiwayatPenanganan> riwayat = insiden.getRiwayat();
        for (int index = riwayat.size() - 1; index >= 0; index--) {
            String catatan = riwayat.get(index).getCatatan();
            if (catatan.startsWith("Pertanyaan:")) {
                return catatan.substring("Pertanyaan:".length()).trim();
            }
        }
        return "Tidak ada pertanyaan tambahan.";
    }

    private static String labelKategori(Insiden insiden) {
        return switch (insiden.getKategori()) {
            case MALWARE -> "Malware";
            case PHISHING -> "Phishing";
            case DDOS -> "DDoS";
            case KEBOCORAN_DATA -> "Kebocoran Data";
        };
    }

    @FunctionalInterface
    private interface OperasiPelapor {
        void jalankan() throws InsidenTidakValidException, TransisiStatusTidakValidException;
    }

    private static final class PenandaLinimasa extends JComponent {

        private final boolean terakhir;

        private PenandaLinimasa(boolean terakhir) {
            this.terakhir = terakhir;
            setPreferredSize(new Dimension(12, 42));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(54, 166, 88));
            if (!terakhir) {
                g2.fillRoundRect(5, 9, 2, Math.max(0, getHeight() - 9), 2, 2);
            }
            g2.fillOval(2, 1, 8, 8);
            g2.dispose();
        }
    }
}
