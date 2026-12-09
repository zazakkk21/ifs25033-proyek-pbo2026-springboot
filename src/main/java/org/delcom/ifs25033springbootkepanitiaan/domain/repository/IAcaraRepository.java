package org.delcom.ifs25033springbootkepanitiaan.domain.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;

import java.time.LocalDate;
import java.util.List;

/**
 * Port penyimpanan acara.
 */
public interface IAcaraRepository extends IRepository<Acara, Integer> {
    Acara save(int userId, String nama, LocalDate tanggal, String lokasi, String deskripsi);

    List<Acara> findByUserId(int userId);
}
