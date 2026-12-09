package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

/**
 * Ringkasan jumlah acara dan item milik pengguna.
 */
public record RingkasanAcara(
        int totalAcara,
        int totalItem,
        int itemBelumSelesai,
        int acaraMendekati
) {
}
