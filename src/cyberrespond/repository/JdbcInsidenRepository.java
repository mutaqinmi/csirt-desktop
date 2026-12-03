package cyberrespond.repository;

import cyberrespond.exception.InsidenTidakValidException;
import cyberrespond.model.Analis;
import cyberrespond.model.Insiden;
import cyberrespond.model.JenisTindakan;
import cyberrespond.model.KategoriAncaman;
import cyberrespond.model.Pelapor;
import cyberrespond.model.RiwayatPenanganan;
import cyberrespond.model.StatusInsiden;
import cyberrespond.model.TindakanPenanganan;
import cyberrespond.model.TingkatRisiko;
import cyberrespond.service.FormLaporan;
import cyberrespond.service.InsidenFactory;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

public class JdbcInsidenRepository implements InsidenRepository {

    private static final String SELECT_COLUMNS = """
        SELECT id, kategori, judul, deskripsi, waktu_lapor, dampak, kemungkinan,
               skor_risiko, tingkat_risiko, status, ringkasan, detail,
               pelapor_nama, pelapor_departemen, analis_id
        FROM insiden
        """;

    private final KoneksiDatabase database;
    private final AnalisRepository analisRepository;

    public JdbcInsidenRepository(KoneksiDatabase database, AnalisRepository analisRepository) {
        this.database = Objects.requireNonNull(database, "KoneksiDatabase wajib diisi.");
        this.analisRepository = Objects.requireNonNull(
                analisRepository, "AnalisRepository wajib diisi.");
    }

    @Override
    public void simpan(Insiden insiden) {
        Objects.requireNonNull(insiden, "Insiden wajib diisi.");
        try (Connection connection = database.getKoneksi()) {
            connection.setAutoCommit(false);
            try {
                simpanInduk(connection, insiden);
                simpanTindakanBaru(connection, insiden);
                simpanRiwayatBaru(connection, insiden);
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(
                    "Gagal menyimpan insiden " + insiden.getId() + " ke SQLite.", ex);
        }
    }

    @Override
    public Optional<Insiden> cariById(int id) {
        String sql = SELECT_COLUMNS + " WHERE id = ?";
        try (Connection connection = database.getKoneksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            BarisInsiden row;
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                row = bacaBaris(result);
            }
            return Optional.of(pulihkan(connection, row));
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca insiden " + id + " dari SQLite.", ex);
        }
    }

