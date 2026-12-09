package org.delcom.ifs25033springbootkepanitiaan.domain.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;

import java.time.LocalTime;
import java.util.List;

/**
 * Port penyimpanan item rundown dan persiapan acara.
 */
public interface IRundownItemRepository extends IRepository<RundownItem, Integer> {
    RundownItem save(
            int acaraId,
            Integer seksiId,
            KategoriItem kategori,
            String judul,
            String deskripsi,
            LocalTime waktuMulai,
            LocalTime waktuSelesai
    );

    List<RundownItem> findByAcaraId(int acaraId);
}
