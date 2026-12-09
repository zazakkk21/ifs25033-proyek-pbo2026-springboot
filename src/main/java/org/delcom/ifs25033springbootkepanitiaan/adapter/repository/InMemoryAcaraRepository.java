package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Repository acara sederhana untuk pengujian dan penggunaan tanpa database.
 */
public class InMemoryAcaraRepository extends InMemoryRepository<Acara, Integer> implements IAcaraRepository {
    private int idCounter;

    public InMemoryAcaraRepository() {
        super(Acara::getId);
    }

    @Override
    public List<Acara> findAll() {
        return super.findAll().stream()
                .sorted(Comparator.comparing(
                        Acara::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ).thenComparing(Acara::getId, Comparator.reverseOrder()))
                .toList();
    }

    @Override
    public List<Acara> findByUserId(int userId) {
        return findAll().stream().filter(acara -> acara.getUserId() == userId).toList();
    }

    @Override
    public Acara save(Acara entity) {
        Acara saved = new Acara(
                nextId(),
                entity.getUserId(),
                entity.getNama(),
                entity.getTanggal(),
                entity.getLokasi(),
                entity.getDeskripsi(),
                entity.getCoverPath(),
                entity.getCreatedAt()
        );
        return super.save(saved);
    }

    @Override
    public Acara save(int userId, String nama, LocalDate tanggal, String lokasi, String deskripsi) {
        return save(new Acara(0, userId, nama, tanggal, lokasi, deskripsi, null));
    }

    private int nextId() {
        return ++idCounter;
    }
}
