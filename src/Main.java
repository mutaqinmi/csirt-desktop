import cyberrespond.repository.JdbcAnalisRepository;
import cyberrespond.repository.JdbcInsidenRepository;
import cyberrespond.repository.JdbcNotifikasiRepository;
import cyberrespond.repository.KoneksiDatabase;
import cyberrespond.model.Pengguna;
import cyberrespond.service.InsidenManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import ui.MainFrame;
import ui.PilihPeranDialog;
import ui.Sesi;
import ui.Tema;

public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        Tema.pasang();
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        try {
            KoneksiDatabase database = KoneksiDatabase.getInstance();
            database.inisialisasiSkema();
            JdbcAnalisRepository analisRepository = new JdbcAnalisRepository(database);
            JdbcNotifikasiRepository notifikasiRepository = new JdbcNotifikasiRepository(database);
            JdbcInsidenRepository insidenRepository =
                    new JdbcInsidenRepository(database, analisRepository);
            InsidenManager manager =
                    new InsidenManager(insidenRepository, analisRepository, notifikasiRepository);
            Pengguna pengguna = PilihPeranDialog.pilih(null, null);
            if (pengguna == null) {
                return;
            }
            new MainFrame(manager, new Sesi(pengguna)).setVisible(true);
        } catch (SQLException | IllegalStateException ex) {
            LOGGER.log(Level.SEVERE, "CyberRespond gagal diinisialisasi.", ex);
            JOptionPane.showMessageDialog(
                    null,
                    "Aplikasi gagal membuka database.\n" + ex.getMessage(),
                    "Inisialisasi gagal",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
