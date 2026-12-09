package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRundownItemRepositoryTests extends JdbcRepositoryTestSupport {

    @Test
    void savesReadsUpdatesDeletesAndOrdersItemsWithNullableValues() {
        JdbcRundownItemRepository repository = new JdbcRundownItemRepository(dataSource);
        JdbcSeksiRepository seksiRepository = new JdbcSeksiRepository(dataSource);
        int acaraId = createAcara(userId, "Acara");
        int otherAcaraId = createAcara(userId, "Acara Lain");
        Seksi seksi = seksiRepository.save(acaraId, "Acara", "Ketua", "");

        RundownItem noTimes = repository.save(
                acaraId, null, KategoriItem.PERSIAPAN, "Persiapan", null, null, null
        );
        LocalDateTime finishedAt = LocalDateTime.of(2026, 8, 1, 10, 0);
        RundownItem late = repository.save(new RundownItem(
                0, acaraId, seksi.getId(), KategoriItem.RUNDOWN, "Penutupan", "Akhir",
                LocalTime.of(15, 0), LocalTime.of(16, 0), true, finishedAt
        ));
        RundownItem early = repository.save(
                acaraId, seksi.getId(), KategoriItem.RUNDOWN, "Pembukaan", "Mulai",
                LocalTime.of(9, 0), LocalTime.of(9, 30)
        );
        RundownItem other = repository.save(
                otherAcaraId, null, KategoriItem.PERSIAPAN, "Datang", "", LocalTime.of(7, 0), null
        );

        assertEquals(List.of(other.getId(), early.getId(), late.getId(), noTimes.getId()),
                repository.findAll().stream().map(RundownItem::getId).toList());
        assertEquals(List.of(early.getId(), late.getId(), noTimes.getId()),
                repository.findByAcaraId(acaraId).stream().map(RundownItem::getId).toList());
        assertTrue(repository.findByAcaraId(999).isEmpty());
        assertTrue(repository.findById(early.getId()).isPresent());
        assertEquals(Optional.empty(), repository.findById(999));
        assertEquals(1, repository.findBy(RundownItem::isSelesai).size());
        assertTrue(repository.findBy(item -> item.getJudul().equals("missing")).isEmpty());

        RundownItem loadedNoTimes = repository.findById(noTimes.getId()).orElseThrow();
        assertNull(loadedNoTimes.getSeksiId());
        assertEquals("", loadedNoTimes.getDeskripsi());
        assertNull(loadedNoTimes.getWaktuMulai());
        assertNull(loadedNoTimes.getWaktuSelesai());
        assertFalse(loadedNoTimes.isSelesai());
        assertNull(loadedNoTimes.getSelesaiPada());

        RundownItem loadedLate = repository.findById(late.getId()).orElseThrow();
        assertEquals(seksi.getId(), loadedLate.getSeksiId());
        assertEquals(LocalTime.of(15, 0), loadedLate.getWaktuMulai());
        assertEquals(LocalTime.of(16, 0), loadedLate.getWaktuSelesai());
        assertTrue(loadedLate.isSelesai());
        assertEquals(finishedAt, loadedLate.getSelesaiPada());

        loadedLate.changeSeksiId(null);
        loadedLate.changeKategori(KategoriItem.PERSIAPAN);
        loadedLate.changeJudul("Ubah");
        loadedLate.changeDeskripsi("Diperbarui");
        loadedLate.changeWaktuMulai(null);
        loadedLate.changeWaktuSelesai(null);
        loadedLate.changeSelesai(false);
        repository.update(loadedLate);

        RundownItem updatedNulls = repository.findById(late.getId()).orElseThrow();
        assertNull(updatedNulls.getSeksiId());
        assertEquals(KategoriItem.PERSIAPAN, updatedNulls.getKategori());
        assertEquals("Ubah", updatedNulls.getJudul());
        assertEquals("Diperbarui", updatedNulls.getDeskripsi());
        assertNull(updatedNulls.getWaktuMulai());
        assertNull(updatedNulls.getWaktuSelesai());
        assertFalse(updatedNulls.isSelesai());
        assertNull(updatedNulls.getSelesaiPada());

        updatedNulls.changeSeksiId(seksi.getId());
        updatedNulls.changeWaktuMulai(LocalTime.NOON);
        updatedNulls.changeWaktuSelesai(LocalTime.of(13, 0));
        updatedNulls.changeSelesai(true);
        repository.update(updatedNulls);
        RundownItem updatedValues = repository.findById(late.getId()).orElseThrow();
        assertEquals(seksi.getId(), updatedValues.getSeksiId());
        assertEquals(LocalTime.NOON, updatedValues.getWaktuMulai());
        assertEquals(LocalTime.of(13, 0), updatedValues.getWaktuSelesai());
        assertTrue(updatedValues.isSelesai());
        assertTrue(Math.abs(Duration.between(
                updatedNulls.getSelesaiPada(),
                updatedValues.getSelesaiPada()
        ).toNanos()) <= 1_000);

        assertTrue(repository.deleteById(noTimes.getId()));
        assertFalse(repository.deleteById(noTimes.getId()));
    }

    @Test
    void wrapsSqlExceptionsForEachDatabaseOperation() throws Exception {
        JdbcRundownItemRepository repository = new JdbcRundownItemRepository(failingDataSource());
        assertFailure("Gagal membaca daftar item rundown", repository::findAll);
        assertFailure("Gagal membaca item rundown acara", () -> repository.findByAcaraId(1));
        assertFailure("Gagal membaca item rundown", () -> repository.findById(1));
        assertFailure(
                "Gagal menyimpan item rundown",
                () -> repository.save(1, null, KategoriItem.RUNDOWN, "Judul", "", null, null)
        );
        assertFailure("Gagal menghapus item rundown", () -> repository.deleteById(1));
        assertFailure(
                "Gagal mengubah item rundown",
                () -> repository.update(new RundownItem(
                        1, 1, null, KategoriItem.RUNDOWN, "Judul", "", null, null, false, null
                ))
        );
    }

    @Test
    void reportsWhenDatabaseDoesNotReturnGeneratedId() throws Exception {
        JdbcRundownItemRepository repository = new JdbcRundownItemRepository(dataSourceWithoutGeneratedKeys());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> repository.save(new RundownItem(
                        0, 1, null, KategoriItem.RUNDOWN, "Judul", "", null, null, false, null
                ))
        );

        assertEquals("Gagal mendapatkan ID item rundown baru", exception.getMessage());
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
        assertFailure("Gagal membaca item rundown", () -> new JdbcRundownItemRepository(source).findById(1));
    }

    private void assertFailure(String message, Runnable operation) {
        IllegalStateException exception = assertThrows(IllegalStateException.class, operation::run);
        assertEquals(message, exception.getMessage());
    }
}
