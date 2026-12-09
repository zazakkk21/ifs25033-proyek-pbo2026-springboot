package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcAcaraRepositoryTests extends JdbcRepositoryTestSupport {

    @Test
    void savesReadsUpdatesDeletesAndFiltersByOwner() {
        JdbcAcaraRepository repository = new JdbcAcaraRepository(dataSource);
        int otherUserId = new JdbcUserRepository(dataSource)
                .saveNew("other-repository-user", "hash", "Other User", Role.USER)
                .getId();
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 8, 0);

        Acara oldest = repository.save(new Acara(
                0, userId, "Oldest", LocalDate.of(2026, 8, 1), "Aula", "Lama", "old.png", created
        ));
        Acara middle = repository.save(new Acara(
                0, otherUserId, "Middle", LocalDate.of(2026, 8, 2), "Lapangan", "Tengah", null, created.plusDays(1)
        ));
        Acara newestOwner = repository.save(new Acara(
                0, userId, "Newest", LocalDate.of(2026, 8, 3), "Ruang A", "Baru", null, created.plusDays(2)
        ));
        Acara generated = repository.save(
                userId, "Generated", LocalDate.of(2026, 8, 4), "Ruang B", "Convenience save"
        );

        assertTrue(generated.getId() > newestOwner.getId());
        assertEquals(
                List.of(generated.getId(), newestOwner.getId(), middle.getId(), oldest.getId()),
                repository.findAll().stream().map(Acara::getId).toList()
        );
        assertEquals(
                List.of(generated.getId(), newestOwner.getId(), oldest.getId()),
                repository.findByUserId(userId).stream().map(Acara::getId).toList()
        );
        assertTrue(repository.findByUserId(999).isEmpty());
        assertEquals(Optional.of(newestOwner.getId()), repository.findById(newestOwner.getId()).map(Acara::getId));
        assertEquals(Optional.empty(), repository.findById(999));
        assertEquals(1, repository.findBy(acara -> acara.getNama().startsWith("N")).size());
        assertTrue(repository.findBy(acara -> acara.getNama().equals("missing")).isEmpty());

        oldest.changeNama("Updated");
        oldest.changeTanggal(LocalDate.of(2026, 9, 1));
        oldest.changeLokasi(null);
        oldest.changeDeskripsi("Updated description");
        oldest.changeCoverPath("new.png");
        repository.update(oldest);

        Acara updated = repository.findById(oldest.getId()).orElseThrow();
        assertEquals("Updated", updated.getNama());
        assertEquals(LocalDate.of(2026, 9, 1), updated.getTanggal());
        assertNull(updated.getLokasi());
        assertEquals("Updated description", updated.getDeskripsi());
        assertEquals("new.png", updated.getCoverPath());

        assertTrue(repository.deleteById(oldest.getId()));
        assertFalse(repository.deleteById(oldest.getId()));
        assertTrue(repository.findById(oldest.getId()).isEmpty());
    }

    @Test
    void deletingAcaraCascadesToItsSectionsAndItems() {
        JdbcAcaraRepository acaraRepository = new JdbcAcaraRepository(dataSource);
        JdbcSeksiRepository seksiRepository = new JdbcSeksiRepository(dataSource);
        JdbcRundownItemRepository itemRepository = new JdbcRundownItemRepository(dataSource);
        Acara acara = acaraRepository.save(userId, "Acara", LocalDate.of(2026, 8, 1), "Kampus", "");
        Seksi seksi = seksiRepository.save(acara.getId(), "Acara", "Ketua", "");
        itemRepository.save(
                acara.getId(), seksi.getId(), KategoriItem.RUNDOWN,
                "Pembukaan", "", LocalTime.of(9, 0), LocalTime.of(9, 30)
        );

        assertTrue(acaraRepository.deleteById(acara.getId()));
        assertTrue(seksiRepository.findByAcaraId(acara.getId()).isEmpty());
        assertTrue(itemRepository.findByAcaraId(acara.getId()).isEmpty());
    }

    @Test
    void wrapsSqlExceptionsForEachDatabaseOperation() throws Exception {
        JdbcAcaraRepository repository = new JdbcAcaraRepository(failingDataSource());
        assertFailure("Gagal membaca daftar acara", repository::findAll);
        assertFailure("Gagal membaca acara pengguna", () -> repository.findByUserId(userId));
        assertFailure("Gagal membaca acara", () -> repository.findById(1));
        assertFailure(
                "Gagal menyimpan acara",
                () -> repository.save(userId, "Acara", LocalDate.of(2026, 8, 1), "", "")
        );
        assertFailure("Gagal menghapus acara", () -> repository.deleteById(1));
        assertFailure(
                "Gagal mengubah acara",
                () -> repository.update(new Acara(
                        1, userId, "Acara", LocalDate.of(2026, 8, 1), "", "", null
                ))
        );
    }

    @Test
    void reportsWhenDatabaseDoesNotReturnGeneratedId() throws Exception {
        JdbcAcaraRepository repository = new JdbcAcaraRepository(dataSourceWithoutGeneratedKeys());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> repository.save(new Acara(
                        0, userId, "Acara", LocalDate.of(2026, 8, 1), "", "", null
                ))
        );

        assertEquals("Gagal mendapatkan ID acara baru", exception.getMessage());
    }

    @Test
    void coversFindByIdResultSetReadAndCloseFailures() throws Exception {
        assertFindByIdFailure(dataSourceWithResultSetFailures(
                null, new java.sql.SQLException("result set close failed")
        ));
        assertFindByIdFailure(dataSourceWithResultSetFailures(
                new java.sql.SQLException("result set read failed"), null
        ));
        assertFindByIdFailure(dataSourceWithResultSetFailures(
                new java.sql.SQLException("result set read failed"),
                new java.sql.SQLException("result set close failed")
        ));
    }

    @Test
    void coversFindByIdStatementAndConnectionCloseFailures() throws Exception {
        assertFindByIdFailure(dataSourceWithStatementCloseFailure());
        assertFindByIdFailure(dataSourceWithConnectionCloseFailure());
    }

    private void assertFindByIdFailure(javax.sql.DataSource source) {
        assertFailure("Gagal membaca acara", () -> new JdbcAcaraRepository(source).findById(1));
    }

    private void assertFailure(String message, Runnable operation) {
        IllegalStateException exception = assertThrows(IllegalStateException.class, operation::run);
        assertEquals(message, exception.getMessage());
    }
}
