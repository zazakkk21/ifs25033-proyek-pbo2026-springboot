package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAiRundownService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RundownAiUseCaseTests {
    @Test
    void generatesWithOwnedAcaraDetailsAndPropagatesServiceFailure() throws Exception {
        InMemoryAcaraRepository acaraRepository = new InMemoryAcaraRepository();
        var acara = acaraRepository.save(1, "  Seminar ", LocalDate.of(2026, 8, 1), "", "Detail");
        InMemoryRundownItemRepository items = new InMemoryRundownItemRepository();
        AiGeneratedItem generated = new AiGeneratedItem(
                KategoriItem.RUNDOWN, "Pembukaan", "", LocalTime.of(9, 0), LocalTime.of(10, 0)
        );
        AtomicReference<List<String>> request = new AtomicReference<>();
        IAiRundownService ai = (nama, deskripsi, instruksi) -> {
            request.set(List.of(nama, deskripsi, instruksi));
            return List.of(generated);
        };
        RundownAiUseCase useCase = new RundownAiUseCase(ai, items, acaraRepository);

        assertEquals(List.of(generated), useCase.generate(1, acara.getId(), "  Buat rundown "));
        assertEquals(List.of("  Seminar ", "Detail", "Buat rundown"), request.get());
        assertThrows(ValidationException.class, () -> useCase.generate(1, acara.getId(), null));
        assertThrows(ValidationException.class, () -> useCase.generate(1, acara.getId(), "  "));
        assertThrows(EntityNotFoundException.class, () -> useCase.generate(1, 999, "Buat"));
        assertThrows(ValidationException.class, () -> useCase.generate(2, acara.getId(), "Buat"));

        IAiRundownService failingAi = (nama, deskripsi, instruksi) -> {
            throw new DomainException("AI gagal");
        };
        RundownAiUseCase failingUseCase = new RundownAiUseCase(failingAi, items, acaraRepository);
        assertEquals("AI gagal", assertThrows(
                DomainException.class, () -> failingUseCase.generate(1, acara.getId(), "Buat")
        ).getMessage());
    }

    @Test
    void savesOnlyProvidedItemsForOwnedAcara() throws Exception {
        InMemoryAcaraRepository acaraRepository = new InMemoryAcaraRepository();
        var acara = acaraRepository.save(1, "Acara", LocalDate.of(2026, 8, 1), "", "");
        InMemoryRundownItemRepository items = new InMemoryRundownItemRepository();
        RundownAiUseCase useCase = new RundownAiUseCase((nama, deskripsi, instruksi) -> List.of(), items, acaraRepository);
        List<AiGeneratedItem> generated = List.of(
                new AiGeneratedItem(KategoriItem.RUNDOWN, "  Mulai ", "  Sambutan ", LocalTime.NOON, null),
                new AiGeneratedItem(KategoriItem.PERSIAPAN, "Spanduk", null, null, null)
        );

        var saved = useCase.saveGenerated(1, acara.getId(), generated);
        assertEquals(2, saved.size());
        assertEquals("Mulai", saved.get(0).getJudul());
        assertEquals("Sambutan", saved.get(0).getDeskripsi());
        assertEquals(LocalTime.NOON, saved.get(0).getWaktuMulai());
        assertEquals(null, saved.get(0).getSeksiId());
        assertEquals("", saved.get(1).getDeskripsi());
        assertThrows(ValidationException.class, () -> useCase.saveGenerated(1, acara.getId(), null));
        assertThrows(ValidationException.class, () -> useCase.saveGenerated(1, acara.getId(), List.of()));
        assertThrows(EntityNotFoundException.class, () -> useCase.saveGenerated(1, 999, generated));
        assertThrows(ValidationException.class, () -> useCase.saveGenerated(2, acara.getId(), generated));
    }
}
