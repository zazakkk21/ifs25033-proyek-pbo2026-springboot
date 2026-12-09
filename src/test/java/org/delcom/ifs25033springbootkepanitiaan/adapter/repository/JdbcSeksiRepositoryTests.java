package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcSeksiRepositoryTests extends JdbcRepositoryTestSupport {

    @Test
    void savesReadsUpdatesDeletesAndFiltersByAcara() {
        JdbcSeksiRepository repository = new JdbcSeksiRepository(dataSource);
        int acaraId = createAcara(userId, "Acara");
        int otherAcaraId = createAcara(userId, "Acara Lain");

        Seksi first = repository.save(acaraId, "Konsumsi", "Dina", "Makanan");
        Seksi second = repository.save(new Seksi(0, acaraId, "Acara", null, null));
        repository.save(otherAcaraId, "Publikasi", "Rian", "");

        assertTrue(second.getId() > first.getId());
        assertEquals(List.of(first.getId(), second.getId()),
                repository.findAll().stream().filter(seksi -> seksi.getAcaraId() == acaraId)
                        .map(Seksi::getId).toList());
        assertEquals(List.of(first.getId(), second.getId()),
                repository.findByAcaraId(acaraId).stream().map(Seksi::getId).toList());
        assertTrue(repository.findByAcaraId(999).isEmpty());
        assertTrue(repository.findById(first.getId()).isPresent());
        assertTrue(repository.findById(999).isEmpty());
        assertEquals(1, repository.findBy(seksi -> seksi.getNama().equals("Konsumsi")).size());
        assertTrue(repository.findBy(seksi -> seksi.getNama().equals("missing")).isEmpty());

        second.changeNama("Perlengkapan");
        second.changeKetua("Tari");
        second.changeDeskripsi("Peralatan acara");
        repository.update(second);

        Seksi updated = repository.findById(second.getId()).orElseThrow();
        assertEquals("Perlengkapan", updated.getNama());
        assertEquals("Tari", updated.getKetua());
        assertEquals("Peralatan acara", updated.getDeskripsi());

        assertTrue(repository.deleteById(first.getId()));
        assertFalse(repository.deleteById(first.getId()));
        assertTrue(repository.findByAcaraId(acaraId).size() == 1);
    }

    @Test
    void deletingSectionSetsItsItemSectionIdToNull() {
        JdbcSeksiRepository seksiRepository = new JdbcSeksiRepository(dataSource);
        JdbcRundownItemRepository itemRepository = new JdbcRundownItemRepository(dataSource);
        int acaraId = createAcara(userId, "Acara");
        Seksi seksi = seksiRepository.save(acaraId, "Konsumsi", "Dina", "");
        RundownItem item = itemRepository.save(
                acaraId, seksi.getId(), KategoriItem.RUNDOWN,
                "Istirahat", "", LocalTime.NOON, LocalTime.of(13, 0)
        );

        assertTrue(seksiRepository.deleteById(seksi.getId()));

        RundownItem loaded = itemRepository.findById(item.getId()).orElseThrow();
        assertNull(loaded.getSeksiId());
        assertEquals(1, itemRepository.findByAcaraId(acaraId).size());
    }

    @Test
    void wrapsSqlExceptionsForEachDatabaseOperation() throws Exception {
        JdbcSeksiRepository repository = new JdbcSeksiRepository(failingDataSource());
        assertFailure("Gagal membaca daftar seksi", repository::findAll);
        assertFailure("Gagal membaca seksi acara", () -> repository.findByAcaraId(1));
        assertFailure("Gagal membaca seksi", () -> repository.findById(1));
        assertFailure("Gagal menyimpan seksi", () -> repository.save(1, "Nama", "", ""));
        assertFailure("Gagal menghapus seksi", () -> repository.deleteById(1));
        assertFailure("Gagal mengubah seksi", () -> repository.update(new Seksi(1, 1, "Nama", "", "")));
    }

    @Test
    void reportsWhenDatabaseDoesNotReturnGeneratedId() throws Exception {
        JdbcSeksiRepository repository = new JdbcSeksiRepository(dataSourceWithoutGeneratedKeys());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> repository.save(new Seksi(0, 1, "Nama", "", ""))
        );

        assertEquals("Gagal mendapatkan ID seksi baru", exception.getMessage());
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
        assertFailure("Gagal membaca seksi", () -> new JdbcSeksiRepository(source).findById(1));
    }

    private void assertFailure(String message, Runnable operation) {
        IllegalStateException exception = assertThrows(IllegalStateException.class, operation::run);
        assertEquals(message, exception.getMessage());
    }
}
