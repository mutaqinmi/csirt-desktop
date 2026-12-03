package cyberrespond.repository;

import cyberrespond.model.Analis;
import cyberrespond.model.AnalisJunior;
import cyberrespond.model.AnalisSenior;
import cyberrespond.model.KategoriAncaman;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class JdbcAnalisRepository implements AnalisRepository {

    private final KoneksiDatabase database;
    private final Map<Integer, Analis> cache = new LinkedHashMap<>();

    public JdbcAnalisRepository(KoneksiDatabase database) {
        this.database = Objects.requireNonNull(database, "KoneksiDatabase wajib diisi.");
    }

    @Override
    public synchronized Optional<Analis> cariById(int id) {
        Analis cached = cache.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }

        String sql = "SELECT id, nama, level, spesialisasi FROM analis WHERE id = ?";
        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                Analis analis = buatAnalis(
                        result.getInt("id"),
                        result.getString("nama"),
                        result.getString("level"),
                        result.getString("spesialisasi"));
                cache.put(analis.getId(), analis);
                return Optional.of(analis);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca data analis dari SQLite.", ex);
        }
    }

    @Override
    public synchronized List<Analis> semuaAnalis() {
        List<AnalisRow> rows = new ArrayList<>();
        String sql = "SELECT id, nama, level, spesialisasi FROM analis ORDER BY id";
        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                rows.add(new AnalisRow(
                        result.getInt("id"),
                        result.getString("nama"),
                        result.getString("level"),
                        result.getString("spesialisasi")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca daftar analis dari SQLite.", ex);
        }

        List<Analis> analis = new ArrayList<>(rows.size());
        for (AnalisRow row : rows) {
            Analis current = cache.computeIfAbsent(
                    row.id(), id -> buatAnalis(
                            row.id(), row.nama(), row.level(), row.spesialisasi()));
            analis.add(current);
        }
        return List.copyOf(analis);
    }

    private static Analis buatAnalis(int id, String nama, String level, String spesialisasi) {
        Set<KategoriAncaman> kategori = bacaSpesialisasi(spesialisasi);
        return switch (level) {
            case "JUNIOR" -> new AnalisJunior(id, nama, kategori);
            case "SENIOR" -> new AnalisSenior(id, nama, kategori);
            default -> throw new IllegalStateException("Level analis di database tidak dikenal: " + level);
        };
    }

    private static Set<KategoriAncaman> bacaSpesialisasi(String nilai) {
        if (nilai == null || nilai.isBlank()) {
            return Set.of();
        }
        return java.util.Arrays.stream(nilai.split(",", -1))
                .map(String::trim)
                .map(KategoriAncaman::valueOf)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private record AnalisRow(int id, String nama, String level, String spesialisasi) {
    }
}
