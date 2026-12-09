package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemorySeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownStatusFilter;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RundownUseCaseTests {
    @Test
    void listsFiltersAndOrdersItemsAndProvidesAdminList() throws Exception {
        Fixture fixture = new Fixture();
        RundownItem noTime = fixture.items.save(
                fixture.acara.getId(), null, KategoriItem.PERSIAPAN, "Persiapan", "", null, null
        );
        RundownItem late = fixture.items.save(
                fixture.acara.getId(), fixture.seksi.getId(), KategoriItem.RUNDOWN,
                "Penutupan", "", LocalTime.of(16, 0), null
        );
        RundownItem early = fixture.items.save(
                fixture.acara.getId(), fixture.seksi.getId(), KategoriItem.RUNDOWN,
                "Pembukaan", "", LocalTime.of(9, 0), LocalTime.NOON
        );
        early.changeSelesai(true);
        fixture.items.save(
                fixture.otherAcara.getId(), null, KategoriItem.RUNDOWN, "Other", "", LocalTime.of(7, 0), null
        );

        assertEquals(List.of(early, late, noTime), fixture.useCase.listItems(
                1, fixture.acara.getId(), null, null, null
        ));
        assertEquals(List.of(early), fixture.useCase.listItems(
                1, fixture.acara.getId(), KategoriItem.RUNDOWN, RundownStatusFilter.FINISHED, "  PEMBU "
        ));
        assertEquals(List.of(late), fixture.useCase.listItems(
                1, fixture.acara.getId(), KategoriItem.RUNDOWN, RundownStatusFilter.UNFINISHED, "  PENUTU "
        ));
        assertEquals(List.of(early, late, noTime), fixture.useCase.listItems(
                1, fixture.acara.getId(), null, RundownStatusFilter.ALL, " "
        ));
        assertEquals(List.of(early, late, noTime), fixture.useCase.listItemsByAcara(fixture.acara.getId()));
        assertTrue(fixture.useCase.listItemsByAcara(999).isEmpty());
    }

    @Test
    void addsItemsAndValidatesOwnershipCategoryTitleSectionAndTime() throws Exception {
        Fixture fixture = new Fixture();
        RundownItem item = fixture.useCase.addItem(
                1, fixture.acara.getId(), fixture.seksi.getId(), KategoriItem.RUNDOWN,
                "  Pembukaan ", null, LocalTime.of(9, 0), LocalTime.of(10, 0)
        );
        assertEquals("Pembukaan", item.getJudul());
        assertEquals("", item.getDeskripsi());
        RundownItem noSection = fixture.useCase.addItem(
                1, fixture.acara.getId(), null, KategoriItem.PERSIAPAN,
                "  Persiapan ", "  Detail ", null, LocalTime.of(8, 0)
        );
        assertEquals("Detail", noSection.getDeskripsi());
        assertEquals(null, noSection.getWaktuMulai());
        assertEquals(LocalTime.of(8, 0), noSection.getWaktuSelesai());
        RundownItem noEndTime = fixture.useCase.addItem(
                1, fixture.acara.getId(), null, KategoriItem.RUNDOWN,
                "Berjalan", "", LocalTime.of(8, 0), null
        );
        assertEquals(LocalTime.of(8, 0), noEndTime.getWaktuMulai());
        assertEquals(null, noEndTime.getWaktuSelesai());

        assertEquals("Kategori item wajib diisi", assertThrows(
                ValidationException.class, () -> fixture.useCase.addItem(
                        1, fixture.acara.getId(), null, null, "Judul", "", null, null
                )
        ).getMessage());
        assertThrows(ValidationException.class, () -> fixture.useCase.addItem(
                1, fixture.acara.getId(), null, KategoriItem.RUNDOWN, null, "", null, null
        ));
        assertThrows(ValidationException.class, () -> fixture.useCase.addItem(
                1, fixture.acara.getId(), null, KategoriItem.RUNDOWN, " ", "", null, null
        ));
        assertEquals("Waktu selesai tidak boleh sebelum waktu mulai", assertThrows(
                ValidationException.class, () -> fixture.useCase.addItem(
                        1, fixture.acara.getId(), null, KategoriItem.RUNDOWN, "Waktu", "",
                        LocalTime.NOON, LocalTime.of(11, 0)
                )
        ).getMessage());
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.addItem(
                1, fixture.acara.getId(), 999, KategoriItem.RUNDOWN, "Seksi tak ada", "", null, null
        ));
        assertThrows(ValidationException.class, () -> fixture.useCase.addItem(
                1, fixture.acara.getId(), fixture.otherSeksi.getId(), KategoriItem.RUNDOWN,
                "Seksi lain", "", null, null
        ));
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.addItem(
                1, 999, null, KategoriItem.RUNDOWN, "Acara tak ada", "", null, null
        ));
        assertThrows(ValidationException.class, () -> fixture.useCase.addItem(
                2, fixture.acara.getId(), null, KategoriItem.RUNDOWN, "Bukan milik", "", null, null
        ));
    }

    @Test
    void updatesClearsCompletesAndRemovesItems() throws Exception {
        Fixture fixture = new Fixture();
        RundownItem item = fixture.items.save(
                fixture.acara.getId(), null, KategoriItem.PERSIAPAN, "Awal", "Deskripsi",
                LocalTime.of(9, 0), LocalTime.of(10, 0)
        );

        fixture.useCase.updateItemForUser(
                1, item.getId(), fixture.seksi.getId(), false, "  Baru ", "  Isi ",
                LocalTime.of(11, 0), LocalTime.NOON, false
        );
        assertEquals(fixture.seksi.getId(), item.getSeksiId());
        assertEquals("Baru", item.getJudul());
        assertEquals("Isi", item.getDeskripsi());
        assertEquals(LocalTime.of(11, 0), item.getWaktuMulai());
        assertEquals(LocalTime.NOON, item.getWaktuSelesai());

        fixture.useCase.updateItemForUser(
                1, item.getId(), null, false, null, null, null, null, false
        );
        assertEquals("Baru", item.getJudul());
        assertEquals(LocalTime.of(11, 0), item.getWaktuMulai());
        fixture.useCase.updateItemForUser(
                1, item.getId(), fixture.seksi.getId(), true, null, null, null, null, true
        );
        assertEquals(null, item.getSeksiId());
        assertEquals(null, item.getWaktuMulai());
        assertEquals(null, item.getWaktuSelesai());

        assertThrows(ValidationException.class, () -> fixture.useCase.updateItemForUser(
                1, item.getId(), null, false, " ", null, null, null, false
        ));
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.updateItemForUser(
                1, item.getId(), 999, false, null, null, null, null, false
        ));
        assertThrows(ValidationException.class, () -> fixture.useCase.updateItemForUser(
                1, item.getId(), fixture.otherSeksi.getId(), false, null, null, null, null, false
        ));
        assertThrows(ValidationException.class, () -> fixture.useCase.updateItemForUser(
                1, item.getId(), null, false, null, null, LocalTime.NOON, LocalTime.of(11, 0), false
        ));
        assertEquals("Baru", item.getJudul());
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.updateItemForUser(
                1, 999, null, false, null, null, null, null, false
        ));
        assertThrows(ValidationException.class, () -> fixture.useCase.updateItemForUser(
                2, item.getId(), null, false, null, null, null, null, false
        ));

        fixture.useCase.setSelesai(1, item.getId(), true);
        assertTrue(item.isSelesai());
        assertTrue(item.getSelesaiPada() != null);
        fixture.useCase.setSelesai(1, item.getId(), false);
        assertFalse(item.isSelesai());
        assertEquals(null, item.getSelesaiPada());
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.setSelesai(1, 999, true));
        assertThrows(ValidationException.class, () -> fixture.useCase.setSelesai(2, item.getId(), true));
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.removeItemForUser(1, 999));
        assertThrows(ValidationException.class, () -> fixture.useCase.removeItemForUser(2, item.getId()));
        fixture.useCase.removeItemForUser(1, item.getId());
        assertTrue(fixture.items.findById(item.getId()).isEmpty());
    }

    @Test
    void reportsDeletionRaceAndMissingParent() {
        Fixture fixture = new Fixture();
        IRundownItemRepository repository = mock(IRundownItemRepository.class);
        RundownItem item = new RundownItem(
                88, fixture.acara.getId(), null, KategoriItem.RUNDOWN, "Item", "",
                null, null, false, null
        );
        when(repository.findById(88)).thenReturn(Optional.of(item));
        when(repository.deleteById(88)).thenReturn(false);
        RundownUseCase useCase = new RundownUseCase(repository, fixture.seksis, fixture.acaras);
        assertThrows(EntityNotFoundException.class, () -> useCase.removeItemForUser(1, 88));

        RundownItem orphan = fixture.items.save(
                999, null, KategoriItem.RUNDOWN, "Orphan", "", null, null
        );
        assertThrows(EntityNotFoundException.class, () -> fixture.useCase.setSelesai(1, orphan.getId(), true));
    }

    private static final class Fixture {
        private final InMemoryAcaraRepository acaras = new InMemoryAcaraRepository();
        private final InMemorySeksiRepository seksis = new InMemorySeksiRepository();
        private final InMemoryRundownItemRepository items = new InMemoryRundownItemRepository();
        private final Acara acara = acaras.save(
                1, "Acara", LocalDate.of(2026, 8, 1), "", ""
        );
        private final Acara otherAcara = acaras.save(
                2, "Acara lain", LocalDate.of(2026, 8, 2), "", ""
        );
        private final Seksi seksi = seksis.save(acara.getId(), "Seksi", "", "");
        private final Seksi otherSeksi = seksis.save(otherAcara.getId(), "Seksi lain", "", "");
        private final RundownUseCase useCase = new RundownUseCase(items, seksis, acaras);
    }
}
