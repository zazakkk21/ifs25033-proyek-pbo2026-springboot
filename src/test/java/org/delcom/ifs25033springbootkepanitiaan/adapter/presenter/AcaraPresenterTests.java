package org.delcom.ifs25033springbootkepanitiaan.adapter.presenter;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AcaraPresenterTests {
    @Test
    void formatsDateInIndonesian() {
        assertEquals("05 Januari 2026", new AcaraPresenter().formatTanggal(LocalDate.of(2026, 1, 5)));
    }
}
