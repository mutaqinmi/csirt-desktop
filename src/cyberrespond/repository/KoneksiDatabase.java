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
            connection.setAutoCommit(false);
            try {
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS analis (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      nama TEXT NOT NULL,
                      level TEXT NOT NULL CHECK (level IN ('JUNIOR','SENIOR'))
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS insiden (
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
                                   'DIESKALASI','SELESAI')
                      ),
                      ringkasan TEXT,
                      detail TEXT,
                      pelapor_nama TEXT NOT NULL,
                      pelapor_departemen TEXT,
                      analis_id INTEGER REFERENCES analis(id)
                    )
                    """);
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
                seedAnalis(statement);
                connection.commit();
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
                "INSERT INTO analis(nama, level) VALUES (?, ?)")) {
            addSeed(seed, "Analis Junior 1", "JUNIOR");
            addSeed(seed, "Analis Junior 2", "JUNIOR");
            addSeed(seed, "Analis Senior 1", "SENIOR");
            addSeed(seed, "Analis Senior 2", "SENIOR");
            seed.executeBatch();
        }
    }

    private static void addSeed(java.sql.PreparedStatement statement, String nama, String level)
            throws SQLException {
        statement.setString(1, nama);
        statement.setString(2, level);
        statement.addBatch();
    }
}
