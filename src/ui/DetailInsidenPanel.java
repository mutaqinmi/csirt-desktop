package ui;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.komponen.Badge;
import ui.komponen.InputModern;
import ui.komponen.KartuPanel;
import ui.komponen.TombolPrimer;
import ui.komponen.TombolSekunder;

public class DetailInsidenPanel extends JPanel {

    private final InsidenManager manager;
    private final JLabel issueTitle = new JLabel("Pilih insiden");
    private final JLabel score = new JLabel("Skor risiko -");
    private final JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
    private final JTextArea summary = area(5);
    private final JTextArea recommendations = area(3);
    private final JTextArea actionsRecorded = area(4);
    private final JTextArea timeline = area(5);
    private final JComboBox<JenisTindakan> actionType = new JComboBox<>();
    private final JTextField actionDescription = new JTextField();
    private final JLabel notification = new JLabel(" ");
    private final JButton start = new TombolSekunder("Mulai penanganan");
    private final JButton record = new TombolPrimer("Catat tindakan");
    private final JButton escalate = new TombolSekunder("Eskalasi");
    private final JButton resolve = new TombolPrimer("Selesaikan");
    private Insiden selected;
    private Consumer<Insiden> onChanged = ignored -> {
    };

    public DetailInsidenPanel(InsidenManager manager) {
        super(new BorderLayout(0, 14));
        this.manager = Objects.requireNonNull(manager);
        setOpaque(false);
        add(createHeading(), BorderLayout.NORTH);
        add(createScrollableDetails(), BorderLayout.CENTER);
        add(createControls(), BorderLayout.SOUTH);

        start.addActionListener(event -> mulaiPenanganan());
        record.addActionListener(event -> catatTindakan());
        escalate.addActionListener(event -> eskalasi());
        resolve.addActionListener(event -> selesaikan());
        tampilkan(null);
    }

    public void setOnChanged(Consumer<Insiden> onChanged) {
        this.onChanged = onChanged == null ? ignored -> {
        } : onChanged;
    }