    @Override
    public List<Insiden> semua() {
        List<BarisInsiden> rows = new ArrayList<>();
        try (Connection connection = database.getKoneksi()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    SELECT_COLUMNS + " ORDER BY id");
                    ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(bacaBaris(result));
                }
            }
            List<Insiden> insiden = new ArrayList<>(rows.size());
            for (BarisInsiden row : rows) {
                insiden.add(pulihkan(connection, row));
            }
            insiden.sort(Comparator.naturalOrder());
            return List.copyOf(insiden);
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca daftar insiden dari SQLite.", ex);
        }
    }

    private static void simpanInduk(Connection connection, Insiden insiden) throws SQLException {
        String sql = """
            INSERT INTO insiden (
              id, kategori, judul, deskripsi, waktu_lapor, dampak, kemungkinan,
              skor_risiko, tingkat_risiko, status, ringkasan, detail,
              pelapor_nama, pelapor_departemen, analis_id
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
              kategori = excluded.kategori,
              judul = excluded.judul,
              deskripsi = excluded.deskripsi,
              waktu_lapor = excluded.waktu_lapor,
              dampak = excluded.dampak,
              kemungkinan = excluded.kemungkinan,
              skor_risiko = excluded.skor_risiko,
              tingkat_risiko = excluded.tingkat_risiko,
              status = excluded.status,
              ringkasan = excluded.ringkasan,
              detail = excluded.detail,
              pelapor_nama = excluded.pelapor_nama,
              pelapor_departemen = excluded.pelapor_departemen,
              analis_id = excluded.analis_id
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, insiden.getId());
            statement.setString(2, insiden.getKategori().name());
            statement.setString(3, insiden.getJudul());
            statement.setString(4, insiden.getDeskripsi());
            statement.setString(5, insiden.getWaktuLapor().toString());
            statement.setInt(6, insiden.getDampak());
            statement.setInt(7, insiden.getKemungkinan());
            if (insiden.getTingkatRisiko() == null) {
                statement.setNull(8, Types.INTEGER);
                statement.setNull(9, Types.VARCHAR);
            } else {
                statement.setInt(8, insiden.getSkorRisiko());
                statement.setString(9, insiden.getTingkatRisiko().name());
            }
            statement.setString(10, insiden.getStatus().name());
            setNullable(statement, 11, insiden.getRingkasanPenyelesaian());
            statement.setString(12, serialisasiDetail(insiden));
            statement.setString(13, insiden.getPelapor().getNama());
            setNullable(statement, 14, insiden.getPelapor().getDepartemen());
            if (insiden.getAnalis() == null) {
                statement.setNull(15, Types.INTEGER);
            } else {
                statement.setInt(15, insiden.getAnalis().getId());
            }
            statement.executeUpdate();
        }
    }

    private static void simpanTindakanBaru(Connection connection, Insiden insiden)
            throws SQLException {
        int tersimpan = hitungBaris(connection, "tindakan", insiden.getId());
        List<TindakanPenanganan> tindakan = insiden.getTindakan();
        if (tersimpan > tindakan.size()) {
            throw new SQLException("Jumlah tindakan tersimpan melebihi data pada model.");
        }
        String sql = """
            INSERT INTO tindakan(insiden_id, jenis, deskripsi, waktu, analis_id)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = tersimpan; index < tindakan.size(); index++) {
                TindakanPenanganan item = tindakan.get(index);
                statement.setInt(1, insiden.getId());
                statement.setString(2, item.getJenis().name());
                statement.setString(3, item.getDeskripsi());
                statement.setString(4, item.getWaktu().toString());
                statement.setInt(5, item.getPelaksana().getId());
                statement.addBatch();
            }
            if (tersimpan < tindakan.size()) {
                statement.executeBatch();
            }
        }
    }

    private static void simpanRiwayatBaru(Connection connection, Insiden insiden)
            throws SQLException {
        int tersimpan = hitungBaris(connection, "riwayat", insiden.getId());
        List<RiwayatPenanganan> riwayat = insiden.getRiwayat();
        if (tersimpan > riwayat.size()) {
            throw new SQLException("Jumlah riwayat tersimpan melebihi data pada model.");
        }
        String sql = """
            INSERT INTO riwayat(
              insiden_id, waktu, aktor, status_lama, status_baru, catatan
            ) VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = tersimpan; index < riwayat.size(); index++) {
                RiwayatPenanganan item = riwayat.get(index);
                statement.setInt(1, insiden.getId());
                statement.setString(2, item.getWaktu().toString());
                statement.setString(3, item.getAktor());
                if (item.getStatusLama() == null) {
                    statement.setNull(4, Types.VARCHAR);
                } else {
                    statement.setString(4, item.getStatusLama().name());
                }
                statement.setString(5, item.getStatusBaru().name());
                setNullable(statement, 6, item.getCatatan());
                statement.addBatch();
            }
            if (tersimpan < riwayat.size()) {
                statement.executeBatch();
            }
        }
    }

    private Insiden pulihkan(Connection connection, BarisInsiden row) throws SQLException {
        try {
            KategoriAncaman kategori = KategoriAncaman.valueOf(row.kategori());
            StatusInsiden status = StatusInsiden.valueOf(row.status());
            TingkatRisiko risiko = row.tingkatRisiko() == null
                    ? null
                    : TingkatRisiko.valueOf(row.tingkatRisiko());
            Pelapor pelapor = new Pelapor(0, row.pelaporNama(), row.pelaporDepartemen());
            FormLaporan form = new FormLaporan(
                    kategori,
                    row.judul(),
                    row.deskripsi(),
                    row.dampak(),
                    row.kemungkinan(),
                    parseDetail(row.detail()));
            Insiden insiden = new InsidenFactory(row.id())
                    .buatUntukPemulihan(row.id(), form, pelapor);
            Analis analis = row.analisId() == null
                    ? null
                    : analisRepository.cariById(row.analisId())
                            .orElseThrow(() -> new SQLException(
                                    "Analis " + row.analisId() + " pada insiden tidak ditemukan."));
            List<TindakanPenanganan> tindakan = bacaTindakan(connection, row.id());
            List<RiwayatPenanganan> riwayat = bacaRiwayat(connection, row.id());
            insiden.pulihkanKeadaan(
                    LocalDateTime.parse(row.waktuLapor()),
                    row.skorRisiko() == null ? 0 : row.skorRisiko(),
                    risiko,
                    status,
                    row.ringkasan(),
                    analis,
                    tindakan,
                    riwayat);
            return insiden;
        } catch (InsidenTidakValidException | IllegalArgumentException | DateTimeParseException ex) {
            throw new SQLException("Data insiden " + row.id() + " tidak valid.", ex);
        }
    }

    private List<TindakanPenanganan> bacaTindakan(Connection connection, int idInsiden)
            throws SQLException {
        List<TindakanPenanganan> tindakan = new ArrayList<>();
        String sql = """
            SELECT id, jenis, deskripsi, waktu, analis_id
            FROM tindakan WHERE insiden_id = ? ORDER BY id
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idInsiden);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Analis pelaksana = analisRepository.cariById(result.getInt("analis_id"))
                            .orElseThrow(() -> new SQLException("Analis pelaksana tindakan tidak ditemukan."));
                    tindakan.add(new TindakanPenanganan(
                            result.getInt("id"),
                            JenisTindakan.valueOf(result.getString("jenis")),
                            result.getString("deskripsi"),
                            LocalDateTime.parse(result.getString("waktu")),
                            pelaksana));
                }
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new SQLException("Data tindakan untuk insiden " + idInsiden + " tidak valid.", ex);
        }
        return tindakan;
    }

    private static List<RiwayatPenanganan> bacaRiwayat(Connection connection, int idInsiden)
            throws SQLException {
        List<RiwayatPenanganan> riwayat = new ArrayList<>();
        String sql = """
            SELECT waktu, aktor, status_lama, status_baru, catatan
            FROM riwayat WHERE insiden_id = ? ORDER BY id
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idInsiden);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String statusLama = result.getString("status_lama");
                    riwayat.add(new RiwayatPenanganan(
                            result.getString("aktor"),
                            statusLama == null ? null : StatusInsiden.valueOf(statusLama),
                            StatusInsiden.valueOf(result.getString("status_baru")),
                            result.getString("catatan"),
                            LocalDateTime.parse(result.getString("waktu"))));
                }
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new SQLException("Data riwayat untuk insiden " + idInsiden + " tidak valid.", ex);
        }
        return riwayat;
    }

    private static BarisInsiden bacaBaris(ResultSet result) throws SQLException {
        int score = result.getInt("skor_risiko");
        Integer scoreValue = result.wasNull() ? null : score;
        int analystId = result.getInt("analis_id");
        Integer analystIdValue = result.wasNull() ? null : analystId;
        return new BarisInsiden(
                result.getInt("id"),
                result.getString("kategori"),
                result.getString("judul"),
                result.getString("deskripsi"),
                result.getString("waktu_lapor"),
                result.getInt("dampak"),
                result.getInt("kemungkinan"),
                scoreValue,
                result.getString("tingkat_risiko"),
                result.getString("status"),
                result.getString("ringkasan"),
                result.getString("detail"),
                result.getString("pelapor_nama"),
                result.getString("pelapor_departemen"),
                analystIdValue);
    }

    private static int hitungBaris(Connection connection, String tabel, int idInsiden)
            throws SQLException {
        if (!tabel.equals("tindakan") && !tabel.equals("riwayat")) {
            throw new IllegalArgumentException("Nama tabel tidak diizinkan.");
        }
        String sql = "SELECT COUNT(*) FROM " + tabel + " WHERE insiden_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idInsiden);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Tidak dapat menghitung data " + tabel + ".");
                }
                return result.getInt(1);
            }
        }
    }

    private static String serialisasiDetail(Insiden insiden) {
        Map<String, String> detail = new TreeMap<>();
        switch (insiden.getKategori()) {
            case MALWARE -> {
                var malware = (cyberrespond.model.InsidenMalware) insiden;
                detail.put("jumlahPerangkatTerinfeksi",
                        Integer.toString(malware.getJumlahPerangkatTerinfeksi()));
                detail.put("ransomware", Boolean.toString(malware.isRansomware()));
            }
            case PHISHING -> {
                var phishing = (cyberrespond.model.InsidenPhishing) insiden;
                detail.put("emailPengirim", phishing.getEmailPengirim());
                detail.put("kredensialTerkirim", Boolean.toString(phishing.isKredensialTerkirim()));
            }
            case DDOS -> {
                var ddos = (cyberrespond.model.InsidenDDoS) insiden;
                detail.put("trafikPuncakMbps", Integer.toString(ddos.getTrafikPuncakMbps()));
                detail.put("durasiMenit", Integer.toString(ddos.getDurasiMenit()));
            }
            case KEBOCORAN_DATA -> {
                var kebocoran = (cyberrespond.model.InsidenKebocoranData) insiden;
                detail.put("jumlahRecordBocor", Integer.toString(kebocoran.getJumlahRecordBocor()));
                detail.put("dataSensitif", Boolean.toString(kebocoran.isDataSensitif()));
            }
        }
        return detail.entrySet().stream()
                .map(entry -> entry.getKey() + "="
                        + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                .reduce((first, second) -> first + ";" + second)
                .orElse("");
    }

    private static Map<String, String> parseDetail(String detail) throws SQLException {
        Map<String, String> values = new LinkedHashMap<>();
        if (detail == null || detail.isEmpty()) {
            return values;
        }
        try {
            for (String part : detail.split(";", -1)) {
                int equalsAt = part.indexOf('=');
                if (equalsAt <= 0) {
                    throw new SQLException("Format detail insiden tidak valid.");
                }
                String key = part.substring(0, equalsAt);
                String value = URLDecoder.decode(part.substring(equalsAt + 1), StandardCharsets.UTF_8);
                if (values.put(key, value) != null) {
                    throw new SQLException("Detail insiden memiliki kunci duplikat.");
                }
            }
            return values;
        } catch (IllegalArgumentException ex) {
            throw new SQLException("Detail insiden tidak dapat dibaca.", ex);
        }
    }

    private static void setNullable(PreparedStatement statement, int index, String value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private record BarisInsiden(
            int id,
            String kategori,
            String judul,
            String deskripsi,
            String waktuLapor,
            int dampak,
            int kemungkinan,
            Integer skorRisiko,
            String tingkatRisiko,
            String status,
            String ringkasan,
            String detail,
            String pelaporNama,
            String pelaporDepartemen,
            Integer analisId) {
    }
}
