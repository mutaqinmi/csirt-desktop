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
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

public class DetailInsidenPanel extends JPanel {

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color FOREGROUND = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color CARD = Color.WHITE;
    private static final Color BORDER = new Color(229, 231, 235);

    private final InsidenManager manager;
    private final JTextArea summary = new JTextArea();
    private final JTextArea recommendations = new JTextArea();
    private final JTextArea timeline = new JTextArea();
    private final JComboBox<JenisTindakan> actionType = new JComboBox<>();
    private final JTextField actionDescription = new JTextField();
    private final JButton start = new JButton("Mulai penanganan");
    private final JButton record = new JButton("Catat tindakan");
    private final JButton escalate = new JButton("Eskalasi");
    private final JButton resolve = new JButton("Selesaikan");
    private Insiden selected;
    private Consumer<Insiden> onChanged = ignored -> {
    };

    public DetailInsidenPanel(InsidenManager manager) {
        super(new BorderLayout(0, 14));
        this.manager = manager;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 0, 12, 12));

        JLabel title = new JLabel("Detail insiden");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(FOREGROUND);
        add(title, BorderLayout.NORTH);
        add(createDetailCard(), BorderLayout.CENTER);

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
        summary.setText(insiden == null ? "Pilih insiden dari antrean." : ringkasan(insiden));
        recommendations.setText(insiden == null
                ? "Rekomendasi akan tampil sesuai kategori insiden."
                : rekomendasi(insiden));
        timeline.setText(insiden == null ? "" : muatRiwayat(insiden));
        actionType.removeAllItems();
        if (insiden != null) {
            for (JenisTindakan jenis : insiden.rekomendasiTindakan()) {
                actionType.addItem(jenis);
            }
        }
        perbaruiKontrol();
    }

    private JPanel createDetailCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        prepareTextArea(summary, "Informasi insiden", 5);
        prepareTextArea(recommendations, "Rekomendasi tindakan", 3);
        prepareTextArea(timeline, "Riwayat penanganan", 5);
        content.add(new JScrollPane(summary));
        content.add(javax.swing.Box.createVerticalStrut(8));
        content.add(new JScrollPane(recommendations));
        content.add(javax.swing.Box.createVerticalStrut(8));
        content.add(new JScrollPane(timeline));

        JPanel inputs = new JPanel(new GridLayout(0, 1, 0, 7));
        inputs.setOpaque(false);
        inputs.setBorder(BorderFactory.createTitledBorder("Tindakan"));
        inputs.add(actionType);
        inputs.add(actionDescription);
        inputs.add(start);
        inputs.add(record);
        inputs.add(escalate);
        inputs.add(resolve);

        card.add(content, BorderLayout.CENTER);
        card.add(inputs, BorderLayout.SOUTH);
        return card;
    }

    private static void prepareTextArea(JTextArea area, String title, int rows) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setRows(rows);
        area.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        area.setForeground(MUTED);
        area.setBorder(BorderFactory.createTitledBorder(title));
    }

    private String ringkasan(Insiden insiden) {
        String analis = insiden.getAnalis() == null
                ? "Belum ditugaskan"
                : insiden.getAnalis().getNama() + " (" + insiden.getAnalis().getLevel() + ")";
        return "ID: " + insiden.getId()
                + "\n" + insiden.getJudul()
                + "\nKategori: " + insiden.getKategori()
                + "\nRisiko: " + insiden.getTingkatRisiko()
                + " (skor " + insiden.getSkorRisiko() + ")"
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

    private static String rekomendasi(Insiden insiden) {
        return insiden.rekomendasiTindakan().stream()
                .map(DetailInsidenPanel::labelTindakan)
                .reduce((first, second) -> first + "\n" + second)
                .orElse("Tidak ada rekomendasi.");
    }

    private String muatRiwayat(Insiden insiden) {
        return insiden.getRiwayat().stream()
                .map(Object::toString)
                .reduce((first, second) -> first + "\n" + second)
                .orElse("Belum ada riwayat.");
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
        boolean canEscalate = assignedStatus || handling;

        start.setEnabled(assignedStatus);
        actionType.setEnabled(handling);
        actionDescription.setEnabled(handling);
        record.setEnabled(handling);
        escalate.setEnabled(canEscalate);
        resolve.setEnabled(handling && !selected.getTindakan().isEmpty());
    }

    private void mulaiPenanganan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        jalankanOperasi(() -> manager.mulaiPenanganan(
                selected.getId(), selected.getAnalis()));
    }

    private void catatTindakan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        JenisTindakan jenis = (JenisTindakan) actionType.getSelectedItem();
        jalankanOperasi(() -> {
            TindakanPenanganan tindakan = manager.catatTindakan(
                    selected.getId(), jenis, actionDescription.getText(), selected.getAnalis());
            actionDescription.setText("");
            JOptionPane.showMessageDialog(
                    this, "Tindakan dicatat: " + labelTindakan(tindakan.getJenis()),
                    "Tindakan tersimpan", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void eskalasi() {
        if (selected == null) {
            return;
        }
        String alasan = JOptionPane.showInputDialog(
                this, "Masukkan alasan eskalasi:", "Eskalasi insiden", JOptionPane.QUESTION_MESSAGE);
        if (alasan == null) {
            return;
        }
        jalankanOperasi(() -> manager.eskalasi(
                selected.getId(), alasan, "Petugas SOC"));
    }

    private void selesaikan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        String ringkasan = JOptionPane.showInputDialog(
                this, "Masukkan ringkasan penyelesaian:",
                "Selesaikan insiden", JOptionPane.QUESTION_MESSAGE);
        if (ringkasan == null) {
            return;
        }
        jalankanOperasi(() -> manager.selesaikan(
                selected.getId(), ringkasan, selected.getAnalis()));
    }

    private void jalankanOperasi(Operasi operasi) {
        try {
            operasi.jalankan();
            tampilkan(selected);
            onChanged.accept(selected);
        } catch (InsidenTidakValidException | TransisiStatusTidakValidException
                | IllegalStateException ex) {
            JOptionPane.showMessageDialog(
                    this, ex.getMessage(), "Operasi gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    @FunctionalInterface
    private interface Operasi {
        void jalankan() throws InsidenTidakValidException, TransisiStatusTidakValidException;
    }
}
