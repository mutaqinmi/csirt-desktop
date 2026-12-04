package cyberrespond.repository;

import cyberrespond.model.Notifikasi;
import cyberrespond.model.PeranPengguna;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class JdbcNotifikasiRepository implements NotifikasiRepository {

    private final KoneksiDatabase database;

    public JdbcNotifikasiRepository(KoneksiDatabase database) {
        this.database = Objects.requireNonNull(database, "KoneksiDatabase wajib diisi.");
    }

    @Override
    public void simpan(Notifikasi notifikasi) {
        Objects.requireNonNull(notifikasi, "Notifikasi wajib diisi.");
        String sql = notifikasi.getId() == 0
                ? """
                    INSERT INTO notifikasi(
                      insiden_id, peran_tujuan, nama_penerima, pesan, waktu, dibaca
                    ) VALUES (?, ?, ?, ?, ?, ?)
                    """
                : """
                    INSERT INTO notifikasi(
                      id, insiden_id, peran_tujuan, nama_penerima, pesan, waktu, dibaca
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT(id) DO UPDATE SET
                      insiden_id = excluded.insiden_id,
                      peran_tujuan = excluded.peran_tujuan,
                      nama_penerima = excluded.nama_penerima,
                      pesan = excluded.pesan,
                      waktu = excluded.waktu,
                      dibaca = excluded.dibaca
                    """;
        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            int parameter = 1;
            if (notifikasi.getId() != 0) {
                statement.setInt(parameter++, notifikasi.getId());
            }
            statement.setInt(parameter++, notifikasi.getIdInsiden());
            statement.setString(parameter++, notifikasi.getPeranTujuan().name());
            setNullable(statement, parameter++, notifikasi.getNamaPenerima());
            statement.setString(parameter++, notifikasi.getPesan());
            statement.setString(parameter++, notifikasi.getWaktu().toString());
            statement.setInt(parameter, notifikasi.isDibaca() ? 1 : 0);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException(
                    "Gagal menyimpan notifikasi untuk insiden "
                    + notifikasi.getIdInsiden() + " ke SQLite.", ex);
        }
    }

    @Override
    public List<Notifikasi> untuk(PeranPengguna peran, String nama) {
        Objects.requireNonNull(peran, "Peran tujuan wajib diisi.");
        String sql = peran == PeranPengguna.PETUGAS_SOC
                ? """
                    SELECT id, insiden_id, peran_tujuan, nama_penerima, pesan, waktu, dibaca
                    FROM notifikasi
                    WHERE peran_tujuan = ?
                    ORDER BY waktu DESC, id DESC
                    """
                : """
                    SELECT id, insiden_id, peran_tujuan, nama_penerima, pesan, waktu, dibaca
                    FROM notifikasi
                    WHERE peran_tujuan = ? AND lower(nama_penerima) = lower(?)
                    ORDER BY waktu DESC, id DESC
                    """;
        if (peran == PeranPengguna.PELAPOR) {
            validasiNama(nama);
        }

        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, peran.name());
            if (peran == PeranPengguna.PELAPOR) {
                statement.setString(2, nama.trim());
            }
            try (ResultSet result = statement.executeQuery()) {
                List<Notifikasi> notifikasi = new ArrayList<>();
                while (result.next()) {
                    notifikasi.add(bacaNotifikasi(result));
                }
                return List.copyOf(notifikasi);
            }
        } catch (SQLException | IllegalArgumentException | DateTimeParseException ex) {
            throw new IllegalStateException("Gagal membaca notifikasi dari SQLite.", ex);
        }
    }

    @Override
    public void tandaiDibaca(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID notifikasi harus positif.");
        }
        String sql = "UPDATE notifikasi SET dibaca = 1 WHERE id = ?";
        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Notifikasi dengan ID " + id + " tidak ditemukan.");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memperbarui status baca notifikasi.", ex);
        }
    }

    @Override
    public int jumlahBelumDibaca(PeranPengguna peran, String nama) {
        Objects.requireNonNull(peran, "Peran tujuan wajib diisi.");
        String sql = peran == PeranPengguna.PETUGAS_SOC
                ? "SELECT COUNT(*) FROM notifikasi WHERE peran_tujuan = ? AND dibaca = 0"
                : """
                    SELECT COUNT(*) FROM notifikasi
                    WHERE peran_tujuan = ? AND dibaca = 0
                      AND lower(nama_penerima) = lower(?)
                    """;
        if (peran == PeranPengguna.PELAPOR) {
            validasiNama(nama);
        }

        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, peran.name());
            if (peran == PeranPengguna.PELAPOR) {
                statement.setString(2, nama.trim());
            }
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Tidak dapat menghitung notifikasi yang belum dibaca.");
                }
                return result.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(
                    "Gagal menghitung notifikasi yang belum dibaca.", ex);
        }
    }

    private static Notifikasi bacaNotifikasi(ResultSet result)
            throws SQLException {
        try {
            return new Notifikasi(
                    result.getInt("id"),
                    result.getInt("insiden_id"),
                    PeranPengguna.valueOf(result.getString("peran_tujuan")),
                    result.getString("nama_penerima"),
                    result.getString("pesan"),
                    LocalDateTime.parse(result.getString("waktu")),
                    result.getInt("dibaca") != 0);
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new SQLException("Data notifikasi tersimpan tidak valid.", ex);
        }
    }

    private static void validasiNama(String nama) {
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama penerima wajib diisi.");
        }
    }

    private static void setNullable(PreparedStatement statement, int parameter, String value)
            throws SQLException {
        if (value == null) {
            statement.setNull(parameter, Types.VARCHAR);
        } else {
            statement.setString(parameter, value);
        }
    }
}