    public void tampilkan(Insiden insiden) {
        selected = insiden;
        badges.removeAll();
        actionType.removeAllItems();
        if (insiden == null) {
            issueTitle.setText("Pilih insiden");
            score.setText("Skor risiko -");
            summary.setText("Pilih insiden dari antrean untuk melihat detailnya.");
            recommendations.setText("Rekomendasi akan tampil sesuai kategori insiden.");
            actionsRecorded.setText("Belum ada tindakan tercatat.");
            timeline.setText("Riwayat penanganan akan tampil di sini.");
        } else {
            issueTitle.setText(insiden.getJudul());
            badges.add(Badge.untukRisiko(insiden.getTingkatRisiko()));
            badges.add(Badge.untukStatus(insiden.getStatus()));
            score.setText("Skor risiko " + insiden.getSkorRisiko());
            summary.setText(ringkasan(insiden));
            recommendations.setText(teksRekomendasi(insiden));
            actionsRecorded.setText(teksTindakan(insiden));
            timeline.setText(teksRiwayat(insiden));
            for (JenisTindakan jenis : insiden.rekomendasiTindakan()) {
                actionType.addItem(jenis);
            }
        }
        badges.revalidate();
        badges.repaint();
        notification.setText(" ");
        perbaruiKontrol();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Detail Insiden");
        title.setFont(Tema.judulFont(32));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Informasi, tindakan, dan riwayat penanganan.");
        subtitle.setFont(Tema.FONT.deriveFont(14f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);
        return heading;
    }

    private JScrollPane createScrollableDetails() {
        JPanel sections = new JPanel();
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        sections.add(createOverviewCard());
        sections.add(Box.createVerticalStrut(12));
        sections.add(createSection("Rekomendasi tindakan", recommendations));
        sections.add(Box.createVerticalStrut(12));
        sections.add(createSection("Tindakan tercatat", actionsRecorded));
        sections.add(Box.createVerticalStrut(12));
        sections.add(createSection("Riwayat", timeline));

        JScrollPane scroll = new JScrollPane(sections);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        return scroll;
    }

    private KartuPanel createOverviewCard() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 10));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        issueTitle.setFont(Tema.FONT.deriveFont(Font.BOLD, 16f));
        issueTitle.setForeground(Tema.TEKS);
        badges.setOpaque(false);
        top.add(issueTitle, BorderLayout.NORTH);
        top.add(badges, BorderLayout.CENTER);
        score.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        score.setForeground(Tema.TEKS_REDUP);
        card.add(top, BorderLayout.NORTH);
        card.add(sectionContent(summary), BorderLayout.CENTER);
        card.add(score, BorderLayout.SOUTH);
        Dimension batas = card.getPreferredSize();
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, batas.height));
        return card;
    }

    private KartuPanel createSection(String title, JTextArea content) {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 9));
        JLabel heading = new JLabel(title);
        heading.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        heading.setForeground(Tema.TEKS);
        card.add(heading, BorderLayout.NORTH);
        card.add(sectionContent(content), BorderLayout.CENTER);
        Dimension batas = card.getPreferredSize();
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, batas.height));
        return card;
    }

    private static JScrollPane sectionContent(JTextArea content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        return scroll;
    }

    private JPanel createControls() {
        KartuPanel controls = new KartuPanel();
        controls.setLayout(new BorderLayout(0, 10));
        controls.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JPanel inputs = new JPanel(new GridLayout(0, 1, 0, 7));
        inputs.setOpaque(false);
        InputModern.gaya(actionType);
        InputModern.gaya(actionDescription);
        actionDescription.putClientProperty("JTextField.placeholderText", "Deskripsi tindakan");
        inputs.add(actionType);
        inputs.add(actionDescription);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 7, 7));
        buttons.setOpaque(false);
        buttons.add(start);
        buttons.add(record);
        buttons.add(escalate);
        buttons.add(resolve);

        notification.setFont(Tema.FONT.deriveFont(11f));
        notification.setForeground(Tema.TEKS_REDUP);
        controls.add(inputs, BorderLayout.NORTH);
        controls.add(buttons, BorderLayout.CENTER);
        controls.add(notification, BorderLayout.SOUTH);
        return controls;
    }

    private static JTextArea area(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Tema.FONT.deriveFont(14f));
        area.setForeground(Tema.TEKS_REDUP);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        return area;
    }

    private static String ringkasan(Insiden insiden) {
        String analis = insiden.getAnalis() == null
                ? "Belum ditugaskan"
                : insiden.getAnalis().getNama() + " (" + insiden.getAnalis().getLevel() + ")";
        return "ID: " + insiden.getId()
                + "\nKategori: " + labelKategori(insiden)
                + "\nStatus: " + insiden.getStatus()
                + "\nPelapor: " + insiden.getPelapor().getNama()
                + "\nAnalis: " + analis
                + "\n\n" + insiden.getDeskripsi()
                + detailKategori(insiden);
    }

    private static String detailKategori(Insiden insiden) {
        if (insiden instanceof InsidenMalware malware) {
            return "\n\nPerangkat terinfeksi: " + malware.getJumlahPerangkatTerinfeksi()
                    + "\nRansomware: " + (malware.isRansomware() ? "Ya" : "Tidak");
        }
        if (insiden instanceof InsidenPhishing phishing) {
            return "\n\nEmail pengirim: " + phishing.getEmailPengirim()
                    + "\nKredensial terkirim: "
                    + (phishing.isKredensialTerkirim() ? "Ya" : "Tidak");
        }
        if (insiden instanceof InsidenDDoS ddos) {
            return "\n\nTrafik puncak: " + ddos.getTrafikPuncakMbps() + " Mbps"
                    + "\nDurasi: " + ddos.getDurasiMenit() + " menit";
        }
        if (insiden instanceof InsidenKebocoranData kebocoran) {
            return "\n\nJumlah record bocor: " + kebocoran.getJumlahRecordBocor()
                    + "\nData sensitif: " + (kebocoran.isDataSensitif() ? "Ya" : "Tidak");
        }
        return "";
    }

    private static String teksRekomendasi(Insiden insiden) {
        return insiden.rekomendasiTindakan().stream()
                .map(DetailInsidenPanel::labelTindakan)
                .reduce((first, second) -> first + "\n" + second)
                .orElse("Tidak ada rekomendasi.");
    }

    private static String teksTindakan(Insiden insiden) {
        return insiden.getTindakan().stream()
                .map(tindakan -> tindakan.getWaktu() + " - "
                        + labelTindakan(tindakan.getJenis()) + ": " + tindakan.getDeskripsi()
                        + " (" + tindakan.getPelaksana().getNama() + ")")
                .reduce((first, second) -> first + "\n\n" + second)
                .orElse("Belum ada tindakan tercatat.");
    }

    private static String teksRiwayat(Insiden insiden) {
        return insiden.getRiwayat().stream()
                .map(Object::toString)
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

    private static String labelTindakan(JenisTindakan jenis) {
        String[] parts = jenis.name().toLowerCase().split("_");
        StringBuilder label = new StringBuilder();
        for (String part : parts) {
            if (label.length() > 0) {
                label.append(' ');
            }
            label.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return label.toString();
    }

    private void perbaruiKontrol() {
        boolean assigned = selected != null && selected.getAnalis() != null;
        boolean assignedStatus = selected != null
                && selected.getStatus() == StatusInsiden.DITUGASKAN;
        boolean handling = selected != null
                && selected.getStatus() == StatusInsiden.DALAM_PENANGANAN;
        start.setEnabled(assignedStatus);
        actionType.setEnabled(handling);
        actionDescription.setEnabled(handling);
        record.setEnabled(handling);
        escalate.setEnabled(assigned && (assignedStatus || handling));
        resolve.setEnabled(handling && !selected.getTindakan().isEmpty());
    }

    private void mulaiPenanganan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        jalankanOperasi(() -> manager.mulaiPenanganan(
                selected.getId(), selected.getAnalis()), "Penanganan dimulai.");
    }

    private void catatTindakan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        jalankanOperasi(() -> {
            TindakanPenanganan tindakan = manager.catatTindakan(
                    selected.getId(),
                    (JenisTindakan) actionType.getSelectedItem(),
                    actionDescription.getText(),
                    selected.getAnalis());
            actionDescription.setText("");
            notification.setText("Tindakan dicatat: " + labelTindakan(tindakan.getJenis()));
        }, "Tindakan berhasil dicatat.");
    }

    private void eskalasi() {
        if (selected == null) {
            return;
        }
        String alasan = tampilkanDialog("Eskalasi insiden", "Alasan eskalasi");
        if (alasan == null) {
            return;
        }
        jalankanOperasi(
                () -> manager.eskalasi(selected.getId(), alasan, "Petugas SOC"),
                "Insiden dieskalasi dan kembali ke antrean.");
    }

    private void selesaikan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        String ringkasan = tampilkanDialog("Selesaikan insiden", "Ringkasan penyelesaian");
        if (ringkasan == null) {
            return;
        }
        jalankanOperasi(
                () -> manager.selesaikan(selected.getId(), ringkasan, selected.getAnalis()),
                "Insiden berhasil diselesaikan.");
    }

    private void jalankanOperasi(Operasi operasi, String pesanSukses) {
        try {
            operasi.jalankan();
            tampilkan(selected);
            notification.setForeground(Tema.RISIKO_RENDAH);
            notification.setText(pesanSukses);
            onChanged.accept(selected);
        } catch (InsidenTidakValidException | TransisiStatusTidakValidException
                | IllegalStateException ex) {
            notification.setForeground(Tema.RISIKO_KRITIS);
            notification.setText(ex.getMessage());
        }
    }

    private String tampilkanDialog(String judul, String label) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, judul, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        KartuPanel content = new KartuPanel();
        content.setLayout(new BorderLayout(0, 12));
        JLabel prompt = new JLabel(label);
        prompt.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        prompt.setForeground(Tema.TEKS);
        content.add(prompt, BorderLayout.NORTH);

        JTextArea area = new JTextArea(4, 28);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        InputModern.gaya(area);
        content.add(new JScrollPane(area), BorderLayout.CENTER);

        AtomicReference<String> hasil = new AtomicReference<>();
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton cancel = new TombolSekunder("Batal");
        cancel.addActionListener(event -> dialog.dispose());
        JButton confirm = new TombolPrimer("Simpan");
        confirm.addActionListener(event -> {
            hasil.set(area.getText());
            dialog.dispose();
        });
        buttons.add(cancel);
        buttons.add(confirm);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.setSize(440, 260);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return hasil.get();
    }

    @FunctionalInterface
    private interface Operasi {
        void jalankan() throws InsidenTidakValidException, TransisiStatusTidakValidException;
    }
}
