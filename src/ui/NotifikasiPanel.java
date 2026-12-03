package ui;

import cyberrespond.model.Insiden;
import cyberrespond.model.Notifikasi;
import cyberrespond.model.Pelapor;
import cyberrespond.model.Pengguna;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import ui.komponen.EmptyState;
import ui.komponen.KartuPanel;
import ui.komponen.PanelScrollable;
import ui.komponen.TombolSekunder;

public class NotifikasiPanel extends HalamanPanel {

    private static final Color LATAR_BARU = Color.decode("#F3FAF5");
    private static final Color GARIS = Color.decode("#E6EDE8");
    private static final Color LATAR_HOVER = Color.decode("#EAF4EC");
    private static final DateTimeFormatter FORMAT_TANGGAL
            = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id"));

    private final InsidenManager manager;
    private final Pengguna pengguna;
    private final Consumer<Notifikasi> onOpen;
    private final Runnable onChanged;
    private final PanelScrollable daftar = new PanelScrollable();
    private final JPanel isi = new JPanel(new java.awt.CardLayout());
    private final java.awt.CardLayout pengaturIsi = (java.awt.CardLayout) isi.getLayout();
    private final JLabel pesan = new JLabel(" ");
    private final JButton tandaiSemua = new TombolSekunder("Tandai semua dibaca");
    private final EmptyState stateKosong = new EmptyState(
            "Belum ada notifikasi", "Pembaruan aktivitas insiden akan muncul di sini.");
    private List<Notifikasi> notifikasi = List.of();

    public NotifikasiPanel(
            InsidenManager manager, Pengguna pengguna, Consumer<Notifikasi> onOpen) {
        this(manager, pengguna, onOpen, () -> {
        });
    }

    public NotifikasiPanel(
            InsidenManager manager, Pengguna pengguna,
            Consumer<Notifikasi> onOpen, Runnable onChanged) {
        super("Notifikasi", "Pembaruan aktivitas dan status penanganan insiden.");
        this.manager = Objects.requireNonNull(manager);
        this.pengguna = Objects.requireNonNull(pengguna);
        this.onOpen = Objects.requireNonNull(onOpen);
        this.onChanged = Objects.requireNonNull(onChanged);
        tandaiSemua.setPreferredSize(new Dimension(
                tandaiSemua.getPreferredSize().width, 36));
        tandaiSemua.setMinimumSize(new Dimension(70, 36));
        tandaiSemua.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        setAksiHeader(tandaiSemua);
        setIsi(createBody());
        tandaiSemua.addActionListener(event -> tandaiSemuaDibaca());
        refresh();
    }

    public void refresh() {
        daftar.removeAll();
        try {
            notifikasi = manager.notifikasiUntuk(pengguna.getPeran(), namaPenerima());
            tandaiSemua.setEnabled(notifikasi.stream().anyMatch(item -> !item.isDibaca()));
            if (notifikasi.isEmpty()) {
                pengaturIsi.show(isi, "kosong");
            } else {
                for (Notifikasi item : notifikasi) {
                    daftar.add(createBaris(item));
                }
                daftar.add(Box.createVerticalGlue());
                pengaturIsi.show(isi, "daftar");
            }
            pesan.setText(" ");
        } catch (IllegalStateException ex) {
            notifikasi = List.of();
            tandaiSemua.setEnabled(false);
            pesan.setForeground(Tema.RISIKO_KRITIS);
            pesan.setText(ex.getMessage());
        }
        daftar.revalidate();
        daftar.repaint();
    }

    private JPanel createBody() {
        KartuPanel kartu = new KartuPanel();
        kartu.setLayout(new BorderLayout(0, 8));
        kartu.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(
                daftar, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        isi.setOpaque(false);
        isi.add(scroll, "daftar");
        isi.add(stateKosong, "kosong");
        pesan.setFont(Tema.FONT.deriveFont(12f));
        pesan.setForeground(Tema.RISIKO_KRITIS);
        kartu.add(isi, BorderLayout.CENTER);
        kartu.add(pesan, BorderLayout.SOUTH);
        return kartu;
    }

    private JPanel createBaris(Notifikasi item) {
        Color latar = item.isDibaca() ? Tema.KARTU : LATAR_BARU;
        JPanel baris = new JPanel(new GridBagLayout());
        baris.setOpaque(true);
        baris.setBackground(latar);
        baris.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS));
        JLabel judul = new JLabel(judul(item.getPesan()));
        judul.setFont(Tema.FONT.deriveFont(item.isDibaca() ? Font.PLAIN : Font.BOLD, 13f));
        judul.setForeground(item.isDibaca() ? Tema.TEKS_REDUP : Tema.TEKS);
        JTextArea rincian = new JTextArea(rincian(item));
        rincian.setEditable(false);
        rincian.setLineWrap(true);
        rincian.setWrapStyleWord(true);
        rincian.setOpaque(false);
        rincian.setBorder(BorderFactory.createEmptyBorder());
        rincian.setFont(Tema.FONT.deriveFont(13f));
        rincian.setForeground(item.isDibaca() ? Tema.TEKS_REDUP : Tema.TEKS_REDUP);
        JPanel tengah = new JPanel(new BorderLayout(0, 3));
        tengah.setOpaque(false);
        tengah.add(judul, BorderLayout.NORTH);
        tengah.add(rincian, BorderLayout.CENTER);

