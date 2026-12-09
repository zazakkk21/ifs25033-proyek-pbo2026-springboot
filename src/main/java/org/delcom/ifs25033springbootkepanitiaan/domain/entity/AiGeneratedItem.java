package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import java.time.LocalTime;

/**
 * Representasi item acara hasil generasi AI sebelum disimpan.
 */
public record AiGeneratedItem(
        KategoriItem kategori,
        String judul,
        String deskripsi,
        LocalTime waktuMulai,
        LocalTime waktuSelesai
) {

    public AiGeneratedItem {
        if (kategori == null) {
            throw new IllegalArgumentException("Kategori item tidak boleh kosong");
        }
        if (judul == null || judul.trim().isEmpty()) {
            throw new IllegalArgumentException("Judul item tidak boleh kosong");
        }
        judul = judul.trim();
        deskripsi = deskripsi == null ? "" : deskripsi.trim();
    }
}
