package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Repository seksi berbasis JDBC.
 */
public class JdbcSeksiRepository implements ISeksiRepository {
    private final DataSource dataSource;

    public JdbcSeksiRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Seksi> findAll() {
        String sql = "SELECT id, acara_id, nama, ketua, deskripsi FROM seksi ORDER BY id ASC";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Seksi> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca daftar seksi", ex);
        }
    }

    @Override
    public List<Seksi> findByAcaraId(int acaraId) {
        String sql = "SELECT id, acara_id, nama, ketua, deskripsi FROM seksi WHERE acara_id = ? ORDER BY id ASC";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, acaraId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Seksi> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca seksi acara", ex);
        }
    }

    @Override
    public Optional<Seksi> findById(Integer id) {
        String sql = "SELECT id, acara_id, nama, ketua, deskripsi FROM seksi WHERE id = ?";
        Optional<Seksi> result;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                result = rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
            return result;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca seksi", ex);
        }
    }

    @Override
    public Seksi save(Seksi entity) {
        String sql = "INSERT INTO seksi (acara_id, nama, ketua, deskripsi) VALUES (?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, entity.getAcaraId());
            statement.setString(2, entity.getNama());
            statement.setString(3, entity.getKetua());
            statement.setString(4, entity.getDeskripsi());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Gagal mendapatkan ID seksi baru");
                }
                return new Seksi(
                        keys.getInt(1), entity.getAcaraId(), entity.getNama(), entity.getKetua(), entity.getDeskripsi()
                );
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan seksi", ex);
        }
    }

    @Override
    public Seksi save(int acaraId, String nama, String ketua, String deskripsi) {
        return save(new Seksi(0, acaraId, nama, ketua, deskripsi));
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM seksi WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus seksi", ex);
        }
    }

    @Override
    public void update(Seksi entity) {
        String sql = "UPDATE seksi SET nama = ?, ketua = ?, deskripsi = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getNama());
            statement.setString(2, entity.getKetua());
            statement.setString(3, entity.getDeskripsi());
            statement.setInt(4, entity.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mengubah seksi", ex);
        }
    }

    @Override
    public List<Seksi> findBy(Predicate<Seksi> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static Seksi mapRow(ResultSet rs) throws SQLException {
        return new Seksi(
                rs.getInt("id"),
                rs.getInt("acara_id"),
                rs.getString("nama"),
                rs.getString("ketua"),
                rs.getString("deskripsi")
        );
    }
}
