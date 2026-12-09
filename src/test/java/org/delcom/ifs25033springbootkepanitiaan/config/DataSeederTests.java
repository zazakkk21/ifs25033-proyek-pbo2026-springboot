package org.delcom.ifs25033springbootkepanitiaan.config;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemoryRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.InMemorySeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.UserRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.SeksiUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSeederTests {
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-03-10T12:00:00Z"),
            ZoneId.of("Asia/Jakarta")
    );

    @Test
    void seedsThreeEventsWithSectionsAndItemsForAdmin() throws Exception {
        Fixture fixture = new Fixture(true);

        fixture.seeder.run(new DefaultApplicationArguments(new String[0]));

        List<Acara> acara = fixture.acaraRepository.findByUserId(fixture.admin.getId());
        assertEquals(3, acara.size());
        assertEquals(
                List.of(LocalDate.of(2026, 3, 13), LocalDate.of(2026, 3, 30), LocalDate.of(2026, 4, 24)),
                acara.stream().map(Acara::getTanggal).sorted().toList()
        );
        assertEquals(15, fixture.itemRepository.findAll().size());
        assertEquals(7, fixture.seksiRepository.findAll().size());
        assertTrue(fixture.itemRepository.findAll().stream()
                .anyMatch(item -> item.getKategori() == KategoriItem.RUNDOWN));
        assertTrue(fixture.itemRepository.findAll().stream()
                .anyMatch(item -> item.getKategori() == KategoriItem.PERSIAPAN));
        assertTrue(fixture.itemRepository.findAll().stream().anyMatch(item -> item.getWaktuMulai() == null));
        assertTrue(fixture.itemRepository.findAll().stream().anyMatch(item -> item.getSeksiId() == null));
        assertTrue(fixture.itemRepository.findAll().stream().anyMatch(item -> item.isSelesai()));
        assertTrue(fixture.itemRepository.findAll().stream().anyMatch(item -> !item.isSelesai()));
        assertTrue(fixture.seksiRepository.findAll().stream()
                .allMatch(seksi -> seksi.getKetua() != null && !seksi.getKetua().isBlank()));
    }

    @Test
    void runningSeederTwiceDoesNotDuplicateExamples() throws Exception {
        Fixture fixture = new Fixture(true);
        fixture.seeder.run(new DefaultApplicationArguments(new String[0]));
        fixture.seeder.run(new DefaultApplicationArguments(new String[0]));

        assertEquals(3, fixture.acaraRepository.findAll().size());
        assertEquals(15, fixture.itemRepository.findAll().size());
    }

    @Test
    void doesNothingWhenConfiguredAccountIsMissingOrNotAdmin() throws Exception {
        Fixture missingAdmin = new Fixture(false);
        missingAdmin.seeder.run(new DefaultApplicationArguments(new String[0]));
        assertTrue(missingAdmin.acaraRepository.findAll().isEmpty());

        Fixture regularUser = new Fixture(false);
        regularUser.userRepository.saveNew("root", "hash", "Pengguna biasa", Role.USER);
        regularUser.seeder.run(new DefaultApplicationArguments(new String[0]));
        assertTrue(regularUser.acaraRepository.findAll().isEmpty());
    }

    @Test
    void doesNotChangeExistingAcara() throws Exception {
        Fixture fixture = new Fixture(true);
        Acara existing = fixture.acaraUseCase.addAcara(
                fixture.admin.getId(),
                "Acara yang sudah ada",
                LocalDate.of(2026, 3, 11),
                "Aula",
                "Data awal"
        );

        fixture.seeder.run(new DefaultApplicationArguments(new String[0]));

        assertEquals(List.of(existing.getId()), fixture.acaraRepository.findAll().stream()
                .map(Acara::getId).toList());
        assertTrue(fixture.seksiRepository.findAll().isEmpty());
        assertTrue(fixture.itemRepository.findAll().isEmpty());
    }

    private static final class Fixture {
        private final UserRepository userRepository = new UserRepository();
        private final InMemoryAcaraRepository acaraRepository = new InMemoryAcaraRepository();
        private final InMemorySeksiRepository seksiRepository = new InMemorySeksiRepository();
        private final InMemoryRundownItemRepository itemRepository = new InMemoryRundownItemRepository();
        private final AcaraUseCase acaraUseCase = new AcaraUseCase(acaraRepository, itemRepository);
        private final SeksiUseCase seksiUseCase = new SeksiUseCase(seksiRepository, acaraRepository);
        private final RundownUseCase rundownUseCase = new RundownUseCase(
                itemRepository, seksiRepository, acaraRepository
        );
        private final User admin;
        private final DataSeeder seeder;

        private Fixture(boolean createAdmin) {
            admin = createAdmin
                    ? userRepository.saveNew("root", "hash", "Administrator", Role.ADMIN)
                    : null;
            seeder = new DataSeeder(
                    userRepository, acaraUseCase, seksiUseCase, rundownUseCase, FIXED_CLOCK, "root"
            );
        }
    }
}
