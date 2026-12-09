package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SeksiTests {

    @Test
    void constructorAndChangeMethodsManageSectionFields() {
        Seksi seksi = new Seksi(3, 9, "Acara", null, null);

        assertEquals(3, seksi.getId());
        assertEquals(9, seksi.getAcaraId());
        assertEquals("Acara", seksi.getNama());
        assertEquals("", seksi.getKetua());
        assertEquals("", seksi.getDeskripsi());

        seksi.changeNama("Konsumsi");
        seksi.changeKetua("Dina");
        seksi.changeDeskripsi("Menyiapkan makanan");

        assertEquals("Konsumsi", seksi.getNama());
        assertEquals("Dina", seksi.getKetua());
        assertEquals("Menyiapkan makanan", seksi.getDeskripsi());

        seksi.changeKetua(null);
        seksi.changeDeskripsi(null);
        assertEquals("", seksi.getKetua());
        assertEquals("", seksi.getDeskripsi());
    }
}