        JComponent titik = item.isDibaca() ? new JPanel() : new TitikHijau();
        titik.setOpaque(false);
        GridBagConstraints kiri = new GridBagConstraints();
        kiri.gridx = 0;
        kiri.gridy = 0;
        kiri.anchor = GridBagConstraints.CENTER;
        kiri.insets = new Insets(0, 0, 0, 10);
        baris.add(titik, kiri);
        GridBagConstraints tengahConstraints = new GridBagConstraints();
        tengahConstraints.gridx = 1;
        tengahConstraints.gridy = 0;
        tengahConstraints.weightx = 1;
        tengahConstraints.fill = GridBagConstraints.HORIZONTAL;
        tengahConstraints.anchor = GridBagConstraints.WEST;
        tengahConstraints.insets = new Insets(0, 0, 0, 10);
        baris.add(tengah, tengahConstraints);
        JLabel waktu = new JLabel(waktuRelatif(item.getWaktu()));
        waktu.setFont(Tema.FONT.deriveFont(11f));
        waktu.setForeground(Tema.TEKS_REDUP);
        waktu.setHorizontalAlignment(JLabel.RIGHT);
        GridBagConstraints kanan = new GridBagConstraints();
        kanan.gridx = 2;
        kanan.gridy = 0;
        kanan.anchor = GridBagConstraints.NORTHEAST;
        baris.add(waktu, kanan);

        int lebarTeks = 520;
        int barisRincian = Math.max(1,
                (rincian.getFontMetrics(rincian.getFont()).stringWidth(rincian.getText())
                        + lebarTeks - 1) / lebarTeks);
        int barisJudul = Math.max(1,
                (judul.getFontMetrics(judul.getFont()).stringWidth(judul.getText())
                        + lebarTeks - 1) / lebarTeks);
        int tinggi = Math.max(72, Math.min(88, 48 + 16 * (barisRincian + barisJudul)));
        Dimension pilihan = new Dimension(720, tinggi);
        baris.setPreferredSize(pilihan);
        baris.setMinimumSize(new Dimension(0, 72));
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        baris.setToolTipText("Buka insiden #" + item.getIdInsiden());
        pasangInteraksi(baris, item, latar);
        return baris;
    }

    private void pasangInteraksi(JComponent component, Notifikasi item, Color latarAsal) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                aturLatar(component, LATAR_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                aturLatar(component, latarAsal);
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                buka(item);
            }
        });
        if (component instanceof JPanel panel) {
            for (java.awt.Component child : panel.getComponents()) {
                if (child instanceof JComponent swing) {
                    pasangInteraksi(swing, item, latarAsal);
                }
            }
        }
    }

    private static void aturLatar(JComponent component, Color warna) {
        if (component.isOpaque()) {
            component.setBackground(warna);
        }
        if (component instanceof JPanel panel) {
            for (java.awt.Component child : panel.getComponents()) {
                if (child instanceof JComponent swing) {
                    aturLatar(swing, warna);
                }
            }
        }
    }

    private void buka(Notifikasi item) {
        try {
            if (!item.isDibaca()) {
                manager.tandaiNotifikasiDibaca(item.getId());
                item.tandaiDibaca();
                onChanged.run();
            }
            onOpen.accept(item);
        } catch (IllegalStateException ex) {
            pesan.setForeground(Tema.RISIKO_KRITIS);
            pesan.setText(ex.getMessage());
        }
    }

    private void tandaiSemuaDibaca() {
        try {
            manager.tandaiSemuaNotifikasiDibaca(pengguna.getPeran(), namaPenerima());
            onChanged.run();
            refresh();
        } catch (IllegalStateException ex) {
            pesan.setForeground(Tema.RISIKO_KRITIS);
            pesan.setText(ex.getMessage());
        }
    }

    private String rincian(Notifikasi item) {
        String[] baris = item.getPesan().split("\\R", 2);
        if (baris.length > 1 && !baris[1].isBlank()) {
            return baris[1];
        }
        Insiden insiden = manager.filterInsiden(null, null).stream()
                .filter(temuan -> temuan.getId() == item.getIdInsiden())
                .findFirst()
                .orElse(null);
        if (insiden == null) {
            return "#" + item.getIdInsiden() + " · " + item.getPesan();
        }
        return "#" + insiden.getId() + " · " + insiden.getJudul()
                + " · " + insiden.getKategori()
                + " · " + insiden.getTingkatRisiko()
                + " · " + insiden.getStatus();
    }

    private static String judul(String pesan) {
        String[] baris = pesan.split("\\R", 2);
        return baris[0].isBlank() ? "Pembaruan insiden" : baris[0];
    }

    private String namaPenerima() {
        return pengguna instanceof Pelapor pelapor ? pelapor.getNama() : null;
    }

    private static String waktuRelatif(LocalDateTime waktu) {
        Duration selisih = Duration.between(waktu, LocalDateTime.now());
        if (selisih.isNegative()) {
            return "Baru saja";
        }
        long menit = selisih.toMinutes();
        if (menit < 1) {
            return "Baru saja";
        }
        if (menit < 60) {
            return menit + " menit lalu";
        }
        long jam = selisih.toHours();
        if (jam < 24) {
            return jam + " jam lalu";
        }
        return waktu.format(FORMAT_TANGGAL);
    }

    private static final class TitikHijau extends JComponent {

        private TitikHijau() {
            setPreferredSize(new Dimension(10, 10));
            setMinimumSize(new Dimension(10, 10));
            setMaximumSize(new Dimension(10, 10));
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            graphics.setColor(Tema.AKSEN);
            graphics.fillOval(0, 0, 10, 10);
        }
    }
}
