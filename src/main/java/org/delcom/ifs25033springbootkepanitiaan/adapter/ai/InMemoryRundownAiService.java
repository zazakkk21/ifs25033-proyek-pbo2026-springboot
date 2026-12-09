package org.delcom.ifs25033springbootkepanitiaan.adapter.ai;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAiRundownService;

import java.time.LocalTime;
import java.util.List;

/**
 * Layanan AI tiruan untuk pengujian dan penggunaan tanpa jaringan.
 */
public class InMemoryRundownAiService implements IAiRundownService {
    @Override
    public List<AiGeneratedItem> generate(String namaAcara, String deskripsi, String instruksi)
            throws DomainException {
        if (instruksi == null || instruksi.isBlank()) {
            throw new ValidationException("Instruksi tidak boleh kosong");
        }
        return List.of(
                new AiGeneratedItem(
                        KategoriItem.RUNDOWN,
                        "Pembukaan acara",
                        "Pembawa acara membuka kegiatan " + safeText(namaAcara),
                        LocalTime.of(8, 0),
                        LocalTime.of(8, 15)
                ),
                new AiGeneratedItem(
                        KategoriItem.PERSIAPAN,
                        "Menyiapkan perlengkapan",
                        safeText(deskripsi),
                        null,
                        null
                )
        );
    }

    private static String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
