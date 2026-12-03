package ui;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import javax.swing.UIManager;

public final class Tema {

    public static final Color LATAR = Color.decode("#F3F7F4");
    public static final Color KARTU = Color.decode("#FFFFFF");
    public static final Color GARIS = Color.decode("#DDE6E0");
    public static final Color TEKS = Color.decode("#14201A");
    public static final Color TEKS_REDUP = Color.decode("#6B7A72");
    public static final Color AKSEN = Color.decode("#3BDD4E");
    public static final Color AKSEN_MUDA = Color.decode("#BFEFCB");
    public static final Color AKSEN_GELAP = Color.decode("#14301C");
    public static final Color NONAKTIF = Color.decode("#E9EFEB");
    public static final Color NONAKTIF_TEKS = Color.decode("#9AA7A0");
    public static final Color LATAR_HOVER = Color.decode("#F0F4F1");
    public static final Color RISIKO_RENDAH = Color.decode("#2E9E5B");
    public static final Color RISIKO_SEDANG = Color.decode("#E0A100");
    public static final Color RISIKO_TINGGI = Color.decode("#E8590C");
    public static final Color RISIKO_KRITIS = Color.decode("#D6283B");
    public static final Font FONT = new Font(namaFont(), Font.PLAIN, 14);

    private Tema() {
    }

    public static void pasang() {
        if (!FlatLightLaf.setup()) {
            throw new IllegalStateException("Tema FlatLaf gagal dipasang.");
        }
        UIManager.put("defaultFont", FONT);
        UIManager.put("Button.arc", 14);
        UIManager.put("Component.arc", 14);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("Component.focusColor", AKSEN);
        UIManager.put("Component.borderColor", GARIS);
        UIManager.put("Component.focusedBorderColor", AKSEN);
        UIManager.put("TextField.margin", new java.awt.Insets(12, 12, 12, 12));
        UIManager.put("TextArea.margin", new java.awt.Insets(12, 12, 12, 12));
        UIManager.put("ComboBox.padding", new java.awt.Insets(0, 12, 0, 12));
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", GARIS);
        UIManager.put("Table.rowHeight", 48);
        UIManager.put("TableHeader.bottomSeparatorColor", GARIS);
        UIManager.put("TableHeader.background", LATAR);
        UIManager.put("TableHeader.foreground", TEKS_REDUP);
        UIManager.put("TabbedPane.showTabSeparators", true);
    }

    public static Font judulFont(float size) {
        return new Font("Georgia", Font.BOLD, Math.round(size));
    }

    private static String namaFont() {
        String[] tersedia = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        if (Arrays.asList(tersedia).contains("Inter")) {
            return "Inter";
        }
        if (Arrays.asList(tersedia).contains("Segoe UI")) {
            return "Segoe UI";
        }
        return Font.SANS_SERIF;
    }
}
