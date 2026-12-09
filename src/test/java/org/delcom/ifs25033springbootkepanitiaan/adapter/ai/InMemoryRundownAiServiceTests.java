package org.delcom.ifs25033springbootkepanitiaan.adapter.ai;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InMemoryRundownAiServiceTests {
    @Test
    void returnsRundownAndPreparationWithoutNetwork() throws Exception {
        var service = new InMemoryRundownAiService();
        var items = service.generate(" Seminar ", "  Rapat kampus ", "Buat agenda");
        assertEquals(2, items.size());
        assertEquals(KategoriItem.RUNDOWN, items.get(0).kategori());
        assertEquals(KategoriItem.PERSIAPAN, items.get(1).kategori());
        assertEquals("Pembukaan acara", items.get(0).judul());
        assertEquals("Rapat kampus", items.get(1).deskripsi());
        assertEquals("", service.generate(null, null, "Instruksi lain").get(1).deskripsi());
    }

    @Test
    void rejectsNullAndBlankInstructions() {
        var service = new InMemoryRundownAiService();
        assertEquals("Instruksi tidak boleh kosong", assertThrows(
                ValidationException.class, () -> service.generate("Acara", "", null)
        ).getMessage());
        assertThrows(ValidationException.class, () -> service.generate("Acara", "", "  "));
    }
}
