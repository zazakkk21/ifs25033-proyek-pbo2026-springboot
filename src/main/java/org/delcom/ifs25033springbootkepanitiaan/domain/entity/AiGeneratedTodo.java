package org.delcom.ifs25033springbootkepanitiaan.domain.entity;
/**
 * Representasi todo hasil generasi AI sebelum disimpan ke basis data.
 */
public record AiGeneratedTodo(String title, String description) {

    public AiGeneratedTodo {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Judul todo tidak boleh kosong");
        }
        title = title.trim();
        description = (description == null) ? "" : description.trim();
    }
}