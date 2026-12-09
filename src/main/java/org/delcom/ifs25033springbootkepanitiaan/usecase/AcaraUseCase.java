package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AcaraSortOption;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RingkasanAcara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Mengelola daftar acara, kepemilikan, dan ringkasannya.
 */
public class AcaraUseCase {
    private final IAcaraRepository acaraRepository;
    private final IRundownItemRepository itemRepository;

    public AcaraUseCase(IAcaraRepository acaraRepository, IRundownItemRepository itemRepository) {
        this.acaraRepository = acaraRepository;
        this.itemRepository = itemRepository;
    }

    /** Mencari dan mengurutkan acara milik pengguna. */
    public List<Acara> listAcara(int userId, String keyword, AcaraSortOption sort) {
        AcaraSortOption sortOption = sort == null ? AcaraSortOption.TERBARU : sort;
        Stream<Acara> acara = acaraRepository.findByUserId(userId).stream();
        if (keyword != null && !keyword.isBlank()) {
            String normalizedKeyword = keyword.trim().toLowerCase(Locale.ROOT);
            acara = acara.filter(item -> item.getNama().toLowerCase(Locale.ROOT).contains(normalizedKeyword));
        }
        return acara.sorted(sortOption.comparator()).toList();
    }

    /** Mengambil seluruh acara tanpa pemeriksaan kepemilikan untuk admin. */
    public List<Acara> getAllAcara() {
        return acaraRepository.findAll();
    }

    /** Mengambil acara setelah memastikan acara dimiliki pengguna. */
    public Acara getAcaraForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        return requireOwnedAcara(userId, id);
    }

    /** Menambahkan acara setelah memeriksa nama dan tanggal. */
    public Acara addAcara(int userId, String nama, LocalDate tanggal, String lokasi, String deskripsi)
            throws ValidationException {
        validateNama(nama);
        if (tanggal == null) {
            throw new ValidationException("Tanggal acara wajib diisi");
        }
        return acaraRepository.save(
                userId, nama.trim(), tanggal, trimNullable(lokasi), deskripsi == null ? "" : deskripsi.trim()
        );
    }

    /** Mengubah field acara yang diberikan; nilai null tidak mengubah field. */
    public void updateAcaraForUser(
            int userId,
            int id,
            String nama,
            LocalDate tanggal,
            String lokasi,
            String deskripsi,
            String coverPath,
            boolean clearCover
    ) throws EntityNotFoundException, ValidationException {
        Acara acara = requireOwnedAcara(userId, id);
        if (nama != null) {
            validateNama(nama);
            acara.changeNama(nama.trim());
        }
        if (tanggal != null) {
            acara.changeTanggal(tanggal);
        }
        if (lokasi != null) {
            acara.changeLokasi(lokasi.trim());
        }
        if (deskripsi != null) {
            acara.changeDeskripsi(deskripsi.trim());
        }
        if (clearCover) {
            acara.changeCoverPath(null);
        } else if (coverPath != null) {
            acara.changeCoverPath(coverPath.trim());
        }
        acaraRepository.update(acara);
    }

    /** Menghapus acara milik pengguna. */
    public void removeAcaraForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        Acara acara = requireOwnedAcara(userId, id);
        if (!acaraRepository.deleteById(acara.getId())) {
            throw new EntityNotFoundException("Acara", id);
        }
    }

    /** Menghitung ringkasan acara dan item pengguna untuk tanggal yang diberikan. */
    public RingkasanAcara ringkasan(int userId, LocalDate hariIni) {
        List<Acara> acara = acaraRepository.findByUserId(userId);
        int totalItem = 0;
        int itemBelumSelesai = 0;
        for (Acara itemAcara : acara) {
            for (RundownItem item : itemRepository.findByAcaraId(itemAcara.getId())) {
                totalItem++;
                if (!item.isSelesai()) {
                    itemBelumSelesai++;
                }
            }
        }
        LocalDate batasAkhir = hariIni.plusDays(7);
        long acaraMendekati = acara.stream()
                .filter(item -> !item.getTanggal().isBefore(hariIni) && !item.getTanggal().isAfter(batasAkhir))
                .count();
        return new RingkasanAcara(acara.size(), totalItem, itemBelumSelesai, (int) acaraMendekati);
    }

    private Acara requireOwnedAcara(int userId, int id) throws EntityNotFoundException, ValidationException {
        Optional<Acara> found = acaraRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException("Acara", id);
        }
        Acara acara = found.get();
        if (acara.getUserId() != userId) {
            throw new ValidationException("Acara bukan milik pengguna ini");
        }
        return acara;
    }

    private static void validateNama(String nama) throws ValidationException {
        if (nama == null || nama.trim().isEmpty()) {
            throw new ValidationException("Nama acara tidak boleh kosong");
        }
    }

    private static String trimNullable(String value) {
        return value == null ? null : value.trim();
    }
}
