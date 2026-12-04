package ui;

import cyberrespond.model.Pelapor;
import cyberrespond.model.Pengguna;
import cyberrespond.model.PetugasSOC;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import ui.komponen.InputModern;
import ui.komponen.KartuPanel;
import ui.komponen.TombolPrimer;
import ui.komponen.TombolSekunder;

public class PilihPeranDialog extends JDialog {

    private final JToggleButton opsiPelapor = new JToggleButton(
            "<html><b>Pelapor</b><br>Laporkan dan pantau insiden Anda.</html>");
    private final JToggleButton opsiPetugas = new JToggleButton(
            "<html><b>Petugas SOC</b><br>Tinjau dan tangani laporan insiden.</html>");
    private final JPanel formPelapor = new JPanel(new GridLayout(0, 1, 0, 8));
    private final JTextField nama = new JTextField();
    private final JTextField departemen = new JTextField();
    private final JLabel validasi = new JLabel(" ");
    private Pengguna penggunaTerpilih;

    private PilihPeranDialog(Window pemilik, Pengguna penggunaAktif) {
        super(pemilik, "Masuk sebagai", Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel isi = new JPanel(new BorderLayout(0, 16));
        isi.setBackground(Tema.LATAR);
        isi.setBorder(BorderFactory.createEmptyBorder(24, 24, 20, 24));
        isi.add(createHeading(), BorderLayout.NORTH);
        isi.add(createBody(penggunaAktif), BorderLayout.CENTER);
        isi.add(createFooter(), BorderLayout.SOUTH);
        setContentPane(isi);
        pack();
        setMinimumSize(new Dimension(520, getHeight()));
        setLocationRelativeTo(pemilik);
    }

    public static Pengguna pilih(Window pemilik, Pengguna penggunaAktif) {
        PilihPeranDialog dialog = new PilihPeranDialog(pemilik, penggunaAktif);
        dialog.setVisible(true);
        Pengguna terpilih = dialog.penggunaTerpilih;
        dialog.dispose();
        return terpilih;
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Masuk sebagai");
        title.setFont(Tema.judulFont(28));
        title.setForeground(Tema.TEKS);
        JLabel subtitle = new JLabel("Pilih peran yang akan digunakan dalam sesi ini.");
        subtitle.setFont(Tema.FONT.deriveFont(13f));
        subtitle.setForeground(Tema.TEKS_REDUP);
        heading.add(title);
        heading.add(subtitle);
        return heading;
    }

    private JPanel createBody(Pengguna penggunaAktif) {
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);

        ButtonGroup pilihanPeran = new ButtonGroup();
        pilihanPeran.add(opsiPelapor);
        pilihanPeran.add(opsiPetugas);
        gayaOpsi(opsiPelapor);
        gayaOpsi(opsiPetugas);
        JPanel opsi = new JPanel(new GridLayout(1, 2, 10, 0));
        opsi.setOpaque(false);
        opsi.add(opsiPelapor);
        opsi.add(opsiPetugas);

        InputModern.gaya(nama);
        InputModern.gaya(departemen);
        formPelapor.setOpaque(false);
        formPelapor.add(field("Nama pelapor", nama));
        formPelapor.add(field("Departemen", departemen));

        if (penggunaAktif instanceof Pelapor pelapor) {
            opsiPelapor.setSelected(true);
            nama.setText(pelapor.getNama());
            departemen.setText(pelapor.getDepartemen());
        } else if (penggunaAktif instanceof PetugasSOC) {
            opsiPetugas.setSelected(true);
        } else {
            opsiPelapor.setSelected(true);
        }
        opsiPelapor.addActionListener(event -> perbaruiPilihan());
        opsiPetugas.addActionListener(event -> perbaruiPilihan());
        perbaruiPilihan();

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(opsi, BorderLayout.NORTH);
        center.add(formPelapor, BorderLayout.CENTER);
        validasi.setFont(Tema.FONT.deriveFont(12f));
        validasi.setForeground(Tema.RISIKO_KRITIS);
        KartuPanel kartu = new KartuPanel();
        kartu.setLayout(new BorderLayout(0, 12));
        kartu.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        kartu.add(center, BorderLayout.CENTER);
        kartu.add(validasi, BorderLayout.SOUTH);
        body.add(kartu, BorderLayout.CENTER);
        return body;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JButton batal = new TombolSekunder("Batal");
        batal.addActionListener(event -> dispose());
        JButton lanjut = new TombolPrimer("Lanjutkan");
        lanjut.addActionListener(event -> pilihPengguna());
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tombol.setOpaque(false);
        tombol.add(batal);
        tombol.add(lanjut);
        footer.add(tombol, BorderLayout.SOUTH);
        return footer;
    }

    private static void gayaOpsi(JToggleButton opsi) {
        opsi.setHorizontalAlignment(SwingConstants.LEFT);
        opsi.setFocusPainted(false);
        opsi.setFont(Tema.FONT.deriveFont(12f));
        opsi.setForeground(Tema.TEKS);
        opsi.setBackground(Tema.KARTU);
        opsi.setPreferredSize(new Dimension(220, 76));
        opsi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.GARIS, 1, true),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
    }

    private static JPanel field(String label, JTextField input) {
        JPanel field = new JPanel(new BorderLayout(0, 6));
        field.setOpaque(false);
        JLabel title = new JLabel(label);
        title.setFont(Tema.FONT.deriveFont(Font.BOLD, 12f));
        title.setForeground(Tema.TEKS);
        field.add(title, BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        return field;
    }

    private void perbaruiPilihan() {
        formPelapor.setVisible(opsiPelapor.isSelected());
        validasi.setText(" ");
        revalidate();
        pack();
    }

    private void pilihPengguna() {
        try {
            penggunaTerpilih = opsiPelapor.isSelected()
                    ? new Pelapor(0, nama.getText(), departemen.getText())
                    : new PetugasSOC(0, "Petugas SOC");
            dispose();
        } catch (IllegalArgumentException ex) {
            validasi.setText(ex.getMessage());
        }
    }
}
