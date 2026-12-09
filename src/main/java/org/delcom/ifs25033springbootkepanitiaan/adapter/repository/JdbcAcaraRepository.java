package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Repository acara berbasis JDBC.
 */
public class JdbcAcaraRepository implements IAcaraRepository {
    private final DataSource dataSource;

    public JdbcAcaraRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Acara> findAll() {
        String sql = """
                SELECT id, user_id, nama, tanggal, lokasi, deskripsi, cover_path, created_at
                FROM acara ORDER BY created_at DESC, id DESC
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Acara> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca daftar acara", ex);
        }
    }

    @Override
    public List<Acara> findByUserId(int userId) {
        String sql = """
                SELECT id, user_id, nama, tanggal, lokasi, deskripsi, cover_path, created_at
                FROM acara WHERE user_id = ? ORDER BY created_at DESC, id DESC
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Acara> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca acara pengguna", ex);
        }
    }

    @Override
    public Optional<Acara> findById(Integer id) {
        String sql = """
                SELECT id, user_id, nama, tanggal, lokasi, deskripsi, cover_path, created_at
                FROM acara WHERE id = ?
                """;
        Optional<Acara> result;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                result = rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
            return result;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca acara", ex);
        }
    }

    @Override
    public Acara save(Acara entity) {
        String sql = """
                INSERT INTO acara (user_id, nama, tanggal, lokasi, deskripsi, cover_path, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, entity.getUserId());
            statement.setString(2, entity.getNama());
            statement.setDate(3, Date.valueOf(entity.getTanggal()));
            statement.setString(4, entity.getLokasi());
            statement.setString(5, entity.getDeskripsi());
            statement.setString(6, entity.getCoverPath());
            statement.setTimestamp(7, Timestamp.valueOf(entity.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Gagal mendapatkan ID acara baru");
                }
                return new Acara(
                        keys.getInt(1),
                        entity.getUserId(),
                        entity.getNama(),
                        entity.getTanggal(),
                        entity.getLokasi(),
                        entity.getDeskripsi(),
                        entity.getCoverPath(),
                        entity.getCreatedAt()
                );
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan acara", ex);
        }
    }

    @Override
    public Acara save(int userId, String nama, java.time.LocalDate tanggal, String lokasi, String deskripsi) {
        return save(new Acara(0, userId, nama, tanggal, lokasi, deskripsi, null));
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM acara WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus acara", ex);
        }
    }

    @Override
    public void update(Acara entity) {
        String sql = """
                UPDATE acara
                SET nama = ?, tanggal = ?, lokasi = ?, deskripsi = ?, cover_path = ?
                WHERE id = ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getNama());
            statement.setDate(2, Date.valueOf(entity.getTanggal()));
            statement.setString(3, entity.getLokasi());
            statement.setString(4, entity.getDeskripsi());
            statement.setString(5, entity.getCoverPath());
            statement.setInt(6, entity.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mengubah acara", ex);
        }
    }

    @Override
    public List<Acara> findBy(Predicate<Acara> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static Acara mapRow(ResultSet rs) throws SQLException {
        return new Acara(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("nama"),
                rs.getDate("tanggal").toLocalDate(),
                rs.getString("lokasi"),
                rs.getString("deskripsi"),
                rs.getString("cover_path"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
