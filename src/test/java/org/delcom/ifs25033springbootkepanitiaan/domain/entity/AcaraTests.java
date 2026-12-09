package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class AcaraTests {

    @Test
    void fullConstructorAndChangeMethodsManageEventFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 8, 0);
        Acara acara = new Acara(
                7, 12, "Seminar", LocalDate.of(2026, 2, 1), "Aula", "Deskripsi", "cover.png", createdAt
        );

        assertEquals(7, acara.getId());
        assertEquals(12, acara.getUserId());
        assertEquals("Seminar", acara.getNama());
        assertEquals(LocalDate.of(2026, 2, 1), acara.getTanggal());
        assertEquals("Aula", acara.getLokasi());
        assertEquals("Deskripsi", acara.getDeskripsi());
        assertEquals("cover.png", acara.getCoverPath());
        assertEquals(createdAt, acara.getCreatedAt());

        acara.changeNama("Seminar Baru");
        acara.changeTanggal(LocalDate.of(2026, 3, 1));
        acara.changeLokasi(null);
        acara.changeDeskripsi(null);
        acara.changeCoverPath(null);

        assertEquals("Seminar Baru", acara.getNama());
        assertEquals(LocalDate.of(2026, 3, 1), acara.getTanggal());
        assertNull(acara.getLokasi());
        assertEquals("", acara.getDeskripsi());
        assertNull(acara.getCoverPath());

        acara.changeDeskripsi("Deskripsi baru");
        assertEquals("Deskripsi baru", acara.getDeskripsi());
    }

    @Test
    void practicalConstructorSetsCreationTimeAndNormalizesNullDescription() {
        LocalDateTime before = LocalDateTime.now();
        Acara acara = new Acara(1, 2, "Acara", LocalDate.of(2026, 4, 1), "Kampus", null, null);
        LocalDateTime after = LocalDateTime.now();

        assertEquals("", acara.getDeskripsi());
        assertNull(acara.getCoverPath());
        assertFalse(acara.getCreatedAt().isBefore(before));
        assertFalse(acara.getCreatedAt().isAfter(after));
    }
}
