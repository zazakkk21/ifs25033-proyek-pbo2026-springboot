package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RundownItemTests {

    @Test
    void constructorAndChangeMethodsManageItemFields() {
        LocalDateTime finishedAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        RundownItem item = new RundownItem(
                4, 8, 2, KategoriItem.RUNDOWN, "Pembukaan", "Mulai acara",
                LocalTime.of(9, 0), LocalTime.of(9, 30), true, finishedAt
        );

        assertEquals(4, item.getId());
        assertEquals(8, item.getAcaraId());
        assertEquals(2, item.getSeksiId());
        assertEquals(KategoriItem.RUNDOWN, item.getKategori());
        assertEquals("Pembukaan", item.getJudul());
        assertEquals("Mulai acara", item.getDeskripsi());
        assertEquals(LocalTime.of(9, 0), item.getWaktuMulai());
        assertEquals(LocalTime.of(9, 30), item.getWaktuSelesai());
        assertTrue(item.isSelesai());
        assertEquals(finishedAt, item.getSelesaiPada());

        item.changeSeksiId(null);
        item.changeKategori(KategoriItem.PERSIAPAN);
        item.changeJudul("Siapkan panggung");
        item.changeDeskripsi(null);
        item.changeWaktuMulai(null);
        item.changeWaktuSelesai(LocalTime.NOON);

        assertNull(item.getSeksiId());
        assertEquals(KategoriItem.PERSIAPAN, item.getKategori());
        assertEquals("Siapkan panggung", item.getJudul());
        assertEquals("", item.getDeskripsi());
        assertNull(item.getWaktuMulai());
        assertEquals(LocalTime.NOON, item.getWaktuSelesai());
    }

    @Test
    void completionTimestampIsCreatedOnceAndClearedWhenUnfinished() {
        RundownItem item = new RundownItem(
                1, 1, null, KategoriItem.RUNDOWN, "Acara", null, null, null, false, null
        );
        assertEquals("", item.getDeskripsi());
        assertFalse(item.isSelesai());
        assertNull(item.getSelesaiPada());

        LocalDateTime before = LocalDateTime.now();
        item.changeSelesai(true);
        LocalDateTime firstFinishedAt = item.getSelesaiPada();
        LocalDateTime after = LocalDateTime.now();

        assertTrue(item.isSelesai());
        assertNotNull(firstFinishedAt);
        assertFalse(firstFinishedAt.isBefore(before));
        assertFalse(firstFinishedAt.isAfter(after));

        item.changeSelesai(true);
        assertEquals(firstFinishedAt, item.getSelesaiPada());

        item.changeSelesai(false);
        assertFalse(item.isSelesai());
        assertNull(item.getSelesaiPada());

        LocalDateTime existingFinishedAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        RundownItem alreadyFinished = new RundownItem(
                2, 1, null, KategoriItem.PERSIAPAN, "Persiapan", "", null, null, true, existingFinishedAt
        );
        alreadyFinished.changeSelesai(true);
        assertEquals(existingFinishedAt, alreadyFinished.getSelesaiPada());
    }

    @Test
    void durationRequiresBothTimesAndNonNegativeOrder() {
        assertEquals(
                Optional.empty(),
                item(null, null).durasi()
        );
        assertEquals(
                Optional.empty(),
                item(null, LocalTime.NOON).durasi()
        );
        assertEquals(
                Optional.empty(),
                item(LocalTime.NOON, null).durasi()
        );
        assertEquals(
                Optional.of(Duration.ofHours(1)),
                item(LocalTime.of(9, 0), LocalTime.of(10, 0)).durasi()
        );
        assertEquals(
                Optional.of(Duration.ZERO),
                item(LocalTime.NOON, LocalTime.NOON).durasi()
        );
        assertEquals(
                Optional.empty(),
                item(LocalTime.of(10, 0), LocalTime.of(9, 0)).durasi()
        );
    }

    private RundownItem item(LocalTime start, LocalTime end) {
        return new RundownItem(1, 1, null, KategoriItem.RUNDOWN, "Judul", "", start, end, false, null);
    }
}
