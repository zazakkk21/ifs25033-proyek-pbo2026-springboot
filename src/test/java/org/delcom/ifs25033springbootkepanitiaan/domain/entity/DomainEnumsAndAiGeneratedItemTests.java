package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainEnumsAndAiGeneratedItemTests {

    @Test
    void kategoriLabelsCoverEveryValue() {
        assertEquals("Rundown", KategoriItem.RUNDOWN.label());
        assertEquals("Persiapan", KategoriItem.PERSIAPAN.label());
    }

    @Test
    void acaraSortOptionsHaveLabelsAndExpectedComparators() {
        Acara older = acara(1, "Bravo", LocalDate.of(2026, 5, 6), LocalDateTime.of(2026, 1, 1, 8, 0));
        Acara newer = acara(2, "Alpha", LocalDate.of(2026, 5, 4), LocalDateTime.of(2026, 1, 3, 8, 0));
        Acara middle = acara(3, "Zulu", LocalDate.of(2026, 5, 5), LocalDateTime.of(2026, 1, 2, 8, 0));
        Acara noDates = acara(4, "Delta", null, null);
        List<Acara> events = List.of(older, newer, middle, noDates);

        assertEquals("Terbaru", AcaraSortOption.TERBARU.label());
        assertEquals("Terlama", AcaraSortOption.TERLAMA.label());
        assertEquals("Nama A-Z", AcaraSortOption.NAMA_AZ.label());
        assertEquals("Nama Z-A", AcaraSortOption.NAMA_ZA.label());
        assertEquals("Tanggal terdekat", AcaraSortOption.TANGGAL_TERDEKAT.label());
        assertEquals("Tanggal terjauh", AcaraSortOption.TANGGAL_TERJAUH.label());

        assertSortedIds(events, AcaraSortOption.TERBARU, List.of(2, 3, 1, 4));
        assertSortedIds(events, AcaraSortOption.TERLAMA, List.of(1, 3, 2, 4));
        assertSortedIds(events, AcaraSortOption.NAMA_AZ, List.of(2, 1, 4, 3));
        assertSortedIds(events, AcaraSortOption.NAMA_ZA, List.of(3, 4, 1, 2));
        assertSortedIds(events, AcaraSortOption.TANGGAL_TERDEKAT, List.of(2, 3, 1, 4));
        assertSortedIds(events, AcaraSortOption.TANGGAL_TERJAUH, List.of(1, 3, 2, 4));
    }

    @Test
    void rundownStatusFiltersHaveLabelsAndMatchItems() {
        RundownItem unfinished = item(false);
        RundownItem finished = item(true);

        assertEquals("Semua status", RundownStatusFilter.ALL.label());
        assertEquals("Belum selesai", RundownStatusFilter.UNFINISHED.label());
        assertEquals("Sudah selesai", RundownStatusFilter.FINISHED.label());

        assertTrue(RundownStatusFilter.ALL.matches(unfinished));
        assertTrue(RundownStatusFilter.ALL.matches(finished));
        assertTrue(RundownStatusFilter.UNFINISHED.matches(unfinished));
        assertFalse(RundownStatusFilter.UNFINISHED.matches(finished));
        assertFalse(RundownStatusFilter.FINISHED.matches(unfinished));
        assertTrue(RundownStatusFilter.FINISHED.matches(finished));
    }

    @Test
    void aiGeneratedItemTrimsTextAndDefaultsNullDescription() {
        AiGeneratedItem item = new AiGeneratedItem(
                KategoriItem.RUNDOWN, "  Pembukaan  ", null, LocalTime.NOON, LocalTime.of(9, 0)
        );

        assertEquals(KategoriItem.RUNDOWN, item.kategori());
        assertEquals("Pembukaan", item.judul());
        assertEquals("", item.deskripsi());
        assertEquals(LocalTime.NOON, item.waktuMulai());
        assertEquals(LocalTime.of(9, 0), item.waktuSelesai());

        AiGeneratedItem described = new AiGeneratedItem(
                KategoriItem.PERSIAPAN, "Kursi", "  Susun kursi  ", null, null
        );
        assertEquals("Susun kursi", described.deskripsi());
    }

    @Test
    void aiGeneratedItemRejectsMissingCategoryAndTitle() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new AiGeneratedItem(null, "Judul", "", null, null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new AiGeneratedItem(KategoriItem.RUNDOWN, null, "", null, null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new AiGeneratedItem(KategoriItem.RUNDOWN, "  ", "", null, null)
        );
    }

    private Acara acara(int id, String nama, LocalDate tanggal, LocalDateTime createdAt) {
        return new Acara(id, 1, nama, tanggal, "", "", null, createdAt);
    }

    private void assertSortedIds(List<Acara> events, AcaraSortOption option, List<Integer> expectedIds) {
        assertEquals(
                expectedIds,
                events.stream().sorted(option.comparator()).map(Acara::getId).toList()
        );
    }

    private RundownItem item(boolean finished) {
        return new RundownItem(1, 1, null, KategoriItem.RUNDOWN, "Judul", "", null, null, finished, null);
    }
}
