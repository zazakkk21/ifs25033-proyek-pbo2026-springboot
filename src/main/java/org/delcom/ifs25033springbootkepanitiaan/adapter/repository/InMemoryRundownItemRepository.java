package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;

import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

/**
 * Repository item rundown sederhana untuk pengujian dan penggunaan tanpa database.
 */
public class InMemoryRundownItemRepository
        extends InMemoryRepository<RundownItem, Integer>
        implements IRundownItemRepository {
    private int idCounter;

    public InMemoryRundownItemRepository() {
        super(RundownItem::getId);
    }

    @Override
    public List<RundownItem> findAll() {
        return super.findAll().stream()
                .sorted(Comparator.comparing(
                        RundownItem::getWaktuMulai,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).thenComparing(RundownItem::getId))
                .toList();
    }

    @Override
    public List<RundownItem> findByAcaraId(int acaraId) {
        return findAll().stream().filter(item -> item.getAcaraId() == acaraId).toList();
    }

    @Override
    public RundownItem save(RundownItem entity) {
        return super.save(new RundownItem(
                nextId(),
                entity.getAcaraId(),
                entity.getSeksiId(),
                entity.getKategori(),
                entity.getJudul(),
                entity.getDeskripsi(),
                entity.getWaktuMulai(),
                entity.getWaktuSelesai(),
                entity.isSelesai(),
                entity.getSelesaiPada()
        ));
    }

    @Override
    public RundownItem save(
            int acaraId,
            Integer seksiId,
            KategoriItem kategori,
            String judul,
            String deskripsi,
            LocalTime waktuMulai,
            LocalTime waktuSelesai
    ) {
        return save(new RundownItem(
                0, acaraId, seksiId, kategori, judul, deskripsi,
                waktuMulai, waktuSelesai, false, null
        ));
    }

    private int nextId() {
        return ++idCounter;
    }
}
