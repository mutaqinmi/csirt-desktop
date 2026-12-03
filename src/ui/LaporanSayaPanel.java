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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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
    private final JTextArea judulDetail = new JTextArea(2, 24);
    private final JPanel lencana = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
    private final JTextArea skor = new JTextArea(1, 24);
    private final JTextArea analis = new JTextArea(1, 24);
    private final JTextArea pertanyaan = new JTextArea(2, 24);
    private final JTextArea riwayat = new JTextArea(8, 24);
    private final JTextArea jawaban = new JTextArea(3, 24);
    private final JTextArea notifikasi = new JTextArea(2, 24);
    private final JButton balas = new TombolPrimer("Balas informasi");
    private final JButton setuju = new TombolSekunder("Konfirmasi selesai");
    private final JButton tolak = new TombolSekunder("Belum selesai");
    private final JPanel detailIsi = new JPanel(new CardLayout());
    private final CardLayout pengaturDetail = (CardLayout) detailIsi.getLayout();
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
        riwayat.setEditable(false);
        riwayat.setLineWrap(true);
        riwayat.setWrapStyleWord(true);
        riwayat.setFont(Tema.FONT.deriveFont(12f));
        riwayat.setForeground(Tema.TEKS_REDUP);
        riwayat.setOpaque(false);
        riwayat.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        aturAreaInformasi(skor);
        aturAreaInformasi(analis);
        aturAreaInformasi(pertanyaan);
        aturAreaInformasi(judulDetail);
        aturAreaInformasi(notifikasi);
        jawaban.setLineWrap(true);
        jawaban.setWrapStyleWord(true);
        InputModern.gaya(jawaban);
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
        cari.addActionListener(event -> refresh());
        JPanel searchArea = new JPanel(new BorderLayout(8, 6));
        searchArea.setOpaque(false);
        searchArea.add(label, BorderLayout.NORTH);
        searchArea.add(pencarian, BorderLayout.CENTER);
        toolbar.add(searchArea, BorderLayout.CENTER);
        toolbar.add(cari, BorderLayout.EAST);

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
        card.setPreferredSize(new Dimension(390, 0));
        card.setMinimumSize(new Dimension(380, 0));
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        judulDetail.setFont(Tema.FONT.deriveFont(Font.BOLD, 16f));
        judulDetail.setForeground(Tema.TEKS);
        lencana.setOpaque(false);
        notifikasi.setFont(Tema.FONT.deriveFont(12f));

        PanelScrollable detail = new PanelScrollable();
        detail.setOpaque(false);
        detail.setLayout(new GridBagLayout());
        int baris = 0;
        tambahBaris(detail, judulDetail, baris++);
        tambahBaris(detail, lencana, baris++);
        tambahBaris(detail, skor, baris++);
        tambahBaris(detail, analis, baris++);
        tambahBaris(detail, fieldHeading("Riwayat penanganan", riwayat), baris++);
        tambahBaris(detail, fieldHeading("Pertanyaan terakhir SOC", pertanyaan), baris++);
        tambahBaris(detail, fieldHeading("Jawaban / alasan penolakan", jawaban), baris++);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new javax.swing.BoxLayout(actions, javax.swing.BoxLayout.Y_AXIS));
        aturTombol(balas);
        aturTombol(setuju);
        aturTombol(tolak);
        actions.add(balas);
        actions.add(javax.swing.Box.createVerticalStrut(8));
        actions.add(setuju);
        actions.add(javax.swing.Box.createVerticalStrut(8));
        actions.add(tolak);
        tambahBaris(detail, actions, baris++);
        tambahBaris(detail, notifikasi, baris);
        JScrollPane detailScroll = new JScrollPane(detail);
        detailScroll.setBorder(null);
        detailScroll.setOpaque(false);
        detailScroll.getViewport().setOpaque(false);
        detailScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        detailIsi.setOpaque(false);
        detailIsi.add(new EmptyState("Pilih laporan", "Detail laporan terpilih akan tampil di sini."),
                "kosong");
        detailIsi.add(detailScroll, "detail");
        card.add(detailIsi, BorderLayout.CENTER);
        aturKontrol();
        return card;
    }

    private static JPanel fieldHeading(String title, JTextArea area) {
        JPanel field = new JPanel(new BorderLayout(0, 6));
        field.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        label.setForeground(Tema.TEKS);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(300, area == null ? 72 : 116));
        field.add(label, BorderLayout.NORTH);
        field.add(scroll, BorderLayout.CENTER);
        return field;
    }

    private static void aturAreaInformasi(JTextArea area) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder());
        area.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        area.setForeground(Tema.TEKS_REDUP);
    }

    private static void tambahBaris(JPanel panel, java.awt.Component component, int baris) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = baris;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, 16, 0);
        if (component instanceof JComponent swing) {
            swing.setAlignmentX(LEFT_ALIGNMENT);
        }
        panel.add(component, constraints);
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
            skor.setText("Skor risiko -");
            analis.setText("Analis: -");
            riwayat.setText("Riwayat penanganan akan tampil di sini.");
            pertanyaan.setText("-");
            pengaturDetail.show(detailIsi, "kosong");
        } else {
            judulDetail.setText(insiden.getJudul());
            lencana.add(Badge.untukStatus(insiden.getStatus()));
            lencana.add(Badge.untukRisiko(insiden.getTingkatRisiko()));
            skor.setText("Skor risiko " + insiden.getSkorRisiko());
            analis.setText("Analis: " + (insiden.getAnalis() == null
                    ? "Belum ditugaskan" : insiden.getAnalis().getNama()));
            riwayat.setText(teksRiwayat(insiden));
            pertanyaan.setText(pertanyaanTerakhir(insiden));
            pengaturDetail.show(detailIsi, "detail");
        }
        riwayat.setCaretPosition(0);
        aturKontrol();
        detailIsi.revalidate();
        detailIsi.repaint();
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
            notifikasi.setForeground(Tema.RISIKO_RENDAH);
            notifikasi.setText(pesanSukses);
            refresh();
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

    private static String teksRiwayat(Insiden insiden) {
        return insiden.getRiwayat().stream()
                .map(entri -> entri.getWaktu().format(FORMAT_WAKTU)
                        + " · " + entri.getAktor()
                        + " · " + entri.getCatatan()
                        + " (" + entri.getStatusBaru() + ")")
                .reduce((first, second) -> first + "\n\n" + second)
                .orElse("Belum ada riwayat.");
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
}
