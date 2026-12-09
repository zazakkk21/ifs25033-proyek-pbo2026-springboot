package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemorySeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SeksiUseCaseTests {
    @Test
    void listsAddsUpdatesAndRemovesSeksi() throws Exception {
        InMemoryAcaraRepository acaraRepository = new InMemoryAcaraRepository();
        InMemorySeksiRepository seksiRepository = new InMemorySeksiRepository();
        Acara acara = acaraRepository.save(1, "Acara", LocalDate.of(2026, 8, 1), "", "");
        Acara acaraLain = acaraRepository.save(2, "Acara lain", LocalDate.of(2026, 8, 2), "", "");
        SeksiUseCase useCase = new SeksiUseCase(seksiRepository, acaraRepository);

        Seksi seksi = useCase.addSeksi(1, acara.getId(), "  Konsumsi ", "  Rani ", null);
        assertEquals("Konsumsi", seksi.getNama());
        assertEquals("Rani", seksi.getKetua());
        assertEquals("", seksi.getDeskripsi());
        assertEquals(List.of(seksi), useCase.listSeksi(1, acara.getId()));
        assertEquals(List.of(seksi), useCase.listSeksiByAcara(acara.getId()));
        assertEquals(List.of(), useCase.listSeksiByAcara(999));
        Seksi withoutKetua = useCase.addSeksi(1, acara.getId(), " Logistik ", null, "  Jadwal ");
        assertEquals("", withoutKetua.getKetua());
        assertEquals("Jadwal", withoutKetua.getDeskripsi());

        useCase.updateSeksiForUser(1, seksi.getId(), null, null, null);
        assertEquals("Konsumsi", seksi.getNama());
        useCase.updateSeksiForUser(1, seksi.getId(), "  Publikasi ", "  Dini ", "  Rilis ");
        assertEquals("Publikasi", seksi.getNama());
        assertEquals("Dini", seksi.getKetua());
        assertEquals("Rilis", seksi.getDeskripsi());
        useCase.updateSeksiForUser(1, seksi.getId(), null, " Ketua ", null);
        assertEquals("Ketua", seksi.getKetua());

        assertEquals("Nama seksi tidak boleh kosong", assertThrows(
                ValidationException.class, () -> useCase.addSeksi(1, acara.getId(), " ", "", "")
        ).getMessage());
        assertThrows(ValidationException.class, () -> useCase.addSeksi(1, acara.getId(), null, "", ""));
        assertThrows(
                ValidationException.class,
                () -> useCase.updateSeksiForUser(1, seksi.getId(), " ", null, null)
        );
        assertThrows(EntityNotFoundException.class, () -> useCase.listSeksi(1, 999));
        assertThrows(EntityNotFoundException.class, () -> useCase.addSeksi(1, 999, "Seksi", "", ""));
        assertThrows(ValidationException.class, () -> useCase.listSeksi(1, acaraLain.getId()));
        assertThrows(ValidationException.class, () -> useCase.addSeksi(1, acaraLain.getId(), "Seksi", "", ""));
        assertThrows(EntityNotFoundException.class, () -> useCase.updateSeksiForUser(1, 999, null, null, null));
        assertThrows(ValidationException.class, () -> useCase.updateSeksiForUser(2, seksi.getId(), null, null, null));
        assertThrows(EntityNotFoundException.class, () -> useCase.removeSeksiForUser(1, 999));
        assertThrows(ValidationException.class, () -> useCase.removeSeksiForUser(2, seksi.getId()));

        useCase.removeSeksiForUser(1, seksi.getId());
        assertTrue(seksiRepository.findById(seksi.getId()).isEmpty());
    }

    @Test
    void reportsMissingParentAndDeletionRace() {
        InMemorySeksiRepository orphanRepository = new InMemorySeksiRepository();
        Seksi orphan = orphanRepository.save(99, "Orphan", "", "");
        SeksiUseCase orphanUseCase = new SeksiUseCase(orphanRepository, new InMemoryAcaraRepository());
        assertThrows(EntityNotFoundException.class, () -> orphanUseCase.updateSeksiForUser(
                1, orphan.getId(), null, null, null
        ));

        ISeksiRepository seksiRepository = mock(ISeksiRepository.class);
        InMemoryAcaraRepository acaraRepository = new InMemoryAcaraRepository();
        Acara acara = acaraRepository.save(1, "Acara", LocalDate.of(2026, 8, 1), "", "");
        Seksi seksi = new Seksi(8, acara.getId(), "Seksi", "", "");
        when(seksiRepository.findById(8)).thenReturn(Optional.of(seksi));
        when(seksiRepository.deleteById(8)).thenReturn(false);
        SeksiUseCase raceUseCase = new SeksiUseCase(seksiRepository, acaraRepository);
        assertThrows(EntityNotFoundException.class, () -> raceUseCase.removeSeksiForUser(1, 8));
    }
}
