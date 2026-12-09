package org.delcom.ifs25033springbootkepanitiaan.domain.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;

import java.util.List;

/**
 * Port penyimpanan seksi acara.
 */
public interface ISeksiRepository extends IRepository<Seksi, Integer> {
    Seksi save(int acaraId, String nama, String ketua, String deskripsi);

    List<Seksi> findByAcaraId(int acaraId);
}
