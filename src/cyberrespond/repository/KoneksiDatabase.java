package cyberrespond.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class KoneksiDatabase {

    private static final String DATABASE_URL_PROPERTY = "cyberrespond.database.url";

    private final String url;
    private final Path directory;

    private KoneksiDatabase() {
        String configuredUrl = System.getProperty(DATABASE_URL_PROPERTY);
        if (configuredUrl != null && !configuredUrl.isBlank()) {
            url = configuredUrl;
            directory = null;
        } else {
            Path databaseFile = Path.of(
                    System.getProperty("user.home"), ".cyberrespond", "cyberrespond.db");
            url = "jdbc:sqlite:" + databaseFile;
            directory = databaseFile.getParent();
        }
    }

    private static class InstanceHolder {

        private static final KoneksiDatabase INSTANCE = new KoneksiDatabase();
    }

    public static KoneksiDatabase getInstance() {
        return InstanceHolder.INSTANCE;
    }

    public Connection getKoneksi() throws SQLException {
        if (directory != null) {
            try {
                Files.createDirectories(directory);
            } catch (IOException ex) {
                throw new SQLException("Tidak dapat membuat direktori database.", ex);
            }
        }

        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException ex) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                ex.addSuppressed(closeException);
            }
            throw ex;
        }
        return connection;
    }

    public void inisialisasiSkema() throws SQLException {
        try (Connection connection = getKoneksi();
                Statement statement = connection.createStatement()) {
            connection.setAutoCommit(true);
            statement.execute("PRAGMA foreign_keys = OFF");
            connection.setAutoCommit(false);
            try {
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS analis (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      nama TEXT NOT NULL,
                      level TEXT NOT NULL CHECK (level IN ('JUNIOR','SENIOR')),
                      spesialisasi TEXT
                    )
                    """);
                migrasiSpesialisasi(statement);
                buatTabelInsiden(statement, "insiden");
                migrasiStatusInsiden(statement);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS tindakan (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      insiden_id INTEGER NOT NULL REFERENCES insiden(id),
                      jenis TEXT NOT NULL,
                      deskripsi TEXT NOT NULL,
                      waktu TEXT NOT NULL,
                      analis_id INTEGER NOT NULL REFERENCES analis(id)
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS riwayat (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      insiden_id INTEGER NOT NULL REFERENCES insiden(id),
                      waktu TEXT NOT NULL,
                      aktor TEXT NOT NULL,
                      status_lama TEXT,
                      status_baru TEXT NOT NULL,
                      catatan TEXT
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS notifikasi (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      insiden_id INTEGER NOT NULL REFERENCES insiden(id),
                      peran_tujuan TEXT NOT NULL CHECK (
                        peran_tujuan IN ('PELAPOR','PETUGAS_SOC')
                      ),
                      nama_penerima TEXT,
                      pesan TEXT NOT NULL,
                      waktu TEXT NOT NULL,
                      dibaca INTEGER NOT NULL DEFAULT 0 CHECK (dibaca IN (0,1))
                    )
                    """);
                statement.execute("""
                    CREATE INDEX IF NOT EXISTS idx_insiden_status_risiko
                    ON insiden(status, tingkat_risiko, skor_risiko)
                    """);
                statement.execute("""
                    CREATE INDEX IF NOT EXISTS idx_tindakan_insiden
                    ON tindakan(insiden_id, id)
                    """);
                statement.execute("""
                    CREATE INDEX IF NOT EXISTS idx_riwayat_insiden
                    ON riwayat(insiden_id, id)
                    """);
                statement.execute("""
                    CREATE INDEX IF NOT EXISTS idx_notifikasi_tujuan_waktu
                    ON notifikasi(peran_tujuan, nama_penerima, waktu, id)
                    """);
                seedAnalis(statement);
                connection.commit();
                connection.setAutoCommit(true);
                statement.execute("PRAGMA foreign_keys = ON");
            } catch (SQLException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }
                throw ex;
            }
        }
    }

    private static void migrasiSpesialisasi(Statement statement) throws SQLException {
        boolean adaKolom = false;
        try (var columns = statement.executeQuery("PRAGMA table_info(analis)")) {
            while (columns.next()) {
                if ("spesialisasi".equalsIgnoreCase(columns.getString("name"))) {
                    adaKolom = true;
                    break;
                }
            }
        }
        if (!adaKolom) {
            statement.execute("ALTER TABLE analis ADD COLUMN spesialisasi TEXT");
        }

        statement.executeUpdate("""
            UPDATE analis SET nama = 'Rina'
            WHERE nama = 'Analis Junior 1' AND level = 'JUNIOR'
            """);
        statement.executeUpdate("""
            UPDATE analis SET nama = 'Dimas'
            WHERE nama = 'Analis Junior 2' AND level = 'JUNIOR'
            """);
        statement.executeUpdate("""
            UPDATE analis SET nama = 'Budi'
            WHERE nama = 'Analis Senior 1' AND level = 'SENIOR'
            """);
        statement.executeUpdate("""
            UPDATE analis SET nama = 'Sari'
            WHERE nama = 'Analis Senior 2' AND level = 'SENIOR'
            """);
        isiSpesialisasiSeed(statement, "Rina", "JUNIOR", "PHISHING");
        isiSpesialisasiSeed(statement, "Dimas", "JUNIOR", "DDOS");
        isiSpesialisasiSeed(statement, "Budi", "SENIOR", "MALWARE");
        isiSpesialisasiSeed(statement, "Sari", "SENIOR", "KEBOCORAN_DATA");
    }

    private static void isiSpesialisasiSeed(
            Statement statement, String nama, String level, String kategori) throws SQLException {
        try (var update = statement.getConnection().prepareStatement("""
                UPDATE analis SET spesialisasi = ?
                WHERE nama = ? AND level = ?
                  AND (spesialisasi IS NULL OR trim(spesialisasi) = '')
                """)) {
            update.setString(1, kategori);
            update.setString(2, nama);
            update.setString(3, level);
            update.executeUpdate();
        }
    }

    private static void migrasiStatusInsiden(Statement statement) throws SQLException {
        String sql;
        try (var result = statement.executeQuery(
                "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'insiden'")) {
            if (!result.next()) {
                throw new SQLException("Skema tabel insiden tidak ditemukan.");
            }
            sql = result.getString("sql");
        }
        if (sql != null && sql.contains("'MENUNGGU_INFO'")
                && sql.contains("'DITUTUP'") && sql.contains("'DIBUKA_KEMBALI'")) {
            return;
        }

        statement.execute("DROP TABLE IF EXISTS insiden_migrasi");
        buatTabelInsiden(statement, "insiden_migrasi");
        String kolom = """
            id, kategori, judul, deskripsi, waktu_lapor, dampak, kemungkinan,
            skor_risiko, tingkat_risiko, status, ringkasan, detail,
            pelapor_nama, pelapor_departemen, analis_id
            """;
        statement.execute("INSERT INTO insiden_migrasi (" + kolom + ") SELECT "
                + kolom + " FROM insiden");
        statement.execute("DROP TABLE insiden");
        statement.execute("ALTER TABLE insiden_migrasi RENAME TO insiden");
    }

    private static void buatTabelInsiden(Statement statement, String namaTabel)
            throws SQLException {
        statement.execute("""
            CREATE TABLE IF NOT EXISTS %s (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              kategori TEXT NOT NULL CHECK (
                kategori IN ('MALWARE','PHISHING','DDOS','KEBOCORAN_DATA')
              ),
              judul TEXT NOT NULL,
              deskripsi TEXT NOT NULL,
              waktu_lapor TEXT NOT NULL,
              dampak INTEGER NOT NULL CHECK (dampak BETWEEN 1 AND 5),
              kemungkinan INTEGER NOT NULL CHECK (kemungkinan BETWEEN 1 AND 5),
              skor_risiko INTEGER CHECK (skor_risiko BETWEEN 0 AND 100),
              tingkat_risiko TEXT CHECK (
                tingkat_risiko IS NULL OR
                tingkat_risiko IN ('RENDAH','SEDANG','TINGGI','KRITIS')
              ),
              status TEXT NOT NULL CHECK (
                status IN ('BARU','DITRIAGE','DITUGASKAN','DALAM_PENANGANAN',
                           'DIESKALASI','MENUNGGU_INFO','SELESAI','DITUTUP',
                           'DIBUKA_KEMBALI')
              ),
              ringkasan TEXT,
              detail TEXT,
              pelapor_nama TEXT NOT NULL,
              pelapor_departemen TEXT,
              analis_id INTEGER REFERENCES analis(id)
            )
            """.formatted(namaTabel));
    }

    private static void seedAnalis(Statement statement) throws SQLException {
        try (var result = statement.executeQuery("SELECT COUNT(*) FROM analis")) {
            if (!result.next()) {
                throw new SQLException("Tidak dapat memeriksa data awal analis.");
            }
            if (result.getInt(1) != 0) {
                return;
            }
        }
        try (var seed = statement.getConnection().prepareStatement(
                "INSERT INTO analis(nama, level, spesialisasi) VALUES (?, ?, ?)")) {
            addSeed(seed, "Rina", "JUNIOR", "PHISHING");
            addSeed(seed, "Dimas", "JUNIOR", "DDOS");
            addSeed(seed, "Budi", "SENIOR", "MALWARE");
            addSeed(seed, "Sari", "SENIOR", "KEBOCORAN_DATA");
            seed.executeBatch();
        }
    }

    private static void addSeed(
            java.sql.PreparedStatement statement, String nama, String level, String spesialisasi)
            throws SQLException {
        statement.setString(1, nama);
        statement.setString(2, level);
        statement.setString(3, spesialisasi);
        statement.addBatch();
    }
}
