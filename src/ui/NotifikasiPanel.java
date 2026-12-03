package ui;

import cyberrespond.model.Notifikasi;
import cyberrespond.model.Pengguna;
import cyberrespond.model.Pelapor;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import ui.komponen.EmptyState;
import ui.komponen.KartuPanel;
import ui.komponen.TombolSekunder;

public class NotifikasiPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_WAKTU
            = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id"));

    private final InsidenManager manager;
    private final Pengguna pengguna;
    private final Runnable onChanged;
    private final JPanel daftar = new JPanel();
    private final JLabel pesan = new JLabel(" ");
    private final JButton tandaiSemua = new TombolSekunder("Tandai semua dibaca");
    private List<Notifikasi> notifikasi = List.of();

    public NotifikasiPanel(InsidenManager manager, Pengguna pengguna, Runnable onChanged) {
        super(new BorderLayout(0, 20));
        this.manager = Objects.requireNonNull(manager);
        this.pengguna = Objects.requireNonNull(pengguna);
        this.onChanged = Objects.requireNonNull(onChanged);
        setOpaque(false);
        add(createHeading(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);
        tandaiSemua.addActionListener(event -> tandaiSemuaDibaca());
        refresh();
    }

    public void refresh() {
        daftar.removeAll();
        try {
            notifikasi = manager.notifikasiUntuk(pengguna.getPeran(), namaPenerima());
            tandaiSemua.setEnabled(notifikasi.stream().anyMatch(item -> !item.isDibaca()));
            if (notifikasi.isEmpty()) {
                daftar.add(new EmptyState("Belum ada notifikasi",
                        "Perubahan terkait insiden akan muncul di sini."));
            } else {
                for (Notifikasi item : notifikasi) {
                    daftar.add(createNotificationCard(item));
                    daftar.add(Box.createVerticalStrut(10));
                }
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

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(12, 5));
        heading.setOpaque(false);
        JPanel titleArea = new JPanel(new GridLayout(0, 1, 0, 5));
        titleArea.setOpaque(false);
        JLabel title = new JLabel("Notifikasi");
        title.setFont(Tema.judulFont(32));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Pembaruan aktivitas dan status penanganan insiden.");
        subtitle.setFont(Tema.FONT.deriveFont(14f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        titleArea.add(title);
        titleArea.add(subtitle);
        heading.add(titleArea, BorderLayout.CENTER);
        heading.add(tandaiSemua, BorderLayout.EAST);
        return heading;
    }

    private JPanel createBody() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        daftar.setOpaque(false);
        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        pesan.setFont(Tema.FONT.deriveFont(12f));
        pesan.setForeground(Tema.TEKS_REDUP);
        JScrollPane scroll = new JScrollPane(daftar);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scroll, BorderLayout.CENTER);
        card.add(pesan, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createNotificationCard(Notifikasi item) {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(12, 4));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel titik = new JLabel(item.isDibaca() ? " " : "●");
        titik.setFont(Tema.FONT.deriveFont(Font.BOLD, 15f));
        titik.setForeground(Tema.AKSEN);
        JLabel waktu = new JLabel(item.getWaktu().format(FORMAT_WAKTU));
        waktu.setFont(Tema.FONT.deriveFont(11f));
        waktu.setForeground(Tema.TEKS_REDUP);
        JLabel isi = new JLabel("<html>" + escapeHtml(item.getPesan()) + "</html>");
        isi.setFont(Tema.FONT.deriveFont(item.isDibaca() ? Font.PLAIN : Font.BOLD, 13f));
        isi.setForeground(Tema.TEKS);

        JPanel text = new JPanel(new BorderLayout(0, 5));
        text.setOpaque(false);
        text.add(waktu, BorderLayout.NORTH);
        text.add(isi, BorderLayout.CENTER);
        card.add(titik, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter klik = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                tandaiDibaca(item);
            }
        };
        pasangKlik(card, klik);
        return card;
    }

    private static void pasangKlik(java.awt.Component component, MouseAdapter klik) {
        component.addMouseListener(klik);
        if (component instanceof java.awt.Container container) {
            for (java.awt.Component child : container.getComponents()) {
                pasangKlik(child, klik);
            }
        }
    }

    private void tandaiDibaca(Notifikasi item) {
        if (item.isDibaca()) {
            return;
        }
        try {
            manager.tandaiNotifikasiDibaca(item.getId());
            refresh();
            onChanged.run();
        } catch (IllegalStateException ex) {
            pesan.setForeground(Tema.RISIKO_KRITIS);
            pesan.setText(ex.getMessage());
        }
    }

    private void tandaiSemuaDibaca() {
        try {
            manager.tandaiSemuaNotifikasiDibaca(pengguna.getPeran(), namaPenerima());
            refresh();
            onChanged.run();
        } catch (IllegalStateException ex) {
            pesan.setForeground(Tema.RISIKO_KRITIS);
            pesan.setText(ex.getMessage());
        }
    }

    private String namaPenerima() {
        return pengguna instanceof Pelapor pelapor ? pelapor.getNama() : null;
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("\n", "<br>");
    }
}
