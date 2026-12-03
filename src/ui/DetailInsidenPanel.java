package ui;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.exception.TransisiStatusTidakValidException;
import cyberrespond.exception.EksporGagalException;
import cyberrespond.model.Aksi;
import cyberrespond.model.Insiden;
import cyberrespond.model.InsidenDDoS;
import cyberrespond.model.InsidenKebocoranData;
import cyberrespond.model.InsidenMalware;
import cyberrespond.model.InsidenPhishing;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.LangkahPlaybook;
import cyberrespond.model.PetugasSOC;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.komponen.Badge;
import ui.komponen.InputModern;
import ui.komponen.KartuPanel;
import ui.komponen.PanelScrollable;
import ui.komponen.TombolPrimer;
import ui.komponen.TombolSekunder;

public class DetailInsidenPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_WAKTU
            = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id"));
    private final InsidenManager manager;
    private final PetugasSOC petugas;
    private final JTextArea issueTitle = area(2);
    private final JLabel issueSubtitle = new JLabel("Pilih insiden dari antrean.");
    private final JTextArea score = area(1);
    private final JTextArea analyst = area(1);
    private final JTextArea reporter = area(1);
    private final JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
    private final PanelScrollable sections = new PanelScrollable();
    private final JTextArea playbookName = area(2);
    private final JLabel playbookProgressText = new JLabel("0%");
    private final JPanel playbookSteps = new JPanel();
    private final JProgressBar playbookProgress = new JProgressBar(0, 100);
    private final JTextArea summary = area(5);
    private final JTextArea recommendations = area(3);
    private final JTextArea actionsRecorded = area(4);
    private final JTextArea timeline = area(5);
    private final JComboBox<JenisTindakan> actionType = new JComboBox<>();
    private final JTextField actionDescription = new JTextField();
    private final JTextArea notification = area(2);
    private final JButton start = new TombolPrimer("Mulai penanganan");
    private final JButton record = new TombolSekunder("Catat tindakan");
    private final JButton escalate = new TombolSekunder("Eskalasi");
    private final JButton requestInfo = new TombolSekunder("Minta info");
    private final JButton resolve = new TombolPrimer("Selesaikan");
    private final JButton exportSummary = new TombolSekunder("Ekspor ringkasan");
    private JPanel overviewCard;
    private JPanel playbookCard;
    private Insiden selected;
    private Consumer<Insiden> onChanged = ignored -> {
    };

    public DetailInsidenPanel(InsidenManager manager) {
        this(manager, new PetugasSOC(0, "Petugas SOC"));
    }

    public DetailInsidenPanel(InsidenManager manager, PetugasSOC petugas) {
        super(new BorderLayout());
        this.manager = Objects.requireNonNull(manager);
        this.petugas = Objects.requireNonNull(petugas);
        setOpaque(false);
        setMinimumSize(new Dimension(380, 0));
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(15, 16, 15, 16));
        card.add(createHeader(), BorderLayout.NORTH);
        card.add(createScrollableDetails(), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        start.addActionListener(event -> mulaiPenanganan());
        record.addActionListener(event -> catatTindakan());
        escalate.addActionListener(event -> eskalasi());
        requestInfo.addActionListener(event -> mintaInfo());
        resolve.addActionListener(event -> selesaikan());
        exportSummary.addActionListener(event -> eksporRingkasan());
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
            issueTitle.setRows(1);
            issueSubtitle.setText("Pilih insiden dari antrean.");
            score.setText("-");
            analyst.setText("-");
            reporter.setText("-");
            aturTeksBerbaris(summary,
                    "Pilih insiden dari antrean untuk melihat detailnya.", 2, 42);
            aturTeksBerbaris(recommendations,
                    "Rekomendasi akan tampil sesuai kategori insiden.", 2, 42);
            aturTeksBerbaris(actionsRecorded, "Belum ada tindakan tercatat.", 2, 42);
            aturTeksBerbaris(timeline, "Riwayat penanganan akan tampil di sini.", 2, 42);
            analyst.setRows(1);
            reporter.setRows(1);
        } else {
            issueTitle.setText(insiden.getJudul());
            issueTitle.setRows(Math.max(1, (insiden.getJudul().length() + 27) / 28));
            issueSubtitle.setText("#" + insiden.getId() + " · " + labelKategori(insiden));
            badges.add(Badge.untukRisiko(insiden.getTingkatRisiko()));
            badges.add(Badge.untukStatus(insiden.getStatus()));
            score.setText(Integer.toString(insiden.getSkorRisiko()));
            analyst.setText(insiden.getAnalis() == null
                    ? "Belum ditugaskan" : insiden.getAnalis().getNama());
            reporter.setText(insiden.getPelapor().getNama()
                    + " · " + insiden.getPelapor().getDepartemen());
            aturTeksBerbaris(summary, ringkasan(insiden), 3, 42);
            aturTeksBerbaris(recommendations, teksRekomendasi(insiden), 2, 42);
            aturTeksBerbaris(actionsRecorded, teksTindakan(insiden), 2, 42);
            aturTeksBerbaris(timeline, teksRiwayat(insiden), 2, 42);
            aturTeksBerbaris(analyst, analyst.getText(), 1, 25);
            aturTeksBerbaris(reporter, reporter.getText(), 1, 25);
            for (JenisTindakan jenis : insiden.rekomendasiTindakan()) {
                actionType.addItem(jenis);
            }
        }
        perbaruiPlaybook(insiden);
        perbaruiUkuranBagian();
        badges.revalidate();
        badges.repaint();
        notification.setText(" ");
        perbaruiKontrol();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Detail Insiden");
        title.setFont(Tema.judulFont(22));
        title.setForeground(Tema.AKSEN_GELAP);
        header.add(title, BorderLayout.CENTER);
        return header;
    }

    private JScrollPane createScrollableDetails() {
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        sections.add(createOverviewCard());
        sections.add(Box.createVerticalStrut(12));
        sections.add(createPlaybookCard());
        sections.add(Box.createVerticalStrut(8));
        sections.add(createDivider());
        sections.add(Box.createVerticalStrut(12));
        sections.add(createTimelineSection());
        sections.add(Box.createVerticalStrut(12));
        sections.add(createControls());
        sections.add(Box.createVerticalStrut(12));
        sections.add(createSection("Ringkasan laporan", summary));
        sections.add(Box.createVerticalStrut(12));
        sections.add(createSection("Rekomendasi tindakan", recommendations));
        sections.add(Box.createVerticalStrut(12));
        sections.add(createSection("Tindakan tercatat", actionsRecorded));
        JScrollPane scroll = new JScrollPane(sections);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private JPanel createOverviewCard() {
        JPanel card = new JPanel();
        overviewCard = card;
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        issueTitle.setFont(Tema.judulFont(21));
        issueTitle.setForeground(Tema.TEKS);
        issueSubtitle.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        issueSubtitle.setForeground(Tema.TEKS_REDUP);
        badges.setOpaque(false);
        card.add(issueTitle);
        aturLebarPenuh(issueTitle);
        card.add(Box.createVerticalStrut(2));
        card.add(issueSubtitle);
        aturLebarPenuh(issueSubtitle);
        card.add(Box.createVerticalStrut(6));
        card.add(badges);
        aturLebarPenuh(badges);
        card.add(Box.createVerticalStrut(8));
        card.add(createDivider());
        aturAreaInformasi(score, Font.BOLD);
        aturAreaInformasi(analyst, Font.PLAIN);
        aturAreaInformasi(reporter, Font.PLAIN);
        JPanel metadata = new JPanel(new GridBagLayout());
        metadata.setOpaque(false);
        tambahMetadata(metadata, 0, "Skor risiko", score);
        tambahMetadata(metadata, 1, "Analis", analyst);
        tambahMetadata(metadata, 2, "Pelapor", reporter);
        card.add(Box.createVerticalStrut(6));
        card.add(metadata);
        aturLebarPenuh(metadata);
        card.add(Box.createVerticalStrut(8));
        card.add(createDivider());
        aturLebarPenuh(card);
        return card;
    }

    private JPanel createPlaybookCard() {
        JPanel card = new JPanel();
        playbookCard = card;
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Playbook");
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 13f));
        title.setForeground(Tema.TEKS);
        playbookName.setFont(Tema.FONT.deriveFont(12f));
        playbookName.setForeground(Tema.TEKS_REDUP);
        playbookName.setEditable(false);
        playbookName.setLineWrap(true);
        playbookName.setWrapStyleWord(true);
        playbookName.setOpaque(false);
        playbookName.setBorder(BorderFactory.createEmptyBorder());
        card.add(title);
        card.add(Box.createVerticalStrut(2));
        card.add(playbookName);
        card.add(Box.createVerticalStrut(6));

        JPanel progressPanel = new JPanel(new BorderLayout(8, 0));
        progressPanel.setOpaque(false);
        playbookProgress.setStringPainted(false);
        playbookProgress.setForeground(Tema.AKSEN_GELAP);
        playbookProgressText.setFont(Tema.FONT.deriveFont(Font.BOLD, 11f));
        playbookProgressText.setForeground(Tema.TEKS_REDUP);
        progressPanel.add(playbookProgress, BorderLayout.CENTER);
        progressPanel.add(playbookProgressText, BorderLayout.EAST);

        playbookSteps.setOpaque(false);
        playbookSteps.setLayout(new javax.swing.BoxLayout(playbookSteps, javax.swing.BoxLayout.Y_AXIS));
        card.add(progressPanel);
        aturLebarPenuh(progressPanel);
        card.add(Box.createVerticalStrut(4));
        card.add(playbookSteps);
        aturLebarPenuh(playbookSteps);
        aturLebarPenuh(card);
        return card;
    }

    private JPanel createSection(String title, JTextArea content) {
        JPanel section = new JPanel(new BorderLayout(0, 5));
        section.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        heading.setForeground(Tema.TEKS_REDUP);
        section.add(heading, BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);
        aturLebarPenuh(section);
        return section;
    }

    private JPanel createTimelineSection() {
        JPanel section = new JPanel(new BorderLayout(0, 5));
        section.setOpaque(false);
        JLabel heading = new JLabel("Riwayat");
        heading.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        heading.setForeground(Tema.TEKS_REDUP);
        JPanel content = new JPanel(new BorderLayout(8, 0));
        content.setOpaque(false);
        content.add(new TitikRiwayat(), BorderLayout.WEST);
        content.add(timeline, BorderLayout.CENTER);
        section.add(heading, BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);
        aturLebarPenuh(content);
        aturLebarPenuh(section);
        return section;
    }

    private static void tambahMetadata(
            JPanel panel, int baris, String label, JTextArea nilai) {
        JLabel keterangan = new JLabel(label);
        keterangan.setFont(Tema.FONT.deriveFont(12f));
        keterangan.setForeground(Tema.TEKS);
        GridBagConstraints kiri = new GridBagConstraints();
        kiri.gridx = 0;
        kiri.gridy = baris;
        kiri.anchor = GridBagConstraints.NORTHWEST;
        kiri.insets = new Insets(2, 0, 2, 8);
        panel.add(keterangan, kiri);
        GridBagConstraints kanan = new GridBagConstraints();
        kanan.gridx = 1;
        kanan.gridy = baris;
        kanan.weightx = 1;
        kanan.fill = GridBagConstraints.HORIZONTAL;
        kanan.anchor = GridBagConstraints.NORTHWEST;
        kanan.insets = new Insets(2, 0, 2, 0);
        panel.add(nilai, kanan);
    }

    private static JSeparator createDivider() {
        JSeparator separator = new JSeparator();
        separator.setForeground(Tema.GARIS);
        separator.setAlignmentX(LEFT_ALIGNMENT);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                separator.getPreferredSize().height));
        return separator;
    }

    private static void aturLebarPenuh(JComponent component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
        Dimension preferred = component.getPreferredSize();
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
    }

    private static void aturTeksBerbaris(
            JTextArea area, String teks, int barisMinimum, int karakterPerBaris) {
        area.setText(teks);
        int baris = teks.lines()
                .mapToInt(line -> Math.max(1,
                        (line.length() + karakterPerBaris - 1) / karakterPerBaris))
                .sum();
        area.setRows(Math.max(barisMinimum, baris));
        aturLebarPenuh(area);
    }

    private void perbaruiUkuranBagian() {
        aturLebarPenuh(issueTitle);
        aturLebarPenuh(issueSubtitle);
        aturLebarPenuh(badges);
        aturLebarPenuh(score);
        aturLebarPenuh(analyst);
        aturLebarPenuh(reporter);
        aturLebarPenuh(overviewCard);
        aturLebarPenuh(playbookName);
        aturLebarPenuh(playbookSteps);
        aturLebarPenuh(playbookCard);
        for (java.awt.Component component : sections.getComponents()) {
            if (component instanceof JComponent swing) {
                aturLebarPenuh(swing);
            }
        }
        sections.revalidate();
        sections.repaint();
    }

    private JPanel createControls() {
        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Tindakan");
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        title.setForeground(Tema.TEKS_REDUP);
        controls.add(title);
        aturLebarPenuh(title);
        controls.add(Box.createVerticalStrut(6));

        JPanel inputs = new JPanel(new GridLayout(1, 2, 8, 0));
        inputs.setOpaque(false);
        InputModern.gaya(actionType);
        InputModern.gaya(actionDescription);
        actionDescription.putClientProperty("JTextField.placeholderText", "Deskripsi tindakan");
        inputs.add(actionType);
        inputs.add(actionDescription);

        JPanel buttons = new JPanel(new GridLayout(3, 2, 8, 8));
        buttons.setOpaque(false);
        aturTombol(start);
        aturTombol(record);
        aturTombol(escalate);
        aturTombol(requestInfo);
        aturTombol(resolve);
        aturTombol(exportSummary);
        buttons.add(start);
        buttons.add(record);
        buttons.add(escalate);
        buttons.add(requestInfo);
        buttons.add(resolve);
        buttons.add(exportSummary);

        notification.setFont(Tema.FONT.deriveFont(11f));
        notification.setForeground(Tema.TEKS_REDUP);
        controls.add(inputs);
        controls.add(Box.createVerticalStrut(8));
        controls.add(buttons);
        controls.add(Box.createVerticalStrut(4));
        controls.add(notification);
        aturLebarPenuh(notification);
        aturLebarPenuh(inputs);
        aturLebarPenuh(buttons);
        aturLebarPenuh(controls);
        return controls;
    }

    private static void aturTombol(JButton tombol) {
        tombol.setPreferredSize(new Dimension(300, 42));
        tombol.setMinimumSize(new Dimension(70, 42));
        tombol.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        tombol.setAlignmentX(LEFT_ALIGNMENT);
    }

    private static void aturAreaInformasi(JTextArea area, int style) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder());
        area.setFont(Tema.FONT.deriveFont(style, 12f));
        area.setForeground(Tema.TEKS_REDUP);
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

    private void perbaruiPlaybook(Insiden insiden) {
        playbookSteps.removeAll();
        if (insiden == null) {
            playbookName.setText("Pilih insiden untuk melihat playbook.");
            playbookProgress.setValue(0);
            playbookProgressText.setText("0%");
            playbookSteps.add(new JLabel("Langkah playbook akan tampil di sini."));
            return;
        }

        List<LangkahPlaybook> langkah = insiden.getPlaybook().getLangkah().stream()
                .sorted(Comparator.comparingInt(LangkahPlaybook::urutan))
                .toList();
        int persen = insiden.getPlaybook().persenProgres(insiden);
        playbookName.setText(insiden.getPlaybook().getNama());
        playbookProgress.setValue(persen);
        playbookProgressText.setText(persen + "%");
        for (LangkahPlaybook langkahPlaybook : langkah) {
            boolean selesai = insiden.getTindakan().stream()
                    .anyMatch(tindakan -> tindakan.getJenis() == langkahPlaybook.jenis());
            JCheckBox cek = new JCheckBox();
            cek.setSelected(selesai);
            cek.setEnabled(false);
            cek.setOpaque(false);
            JTextArea instruksi = area(1);
            instruksi.setFont(Tema.FONT.deriveFont(11f));
            instruksi.setForeground(Tema.TEKS);
            instruksi.setText(langkahPlaybook.urutan() + ". " + langkahPlaybook.instruksi()
                    + (langkahPlaybook.wajib() ? " · WAJIB" : ""));
            JPanel baris = new JPanel(new BorderLayout(6, 0));
            baris.setOpaque(false);
            baris.add(cek, BorderLayout.WEST);
            baris.add(instruksi, BorderLayout.CENTER);
            aturLebarPenuh(baris);
            playbookSteps.add(baris);
        }
    }

    private static String ringkasan(Insiden insiden) {
        return insiden.getDeskripsi() + detailKategori(insiden);
    }

    private static String detailKategori(Insiden insiden) {
        if (insiden instanceof InsidenMalware malware) {
            return "\n\nJumlah perangkat terinfeksi: " + malware.getJumlahPerangkatTerinfeksi()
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
                .map(entri -> entri.getWaktu().format(FORMAT_WAKTU)
                        + " · " + entri.getAktor()
                        + " — " + entri.getCatatan()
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
        requestInfo.setEnabled(handling && petugas.boleh(Aksi.MINTA_INFO));
        escalate.setEnabled(assigned && (assignedStatus || handling));
        resolve.setEnabled(handling && !selected.getTindakan().isEmpty());
        exportSummary.setEnabled(selected != null);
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

    private void mintaInfo() {
        if (selected == null) {
            return;
        }
        String pertanyaan = tampilkanDialog("Minta informasi", "Pertanyaan untuk pelapor");
        if (pertanyaan == null) {
            return;
        }
        jalankanOperasi(
                () -> manager.mintaInfo(selected.getId(), pertanyaan, petugas),
                "Permintaan informasi dikirim kepada pelapor.");
    }

    private void selesaikan() {
        if (selected == null || selected.getAnalis() == null) {
            return;
        }
        boolean adaLangkahWajib = selected.getPlaybook().langkahBelumSelesai(selected).stream()
                .anyMatch(LangkahPlaybook::wajib);
        if (adaLangkahWajib && !konfirmasiLangkahWajib()) {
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

    private boolean konfirmasiLangkahWajib() {
        List<String> belumLengkap = selected.getPlaybook().langkahBelumSelesai(selected).stream()
                .filter(LangkahPlaybook::wajib)
                .map(LangkahPlaybook::instruksi)
                .toList();
        JDialog dialog = new JDialog(
                SwingUtilities.getWindowAncestor(this),
                "Langkah wajib belum lengkap",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        KartuPanel content = new KartuPanel();
        content.setLayout(new BorderLayout(0, 12));
        JLabel warning = new JLabel(
                "<html>Langkah wajib berikut belum dicatat:<br>"
                + String.join("<br>", belumLengkap)
                + "<br><br>Apakah Anda tetap ingin menyelesaikan insiden?</html>");
        warning.setFont(Tema.FONT.deriveFont(12f));
        warning.setForeground(Tema.TEKS);
        content.add(warning, BorderLayout.CENTER);

        AtomicReference<Boolean> lanjut = new AtomicReference<>(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton batal = new TombolSekunder("Periksa kembali");
        batal.addActionListener(event -> dialog.dispose());
        JButton teruskan = new TombolPrimer("Tetap selesaikan");
        teruskan.addActionListener(event -> {
            lanjut.set(true);
            dialog.dispose();
        });
        buttons.add(batal);
        buttons.add(teruskan);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.setSize(500, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return lanjut.get();
    }

    private void eksporRingkasan() {
        if (selected == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("insiden-" + selected.getId() + ".txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            manager.eksporRingkasan(selected.getId(), chooser.getSelectedFile().toPath());
            notification.setForeground(Tema.RISIKO_RENDAH);
            notification.setText("Ringkasan berhasil diekspor.");
        } catch (EksporGagalException | InsidenTidakValidException | IllegalStateException ex) {
            notification.setForeground(Tema.RISIKO_KRITIS);
            notification.setText(ex.getMessage());
        }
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

    private static final class TitikRiwayat extends JComponent {

        private TitikRiwayat() {
            setPreferredSize(new Dimension(10, 14));
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) graphics.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Tema.RISIKO_RENDAH);
            g2.fillRoundRect(4, 5, 2, Math.max(0, getHeight() - 5), 2, 2);
            g2.fillOval(1, 0, 8, 8);
            g2.dispose();
        }
    }
}
