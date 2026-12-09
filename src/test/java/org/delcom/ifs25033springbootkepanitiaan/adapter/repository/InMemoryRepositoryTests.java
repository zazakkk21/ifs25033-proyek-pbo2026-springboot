package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoryTests {

    @Test
    void acaraRepositoryGeneratesIdsFiltersAndSortsNewestFirst() {
        InMemoryAcaraRepository repository = new InMemoryAcaraRepository();
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 8, 0);

        Acara oldest = repository.save(new Acara(
                0, 1, "Oldest", LocalDate.of(2026, 8, 1), "", "", null, created
        ));
        Acara otherOwner = repository.save(new Acara(
                0, 2, "Other", LocalDate.of(2026, 8, 2), "", "", null, created.plusDays(1)
        ));
        Acara newest = repository.save(1, "Newest", LocalDate.of(2026, 8, 3), "", "");

        assertEquals(1, oldest.getId());
        assertEquals(2, otherOwner.getId());
        assertEquals(3, newest.getId());
        assertEquals(List.of(newest.getId(), otherOwner.getId(), oldest.getId()),
                repository.findAll().stream().map(Acara::getId).toList());
        assertEquals(List.of(newest.getId(), oldest.getId()),
                repository.findByUserId(1).stream().map(Acara::getId).toList());
        assertTrue(repository.findByUserId(99).isEmpty());
        assertTrue(repository.findById(newest.getId()).isPresent());
        assertEquals(1, repository.findBy(acara -> acara.getNama().equals("Oldest")).size());

        newest.changeNama("Updated");
        repository.update(newest);
        assertEquals("Updated", repository.findById(newest.getId()).orElseThrow().getNama());
        assertTrue(repository.deleteById(newest.getId()));
        assertFalse(repository.deleteById(newest.getId()));
    }

    @Test
    void seksiRepositoryGeneratesIdsAndFiltersByAcara() {
        InMemorySeksiRepository repository = new InMemorySeksiRepository();
        Seksi first = repository.save(10, "Konsumsi", "Dina", "");
        Seksi second = repository.save(new Seksi(0, 10, "Acara", "Rian", ""));
        repository.save(20, "Publikasi", "Tari", "");

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(List.of(first, second), repository.findByAcaraId(10));
        assertTrue(repository.findByAcaraId(99).isEmpty());
        assertEquals(3, repository.findAll().size());
        assertEquals(1, repository.findBy(seksi -> seksi.getKetua().equals("Dina")).size());
        assertTrue(repository.findById(first.getId()).isPresent());

        second.changeNama("Updated");
        repository.update(second);
        assertEquals("Updated", repository.findById(second.getId()).orElseThrow().getNama());
        assertTrue(repository.deleteById(first.getId()));
        assertFalse(repository.deleteById(first.getId()));
    }

    @Test
    void rundownRepositoryGeneratesIdsFiltersAndSortsNullTimesLast() {
        InMemoryRundownItemRepository repository = new InMemoryRundownItemRepository();
        RundownItem noTime = repository.save(
                4, null, KategoriItem.PERSIAPAN, "Persiapan", "", null, null
        );
        RundownItem late = repository.save(new RundownItem(
                0, 4, 2, KategoriItem.RUNDOWN, "Penutupan", "", LocalTime.of(16, 0),
                null, false, null
        ));
        RundownItem early = repository.save(
                4, 2, KategoriItem.RUNDOWN, "Pembukaan", "", LocalTime.of(9, 0), LocalTime.NOON
        );
        repository.save(5, null, KategoriItem.PERSIAPAN, "Other", "", LocalTime.of(7, 0), null);

        assertEquals(1, noTime.getId());
        assertEquals(2, late.getId());
        assertEquals(3, early.getId());
        assertEquals(List.of(early.getId(), late.getId(), noTime.getId()),
                repository.findByAcaraId(4).stream().map(RundownItem::getId).toList());
        assertTrue(repository.findByAcaraId(99).isEmpty());
        assertEquals(4, repository.findAll().size());
        assertTrue(repository.findBy(RundownItem::isSelesai).isEmpty());
        assertTrue(repository.findById(early.getId()).isPresent());

        early.changeSelesai(true);
        repository.update(early);
        assertTrue(repository.findById(early.getId()).orElseThrow().isSelesai());
        assertTrue(repository.deleteById(noTime.getId()));
        assertFalse(repository.deleteById(noTime.getId()));
    }
}
