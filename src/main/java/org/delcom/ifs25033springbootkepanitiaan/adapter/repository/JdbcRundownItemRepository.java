package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Repository item rundown berbasis JDBC.
 */
public class JdbcRundownItemRepository implements IRundownItemRepository {
    private final DataSource dataSource;

    public JdbcRundownItemRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<RundownItem> findAll() {
        String sql = """
                SELECT id, acara_id, seksi_id, kategori, judul, deskripsi,
                       waktu_mulai, waktu_selesai, selesai, selesai_pada
                FROM rundown_item
                ORDER BY CASE WHEN waktu_mulai IS NULL THEN 1 ELSE 0 END ASC, waktu_mulai ASC, id ASC
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<RundownItem> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca daftar item rundown", ex);
        }
    }

    @Override
    public List<RundownItem> findByAcaraId(int acaraId) {
        String sql = """
                SELECT id, acara_id, seksi_id, kategori, judul, deskripsi,
                       waktu_mulai, waktu_selesai, selesai, selesai_pada
                FROM rundown_item
                WHERE acara_id = ?
                ORDER BY CASE WHEN waktu_mulai IS NULL THEN 1 ELSE 0 END ASC, waktu_mulai ASC, id ASC
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, acaraId);
            try (ResultSet rs = statement.executeQuery()) {
                List<RundownItem> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca item rundown acara", ex);
        }
    }

    @Override
    public Optional<RundownItem> findById(Integer id) {
        String sql = """
                SELECT id, acara_id, seksi_id, kategori, judul, deskripsi,
                       waktu_mulai, waktu_selesai, selesai, selesai_pada
                FROM rundown_item WHERE id = ?
                """;
        Optional<RundownItem> result;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                result = rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
            return result;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca item rundown", ex);
        }
    }

    @Override
    public RundownItem save(RundownItem entity) {
        String sql = """
                INSERT INTO rundown_item
                    (acara_id, seksi_id, kategori, judul, deskripsi, waktu_mulai,
                     waktu_selesai, selesai, selesai_pada)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, entity.getAcaraId());
            setNullableSectionId(statement, 2, entity.getSeksiId());
            statement.setString(3, entity.getKategori().name());
            statement.setString(4, entity.getJudul());
            statement.setString(5, entity.getDeskripsi());
            setNullableTime(statement, 6, entity.getWaktuMulai());
            setNullableTime(statement, 7, entity.getWaktuSelesai());
            statement.setBoolean(8, entity.isSelesai());
            setNullableTimestamp(statement, 9, entity.getSelesaiPada());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Gagal mendapatkan ID item rundown baru");
                }
                return new RundownItem(
                        keys.getInt(1),
                        entity.getAcaraId(),
                        entity.getSeksiId(),
                        entity.getKategori(),
                        entity.getJudul(),
                        entity.getDeskripsi(),
                        entity.getWaktuMulai(),
                        entity.getWaktuSelesai(),
                        entity.isSelesai(),
                        entity.getSelesaiPada()
                );
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan item rundown", ex);
        }
    }

    @Override
    public RundownItem save(
            int acaraId,
            Integer seksiId,
            KategoriItem kategori,
            String judul,
            String deskripsi,
            java.time.LocalTime waktuMulai,
            java.time.LocalTime waktuSelesai
    ) {
        return save(new RundownItem(
                0, acaraId, seksiId, kategori, judul, deskripsi,
                waktuMulai, waktuSelesai, false, null
        ));
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM rundown_item WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus item rundown", ex);
        }
    }

    @Override
    public void update(RundownItem entity) {
        String sql = """
                UPDATE rundown_item
                SET seksi_id = ?, kategori = ?, judul = ?, deskripsi = ?, waktu_mulai = ?,
                    waktu_selesai = ?, selesai = ?, selesai_pada = ?
                WHERE id = ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setNullableSectionId(statement, 1, entity.getSeksiId());
            statement.setString(2, entity.getKategori().name());
            statement.setString(3, entity.getJudul());
            statement.setString(4, entity.getDeskripsi());
            setNullableTime(statement, 5, entity.getWaktuMulai());
            setNullableTime(statement, 6, entity.getWaktuSelesai());
            statement.setBoolean(7, entity.isSelesai());
            setNullableTimestamp(statement, 8, entity.getSelesaiPada());
            statement.setInt(9, entity.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mengubah item rundown", ex);
        }
    }

    @Override
    public List<RundownItem> findBy(Predicate<RundownItem> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static void setNullableSectionId(PreparedStatement statement, int index, Integer seksiId)
            throws SQLException {
        if (seksiId == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, seksiId);
        }
    }

    private static void setNullableTime(PreparedStatement statement, int index, java.time.LocalTime time)
            throws SQLException {
        if (time == null) {
            statement.setNull(index, Types.TIME);
        } else {
            statement.setTime(index, Time.valueOf(time));
        }
    }

    private static void setNullableTimestamp(PreparedStatement statement, int index, java.time.LocalDateTime timestamp)
            throws SQLException {
        if (timestamp == null) {
            statement.setNull(index, Types.TIMESTAMP);
        } else {
            statement.setTimestamp(index, Timestamp.valueOf(timestamp));
        }
    }

    private static RundownItem mapRow(ResultSet rs) throws SQLException {
        int sectionIdValue = rs.getInt("seksi_id");
        Integer seksiId = rs.wasNull() ? null : sectionIdValue;
        Time startTime = rs.getTime("waktu_mulai");
        Time endTime = rs.getTime("waktu_selesai");
        Timestamp finishedAt = rs.getTimestamp("selesai_pada");
        return new RundownItem(
                rs.getInt("id"),
                rs.getInt("acara_id"),
                seksiId,
                KategoriItem.valueOf(rs.getString("kategori")),
                rs.getString("judul"),
                rs.getString("deskripsi"),
                startTime == null ? null : startTime.toLocalTime(),
                endTime == null ? null : endTime.toLocalTime(),
                rs.getBoolean("selesai"),
                finishedAt == null ? null : finishedAt.toLocalDateTime()
        );
    }
}
