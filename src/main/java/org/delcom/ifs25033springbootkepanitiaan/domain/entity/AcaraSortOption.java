package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import java.util.Comparator;

/**
 * Kriteria pengurutan acara untuk daftar pengguna.
 */
public enum AcaraSortOption {
    TERBARU(Comparator.comparing(
            Acara::getCreatedAt,
            Comparator.nullsLast(Comparator.reverseOrder())
    ).thenComparing(Acara::getId, Comparator.reverseOrder())),
    TERLAMA(Comparator.comparing(
            Acara::getCreatedAt,
            Comparator.nullsLast(Comparator.naturalOrder())
    ).thenComparing(Acara::getId)),
    NAMA_AZ(Comparator.comparing(Acara::getNama, String.CASE_INSENSITIVE_ORDER)),
    NAMA_ZA(Comparator.comparing(Acara::getNama, String.CASE_INSENSITIVE_ORDER).reversed()),
    TANGGAL_TERDEKAT(Comparator.comparing(
            Acara::getTanggal,
            Comparator.nullsLast(Comparator.naturalOrder())
    ).thenComparing(Acara::getId)),
    TANGGAL_TERJAUH(Comparator.comparing(
            Acara::getTanggal,
            Comparator.nullsLast(Comparator.reverseOrder())
    )
            .thenComparing(Acara::getId, Comparator.reverseOrder()));

    private final Comparator<Acara> comparator;

    AcaraSortOption(Comparator<Acara> comparator) {
        this.comparator = comparator;
    }

    public Comparator<Acara> comparator() {
        return comparator;
    }

    public String label() {
        return switch (this) {
            case TERBARU -> "Terbaru";
            case TERLAMA -> "Terlama";
            case NAMA_AZ -> "Nama A-Z";
            case NAMA_ZA -> "Nama Z-A";
            case TANGGAL_TERDEKAT -> "Tanggal terdekat";
            case TANGGAL_TERJAUH -> "Tanggal terjauh";
        };
    }
}
