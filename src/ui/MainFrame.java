package ui;

import cyberrespond.service.InsidenManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;

public class MainFrame extends JFrame {

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color FOREGROUND = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);

    private final InsidenManager manager;

    public MainFrame(InsidenManager manager) {
        super("CyberRespond");
        this.manager = manager;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 640));
        setSize(1180, 760);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBackground(BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        root.add(createHeader(), BorderLayout.NORTH);
        JTabbedPane tabs = createTabs();
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedIndex() == 1) {
                antreanPanel.refresh();
            }
        });
        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);
    }

    private AntreanPanel antreanPanel;

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("CyberRespond");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        title.setForeground(FOREGROUND);

        JLabel subtitle = new JLabel("Simulasi penanganan insiden keamanan siber");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(MUTED);

        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.CENTER);
        header.add(titles, BorderLayout.WEST);
        return header;
    }

    private JTabbedPane createTabs() {
        JTabbedPane tabs = new JTabbedPane(SwingConstants.TOP);
        tabs.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        tabs.addTab("Pelapor", new FormLaporPanel(manager));
        tabs.addTab("Petugas SOC", createSocTab());
        return tabs;
    }

    private JPanel createSocTab() {
        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(18, 12, 12, 12));

        DetailInsidenPanel detailPanel = new DetailInsidenPanel(manager);
        antreanPanel = new AntreanPanel(manager, detailPanel::tampilkan);
        detailPanel.setOnChanged(ignored -> antreanPanel.refresh());
        content.add(antreanPanel, BorderLayout.CENTER);
        content.add(detailPanel, BorderLayout.EAST);
        detailPanel.setPreferredSize(new Dimension(350, 0));
        return content;
    }
}
