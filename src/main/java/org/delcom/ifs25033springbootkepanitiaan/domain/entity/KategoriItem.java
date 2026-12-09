package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

/**
 * Jenis item yang dapat dicatat dalam rencana acara.
 */
public enum KategoriItem {
    RUNDOWN,
    PERSIAPAN;

    public String label() {
        return switch (this) {
            case RUNDOWN -> "Rundown";
            case PERSIAPAN -> "Persiapan";
        };
    }
}
