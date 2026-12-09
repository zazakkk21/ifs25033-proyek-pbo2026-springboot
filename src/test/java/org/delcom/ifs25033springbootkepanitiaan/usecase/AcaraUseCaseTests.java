package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AcaraSortOption;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RingkasanAcara;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AcaraUseCaseTests {
    private static final LocalDate HARI_INI = LocalDate.of(2026, 8, 10);

    @Test
    void listsSearchesSortsAndChecksOwnedAcara() throws Exception {
        InMemoryAcaraRepository repository = new InMemoryAcaraRepository();
        InMemoryRundownItemRepository items = new InMemoryRundownItemRepository();
        AcaraUseCase useCase = new AcaraUseCase(repository, items);
        Acara first = repository.save(new Acara(
                0, 1, "Kampus Pagi", HARI_INI, "", "", null, LocalDateTime.of(2026, 1, 1, 8, 0)
        ));
        Acara otherOwner = repository.save(new Acara(
                0, 2, "Kampus Malam", HARI_INI, "", "", null, LocalDateTime.of(2026, 1, 2, 8, 0)
        ));
        Acara latest = repository.save(new Acara(
                0, 1, "Seminar Kampus", HARI_INI, "", "", null, LocalDateTime.of(2026, 1, 3, 8, 0)
        ));

        assertEquals(List.of(latest, first), useCase.listAcara(1, null, null));
        assertEquals(List.of(latest, first), useCase.listAcara(1, "  KAMPUS ", AcaraSortOption.TERBARU));
        assertEquals(List.of(first, latest), useCase.listAcara(1, " ", AcaraSortOption.NAMA_AZ));
        assertEquals(List.of(latest, otherOwner, first), useCase.getAllAcara());
        assertEquals(first, useCase.getAcaraForUser(1, first.getId()));
        assertThrows(EntityNotFoundException.class, () -> useCase.getAcaraForUser(1, 999));
        ValidationException ownership = assertThrows(
                ValidationException.class, () -> useCase.getAcaraForUser(1, otherOwner.getId())
        );
        assertEquals("Acara bukan milik pengguna ini", ownership.getMessage());
    }

    @Test
    void addsUpdatesAndRemovesAcaraWithValidation() throws Exception {
        InMemoryAcaraRepository repository = new InMemoryAcaraRepository();
        AcaraUseCase useCase = new AcaraUseCase(repository, new InMemoryRundownItemRepository());
        Acara acara = useCase.addAcara(1, "  Seminar  ", HARI_INI, " Aula ", null);
        assertEquals("Seminar", acara.getNama());
        assertEquals("Aula", acara.getLokasi());
        assertEquals("", acara.getDeskripsi());
        Acara withoutLocation = useCase.addAcara(1, "Lokasi belum ditentukan", HARI_INI, null, "  Catatan ");
        assertNull(withoutLocation.getLokasi());
        assertEquals("Catatan", withoutLocation.getDeskripsi());

        useCase.updateAcaraForUser(1, acara.getId(), null, null, null, null, null, false);
        assertEquals("Seminar", acara.getNama());
        useCase.updateAcaraForUser(
                1, acara.getId(), "  Konser ", HARI_INI.plusDays(1), " Lapangan ",
                "  Deskripsi ", " cover.png ", false
        );
        assertEquals("Konser", acara.getNama());
        assertEquals(HARI_INI.plusDays(1), acara.getTanggal());
        assertEquals("Lapangan", acara.getLokasi());
        assertEquals("Deskripsi", acara.getDeskripsi());
        assertEquals("cover.png", acara.getCoverPath());
        useCase.updateAcaraForUser(1, acara.getId(), null, null, null, null, "ignored.png", true);
        assertNull(acara.getCoverPath());

        assertEquals("Nama acara tidak boleh kosong", assertThrows(
                ValidationException.class, () -> useCase.addAcara(1, "  ", HARI_INI, "", "")
        ).getMessage());
        assertEquals("Nama acara tidak boleh kosong", assertThrows(
                ValidationException.class, () -> useCase.addAcara(1, null, HARI_INI, "", "")
        ).getMessage());
        assertEquals("Tanggal acara wajib diisi", assertThrows(
                ValidationException.class, () -> useCase.addAcara(1, "Acara", null, "", "")
        ).getMessage());
        assertThrows(
                ValidationException.class,
                () -> useCase.updateAcaraForUser(1, acara.getId(), " ", null, null, null, null, false)
        );
        assertThrows(
                EntityNotFoundException.class,
                () -> useCase.updateAcaraForUser(1, 999, null, null, null, null, null, false)
        );
        assertThrows(
                ValidationException.class,
                () -> useCase.updateAcaraForUser(2, acara.getId(), null, null, null, null, null, false)
        );

        useCase.removeAcaraForUser(1, acara.getId());
        assertTrue(repository.findById(acara.getId()).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> useCase.removeAcaraForUser(1, acara.getId()));
        Acara other = repository.save(2, "Acara lain", HARI_INI, "", "");
        assertThrows(ValidationException.class, () -> useCase.removeAcaraForUser(1, other.getId()));
    }

    @Test
    void reportsSummaryUsingInclusiveDateWindowAndOnlyUsersItems() {
        InMemoryAcaraRepository acaraRepository = new InMemoryAcaraRepository();
        InMemoryRundownItemRepository itemRepository = new InMemoryRundownItemRepository();
        AcaraUseCase useCase = new AcaraUseCase(acaraRepository, itemRepository);
        Acara before = acaraRepository.save(1, "Kemarin", HARI_INI.minusDays(1), "", "");
        Acara today = acaraRepository.save(1, "Hari ini", HARI_INI, "", "");
        Acara lastDay = acaraRepository.save(1, "Hari ketujuh", HARI_INI.plusDays(7), "", "");
        acaraRepository.save(1, "Hari kedelapan", HARI_INI.plusDays(8), "", "");
        Acara otherUser = acaraRepository.save(2, "Pengguna lain", HARI_INI, "", "");

        itemRepository.save(before.getId(), null, KategoriItem.RUNDOWN, "Selesai", "", null, null)
                .changeSelesai(true);
        itemRepository.save(today.getId(), null, KategoriItem.PERSIAPAN, "Belum", "", null, null);
        itemRepository.save(lastDay.getId(), null, KategoriItem.RUNDOWN, "Juga belum", "", null, null);
        itemRepository.save(otherUser.getId(), null, KategoriItem.RUNDOWN, "Bukan milik", "", null, null);

        RingkasanAcara summary = useCase.ringkasan(1, HARI_INI);
        assertEquals(4, summary.totalAcara());
        assertEquals(3, summary.totalItem());
        assertEquals(2, summary.itemBelumSelesai());
        assertEquals(2, summary.acaraMendekati());

        RingkasanAcara empty = new AcaraUseCase(new InMemoryAcaraRepository(), itemRepository)
                .ringkasan(99, HARI_INI);
        assertEquals(new RingkasanAcara(0, 0, 0, 0), empty);
    }

    @Test
    void reportsNotFoundIfRepositoryDeletesAfterOwnershipCheck() {
        IAcaraRepository repository = mock(IAcaraRepository.class);
        Acara acara = new Acara(8, 1, "Acara", HARI_INI, "", "", null);
        when(repository.findById(8)).thenReturn(Optional.of(acara));
        when(repository.deleteById(8)).thenReturn(false);
        AcaraUseCase useCase = new AcaraUseCase(repository, new InMemoryRundownItemRepository());
        assertThrows(EntityNotFoundException.class, () -> useCase.removeAcaraForUser(1, 8));
    }
}
