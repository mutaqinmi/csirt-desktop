package ui;

import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import ui.komponen.KartuPanel;
import ui.komponen.SidebarItem;

public class MainFrame extends javax.swing.JFrame {

    private static final String HALAMAN_FORM = "form";
    private static final String HALAMAN_LAPORAN = "laporan";
    private static final String HALAMAN_ANTREAN = "antrean";

    private final InsidenManager manager;
    private final JPanel halaman = new JPanel(new CardLayout());
    private final CardLayout pengaturHalaman = (CardLayout) halaman.getLayout();
    private final SidebarItem buatLaporan = new SidebarItem("laporan", "Buat Laporan");
    private final SidebarItem laporanSaya = new SidebarItem("riwayat", "Laporan Saya");
    private final SidebarItem antreanInsiden = new SidebarItem("antrean", "Antrean Insiden");
    private final JLabel peranAktif = new JLabel("Pelapor");
    private LaporanSayaPanel laporanSayaPage;
    private AntreanPanel antreanPanel;

    public MainFrame(InsidenManager manager) {
        super("CyberRespond");
        this.manager = manager;
        setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 650));
        setSize(1200, 760);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Tema.LATAR);
        root.add(createSidebar(), BorderLayout.WEST);
        root.add(createContent(), BorderLayout.CENTER);
        setContentPane(root);

        buatLaporan.addActionListener(event -> tampilkan(HALAMAN_FORM));
        laporanSaya.addActionListener(event -> tampilkan(HALAMAN_LAPORAN));
        antreanInsiden.addActionListener(event -> tampilkan(HALAMAN_ANTREAN));
        tampilkan(HALAMAN_FORM);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 24));
        sidebar.setBackground(Tema.KARTU);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Tema.GARIS),
                BorderFactory.createEmptyBorder(28, 20, 20, 20)));
        sidebar.setPreferredSize(new Dimension(250, 0));

        JPanel brand = new JPanel(new GridLayout(0, 1, 0, 5));
        brand.setOpaque(false);
        JLabel title = new JLabel("CyberRespond");
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 22f));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Simulasi penanganan insiden");
        subtitle.setFont(Tema.FONT.deriveFont(11f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        brand.add(title);
        brand.add(subtitle);

        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new javax.swing.BoxLayout(menu, javax.swing.BoxLayout.Y_AXIS));
        menu.add(labelBagian("PELAPOR"));
        tambahMenuItem(menu, buatLaporan);
        menu.add(javax.swing.Box.createVerticalStrut(5));
        tambahMenuItem(menu, laporanSaya);
        menu.add(javax.swing.Box.createVerticalStrut(22));
        menu.add(labelBagian("PETUGAS SOC"));
        antreanInsiden.setText("Antrean Insiden");
        perbaruiJumlahAntrean();
        tambahMenuItem(menu, antreanInsiden);

        KartuPanel kartuPeran = new KartuPanel(Tema.LATAR);
        kartuPeran.setLayout(new BorderLayout(0, 5));
        kartuPeran.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel labelPeran = new JLabel("PERAN AKTIF");
        labelPeran.setFont(Tema.FONT.deriveFont(Font.BOLD, 10f));
        labelPeran.setForeground(Tema.TEKS_REDUP);
        peranAktif.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        peranAktif.setForeground(Tema.TEKS);
        kartuPeran.add(labelPeran, BorderLayout.NORTH);
        kartuPeran.add(peranAktif, BorderLayout.CENTER);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(menu, BorderLayout.CENTER);
        sidebar.add(kartuPeran, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createContent() {
        halaman.setBackground(Tema.LATAR);
        halaman.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
        laporanSayaPage = new LaporanSayaPanel(manager);
        halaman.add(new FormLaporPanel(manager, nama -> {
            laporanSayaPage.cariNama(nama);
            perbaruiJumlahAntrean();
        }), HALAMAN_FORM);
        halaman.add(laporanSayaPage, HALAMAN_LAPORAN);
        halaman.add(createAntreanPage(), HALAMAN_ANTREAN);
        return halaman;
    }

    private JPanel createAntreanPage() {
        DetailInsidenPanel detail = new DetailInsidenPanel(manager);
        antreanPanel = new AntreanPanel(manager, detail::tampilkan);
        detail.setOnChanged(ignored -> {
            antreanPanel.refresh();
            perbaruiJumlahAntrean();
        });

        antreanPanel.setMinimumSize(new Dimension(420, 0));
        detail.setMinimumSize(new Dimension(300, 0));
        detail.setPreferredSize(new Dimension(340, 0));
        JPanel page = new JPanel(new GridBagLayout());
        page.setOpaque(false);
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 0.62;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new java.awt.Insets(0, 0, 0, 20);
        page.add(antreanPanel, left);
        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 0.38;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        page.add(detail, right);
        return page;
    }

    private static void tambahMenuItem(JPanel menu, SidebarItem item) {
        JPanel margin = new JPanel(new BorderLayout());
        margin.setOpaque(false);
        margin.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        margin.setPreferredSize(new Dimension(0, 44));
        margin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        margin.add(item, BorderLayout.CENTER);
        menu.add(margin);
    }

    private static JLabel labelBagian(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(Tema.FONT.deriveFont(Font.BOLD, 10f));
        label.setForeground(Tema.TEKS_REDUP);
        label.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 0));
        return label;
    }

    private void tampilkan(String namaHalaman) {
        pengaturHalaman.show(halaman, namaHalaman);
        buatLaporan.setAktif(namaHalaman.equals(HALAMAN_FORM));
        laporanSaya.setAktif(namaHalaman.equals(HALAMAN_LAPORAN));
        antreanInsiden.setAktif(namaHalaman.equals(HALAMAN_ANTREAN));
        peranAktif.setText(namaHalaman.equals(HALAMAN_ANTREAN) ? "Petugas SOC" : "Pelapor");
        perbaruiJumlahAntrean();
        if (namaHalaman.equals(HALAMAN_LAPORAN)) {
            laporanSayaPage.refresh();
        } else if (namaHalaman.equals(HALAMAN_ANTREAN)) {
            antreanPanel.refresh();
        }
    }

    private void perbaruiJumlahAntrean() {
        int jumlah = manager.filterInsiden(cyberrespond.model.StatusInsiden.DITRIAGE, null).size()
                + manager.filterInsiden(cyberrespond.model.StatusInsiden.DIESKALASI, null).size();
        antreanInsiden.setBadgeText(Integer.toString(jumlah));
    }
}
