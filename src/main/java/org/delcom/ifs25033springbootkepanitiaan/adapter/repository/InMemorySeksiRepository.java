package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;

import java.util.List;

/**
 * Repository seksi sederhana untuk pengujian dan penggunaan tanpa database.
 */
public class InMemorySeksiRepository extends InMemoryRepository<Seksi, Integer> implements ISeksiRepository {
    private int idCounter;

    public InMemorySeksiRepository() {
        super(Seksi::getId);
    }

    @Override
    public List<Seksi> findByAcaraId(int acaraId) {
        return findAll().stream().filter(seksi -> seksi.getAcaraId() == acaraId).toList();
    }

    @Override
    public Seksi save(Seksi entity) {
        return super.save(new Seksi(
                nextId(), entity.getAcaraId(), entity.getNama(), entity.getKetua(), entity.getDeskripsi()
        ));
    }

    @Override
    public Seksi save(int acaraId, String nama, String ketua, String deskripsi) {
        return save(new Seksi(0, acaraId, nama, ketua, deskripsi));
    }

    private int nextId() {
        return ++idCounter;
    }
}
