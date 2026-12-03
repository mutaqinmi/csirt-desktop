package ui;

import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.service.InsidenManager;
import cyberrespond.service.StrategiPenugasan;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.DefaultListCellRenderer;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import ui.komponen.EmptyState;
import ui.komponen.KartuPanel;
import ui.komponen.InputModern;

public class TimAnalisPanel extends JPanel {

    private final InsidenManager manager;
    private final JComboBox<StrategiPenugasan> strategi = new JComboBox<>();
    private final JLabel deskripsiStrategi = new JLabel(" ");
    private final JPanel daftarKartu = new JPanel(new GridLayout(0, 2, 14, 14));

    public TimAnalisPanel(InsidenManager manager) {
        super(new BorderLayout(0, 18));
        this.manager = Objects.requireNonNull(manager);
        setOpaque(false);
        add(createHeading(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);
        strategi.addActionListener(event -> pilihStrategi());
        refresh();
    }

    public void refresh() {
        daftarKartu.removeAll();
        manager.daftarAnalis().stream()
                .sorted(Comparator.comparingInt(Analis::getId))
                .map(this::createAnalisCard)
                .forEach(daftarKartu::add);
        if (daftarKartu.getComponentCount() == 0) {
            daftarKartu.add(new EmptyState("Belum ada analis", "Data analis belum tersedia."));
        }
        daftarKartu.revalidate();
        daftarKartu.repaint();
        pilihStrategiTersimpan();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Tim Analis");
        title.setFont(Tema.judulFont(32));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Spesialisasi, kapasitas, dan beban tugas aktif analis.");
        subtitle.setFont(Tema.FONT.deriveFont(14f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        heading.add(title);
        heading.add(subtitle);
        return heading;
    }

    private JPanel createBody() {
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(createStrategyCard(), BorderLayout.NORTH);

        daftarKartu.setOpaque(false);
        JScrollPane scroll = new JScrollPane(daftarKartu);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        body.add(scroll, BorderLayout.CENTER);
        return body;
    }

    private KartuPanel createStrategyCard() {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(12, 8));
        card.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel labels = new JPanel(new GridLayout(0, 1, 0, 4));
        labels.setOpaque(false);
        JLabel title = new JLabel("Strategi penugasan");
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 14f));
        title.setForeground(Tema.TEKS);
        deskripsiStrategi.setFont(Tema.FONT.deriveFont(12f));
        deskripsiStrategi.setForeground(Tema.TEKS_REDUP);
        labels.add(title);
        labels.add(deskripsiStrategi);

        for (StrategiPenugasan pilihan : manager.daftarStrategi()) {
            strategi.addItem(pilihan);
        }
        strategi.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof StrategiPenugasan item) {
                    setText(item.getNama());
                }
                return this;
            }
        });
        InputModern.gaya(strategi);
        card.add(labels, BorderLayout.CENTER);
        card.add(strategi, BorderLayout.EAST);
        return card;
    }

    private KartuPanel createAnalisCard(Analis analis) {
        KartuPanel card = new KartuPanel();
        card.setLayout(new BorderLayout(0, 10));
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        JLabel nama = new JLabel(analis.getNama());
        nama.setFont(Tema.FONT.deriveFont(Font.BOLD, 16f));
        nama.setForeground(Tema.TEKS);
        JLabel level = new JLabel(analis.getLevel());
        level.setOpaque(true);
        level.setBackground(Tema.AKSEN_MUDA);
        level.setForeground(Tema.AKSEN_GELAP);
        level.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        heading.add(nama, BorderLayout.CENTER);
        heading.add(level, BorderLayout.EAST);

        JPanel content = new JPanel(new GridLayout(0, 1, 0, 7));
        content.setOpaque(false);
        JLabel spesialisasi = new JLabel("Spesialisasi: " + teksSpesialisasi(analis));
        spesialisasi.setFont(Tema.FONT.deriveFont(12f));
        spesialisasi.setForeground(Tema.TEKS_REDUP);
        JProgressBar beban = new JProgressBar(0, analis.kapasitasMaks());
        beban.setValue(analis.getBebanKerja());
        beban.setStringPainted(true);
        beban.setString(analis.getBebanKerja() + "/" + analis.kapasitasMaks());
        beban.setForeground(analis.tersedia() ? Tema.AKSEN_GELAP : Tema.RISIKO_KRITIS);
        beban.setBackground(Tema.NONAKTIF);
        JPanel tugas = new JPanel();
        tugas.setOpaque(false);
        tugas.setLayout(new javax.swing.BoxLayout(tugas, javax.swing.BoxLayout.Y_AXIS));
        JLabel judulTugas = new JLabel("Insiden aktif");
        judulTugas.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        judulTugas.setForeground(Tema.TEKS);
        tugas.add(judulTugas);
        if (analis.getTugasAktif().isEmpty()) {
            JLabel kosong = new JLabel("Tidak ada tugas aktif.");
            kosong.setFont(Tema.FONT.deriveFont(11f));
            kosong.setForeground(Tema.TEKS_REDUP);
            tugas.add(kosong);
        } else {
            for (Insiden insiden : analis.getTugasAktif()) {
                JLabel item = new JLabel("#" + insiden.getId() + " · " + insiden.getJudul()
                        + " (" + insiden.getStatus() + ")");
                item.setFont(Tema.FONT.deriveFont(11f));
                item.setForeground(Tema.TEKS_REDUP);
                tugas.add(item);
            }
        }
        content.add(spesialisasi);
        content.add(beban);
        content.add(tugas);
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private void pilihStrategi() {
        StrategiPenugasan dipilih = (StrategiPenugasan) strategi.getSelectedItem();
        if (dipilih == null) {
            return;
        }
        manager.setStrategiPenugasan(dipilih);
        deskripsiStrategi.setText(dipilih.getDeskripsi());
    }

    private void pilihStrategiTersimpan() {
        StrategiPenugasan aktif = manager.getStrategiPenugasan();
        for (int index = 0; index < strategi.getItemCount(); index++) {
            StrategiPenugasan pilihan = strategi.getItemAt(index);
            if (pilihan.getClass().equals(aktif.getClass())) {
                strategi.setSelectedItem(pilihan);
                deskripsiStrategi.setText(pilihan.getDeskripsi());
                return;
            }
        }
    }

    private static String teksSpesialisasi(Analis analis) {
        if (analis.getSpesialisasi().isEmpty()) {
            return "Belum ditentukan";
        }
        return analis.getSpesialisasi().stream()
                .sorted(Comparator.comparing(KategoriAncaman::name))
                .map(KategoriAncaman::name)
                .map(nama -> nama.replace('_', ' '))
                .collect(Collectors.joining(", "));
    }
}
