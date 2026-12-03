package ui;

import cyberrespond.model.MenuUtama;
import cyberrespond.model.Pelapor;
import cyberrespond.model.Pengguna;
import cyberrespond.model.PetugasSOC;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import ui.komponen.KartuPanel;
import ui.komponen.SidebarItem;
import ui.komponen.TombolSekunder;

public class MainFrame extends javax.swing.JFrame {

    private final InsidenManager manager;
    private final Sesi sesi;
    private final Map<MenuUtama, SidebarItem> itemMenu = new EnumMap<>(MenuUtama.class);
    private JPanel halaman;
    private java.awt.CardLayout pengaturHalaman;
    private LaporanSayaPanel laporanSayaPage;
    private AntreanPanel antreanPanel;
    private NotifikasiPanel notifikasiPanel;
    private TimAnalisPanel timAnalisPanel;
    private JLabel peranAktif;

    public MainFrame(InsidenManager manager, Sesi sesi) {
        super("CyberRespond");
        this.manager = Objects.requireNonNull(manager);
        this.sesi = Objects.requireNonNull(sesi);
        setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 650));
        setSize(1200, 760);
        setLocationRelativeTo(null);
        bangunTampilan(MenuUtama.BUAT_LAPORAN);
    }

    private void bangunTampilan(MenuUtama halamanAwal) {
        itemMenu.clear();
        laporanSayaPage = null;
        antreanPanel = null;
        notifikasiPanel = null;
        timAnalisPanel = null;
        halaman = new JPanel(new java.awt.CardLayout());
        pengaturHalaman = (java.awt.CardLayout) halaman.getLayout();
        halaman.setBackground(Tema.LATAR);
        halaman.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));

        for (MenuUtama menu : sesi.getPenggunaAktif().menuTersedia()) {
            halaman.add(createPage(menu), menu.name());
        }

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Tema.LATAR);
        root.add(createSidebar(), BorderLayout.WEST);
        root.add(halaman, BorderLayout.CENTER);
        setContentPane(root);

        MenuUtama halamanTerpilih = sesi.getPenggunaAktif().menuTersedia().contains(halamanAwal)
                ? halamanAwal : sesi.getPenggunaAktif().menuTersedia().get(0);
        tampilkan(halamanTerpilih);
        revalidate();
        repaint();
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

        JPanel menuPanel = new JPanel();
        menuPanel.setOpaque(false);
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        Pengguna pengguna = sesi.getPenggunaAktif();
        menuPanel.add(labelBagian(pengguna.getPeran().name().replace('_', ' ')));
        for (MenuUtama menu : pengguna.menuTersedia()) {
            if (menu == MenuUtama.NOTIFIKASI) {
                menuPanel.add(Box.createVerticalStrut(18));
                menuPanel.add(labelBagian("LAINNYA"));
            }
            SidebarItem item = new SidebarItem(ikonMenu(menu), labelMenu(menu));
            item.addActionListener(event -> tampilkan(menu));
            itemMenu.put(menu, item);
            tambahMenuItem(menuPanel, item);
            menuPanel.add(Box.createVerticalStrut(5));
        }
        perbaruiNotifikasi();

        KartuPanel kartuPeran = new KartuPanel(Tema.LATAR);
        kartuPeran.setLayout(new BorderLayout(0, 7));
        kartuPeran.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel labelPeran = new JLabel("PERAN AKTIF");
        labelPeran.setFont(Tema.FONT.deriveFont(Font.BOLD, 10f));
        labelPeran.setForeground(Tema.TEKS_REDUP);
        peranAktif = new JLabel(teksPeranAktif(pengguna));
        peranAktif.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        peranAktif.setForeground(Tema.TEKS);
        JButton gantiPeran = new TombolSekunder("Ganti peran");
        gantiPeran.addActionListener(event -> gantiPeran());
        kartuPeran.add(labelPeran, BorderLayout.NORTH);
        kartuPeran.add(peranAktif, BorderLayout.CENTER);
        kartuPeran.add(gantiPeran, BorderLayout.SOUTH);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(menuPanel, BorderLayout.CENTER);
        sidebar.add(kartuPeran, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createPage(MenuUtama menu) {
        return switch (menu) {
            case BUAT_LAPORAN -> {
                if (!(sesi.getPenggunaAktif() instanceof Pelapor pelapor)) {
                    throw new IllegalStateException("Menu Buat Laporan memerlukan peran Pelapor.");
                }
                laporanSayaPage = new LaporanSayaPanel(manager, pelapor, this::perbaruiNotifikasi);
                yield new FormLaporPanel(manager, nama -> {
                    laporanSayaPage.cariNama(nama);
                    perbaruiNotifikasi();
                }, pelapor);
            }
            case LAPORAN_SAYA -> {
                if (!(sesi.getPenggunaAktif() instanceof Pelapor pelapor)) {
                    throw new IllegalStateException("Menu Laporan Saya memerlukan peran Pelapor.");
                }
                laporanSayaPage = new LaporanSayaPanel(manager, pelapor, this::perbaruiNotifikasi);
                yield laporanSayaPage;
            }
            case ANTREAN -> {
                if (!(sesi.getPenggunaAktif() instanceof PetugasSOC petugas)) {
                    throw new IllegalStateException("Menu Antrean memerlukan peran Petugas SOC.");
                }
                yield createAntreanPage(petugas);
            }
            case NOTIFIKASI -> {
                notifikasiPanel = new NotifikasiPanel(
                        manager, sesi.getPenggunaAktif(), this::perbaruiNotifikasi);
                yield notifikasiPanel;
            }
            case TIM_ANALIS -> {
                if (!(sesi.getPenggunaAktif() instanceof PetugasSOC)) {
                    throw new IllegalStateException("Menu Tim Analis memerlukan peran Petugas SOC.");
                }
                timAnalisPanel = new TimAnalisPanel(manager);
                yield timAnalisPanel;
            }
        };
    }

    private JPanel createAntreanPage(PetugasSOC petugas) {
        DetailInsidenPanel detail = new DetailInsidenPanel(manager, petugas);
        antreanPanel = new AntreanPanel(manager, detail::tampilkan);
        detail.setOnChanged(ignored -> {
            antreanPanel.refresh();
            perbaruiNotifikasi();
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
        left.insets = new Insets(0, 0, 0, 20);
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

    private static String ikonMenu(MenuUtama menu) {
        return switch (menu) {
            case BUAT_LAPORAN -> "laporan";
            case LAPORAN_SAYA -> "riwayat";
            case ANTREAN -> "antrean";
            case NOTIFIKASI, TIM_ANALIS -> "lainnya";
        };
    }

    private static String labelMenu(MenuUtama menu) {
        return switch (menu) {
            case BUAT_LAPORAN -> "Buat Laporan";
            case LAPORAN_SAYA -> "Laporan Saya";
            case NOTIFIKASI -> "Notifikasi";
            case ANTREAN -> "Antrean Insiden";
            case TIM_ANALIS -> "Tim Analis";
        };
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

    private void tampilkan(MenuUtama menu) {
        if (!sesi.getPenggunaAktif().menuTersedia().contains(menu)) {
            return;
        }
        pengaturHalaman.show(halaman, menu.name());
        itemMenu.forEach((itemMenu, item) -> item.setAktif(itemMenu == menu));
        perbaruiNotifikasi();
        if (menu == MenuUtama.LAPORAN_SAYA && laporanSayaPage != null) {
            laporanSayaPage.refresh();
        } else if (menu == MenuUtama.ANTREAN && antreanPanel != null) {
            antreanPanel.refresh();
        } else if (menu == MenuUtama.NOTIFIKASI && notifikasiPanel != null) {
            notifikasiPanel.refresh();
        } else if (menu == MenuUtama.TIM_ANALIS && timAnalisPanel != null) {
            timAnalisPanel.refresh();
        }
    }

    private void perbaruiNotifikasi() {
        SidebarItem item = itemMenu.get(MenuUtama.NOTIFIKASI);
        if (item == null) {
            return;
        }
        Pengguna pengguna = sesi.getPenggunaAktif();
        String nama = pengguna instanceof Pelapor pelapor ? pelapor.getNama() : null;
        int jumlah = manager.jumlahNotifikasiBelumDibaca(pengguna.getPeran(), nama);
        item.setBadgeText(jumlah == 0 ? "" : Integer.toString(jumlah));
    }

    private void gantiPeran() {
        Pengguna pengguna = PilihPeranDialog.pilih(this, sesi.getPenggunaAktif());
        if (pengguna != null) {
            sesi.setPenggunaAktif(pengguna);
            bangunTampilan(pengguna.menuTersedia().get(0));
        }
    }

    private static String teksPeranAktif(Pengguna pengguna) {
        return pengguna.getPeran().name().replace('_', ' ') + " · " + pengguna.getNama();
    }
}
