package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

/**
 * Filter status selesai untuk item rundown dan persiapan.
 */
public enum RundownStatusFilter {
    ALL,
    UNFINISHED,
    FINISHED;

    public String label() {
        return switch (this) {
            case ALL -> "Semua status";
            case UNFINISHED -> "Belum selesai";
            case FINISHED -> "Sudah selesai";
        };
    }

    public boolean matches(RundownItem item) {
        return switch (this) {
            case ALL -> true;
            case UNFINISHED -> !item.isSelesai();
            case FINISHED -> item.isSelesai();
        };
    }
}
