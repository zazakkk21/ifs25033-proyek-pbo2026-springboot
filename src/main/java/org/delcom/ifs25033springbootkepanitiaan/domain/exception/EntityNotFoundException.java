package org.delcom.ifs25033springbootkepanitiaan.domain.exception;
/**
 * Exception yang dilempar ketika entitas dengan ID tertentu tidak ditemukan.
 */
public class EntityNotFoundException extends DomainException {
    private final int id;

    public EntityNotFoundException(int id) {
        this("Pengguna", id);
    }

    public EntityNotFoundException(String namaEntitas, int id) {
        super(namaEntitas + " dengan ID " + id + " tidak ditemukan.");
        this.id = id;
    }

    public int getId() {
        return id;
    }
}
