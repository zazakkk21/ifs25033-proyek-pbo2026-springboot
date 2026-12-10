package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownStatusFilter;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;

import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Mengelola item rundown/persiapan, validasinya, dan kepemilikannya.
 */
public class RundownUseCase {
    private final IRundownItemRepository itemRepository;
    private final ISeksiRepository seksiRepository;
    private final IAcaraRepository acaraRepository;

    public RundownUseCase(
            IRundownItemRepository itemRepository,
            ISeksiRepository seksiRepository,
            IAcaraRepository acaraRepository
    ) {
        this.itemRepository = itemRepository;
        this.seksiRepository = seksiRepository;
        this.acaraRepository = acaraRepository;
    }

    /** Mencari, memfilter, dan mengurutkan item acara milik pengguna. */
    public List<RundownItem> listItems(
            int userId,
            int acaraId,
            KategoriItem kategori,
            RundownStatusFilter status,
            String keyword
    ) throws EntityNotFoundException, ValidationException {
        requireOwnedAcara(userId, acaraId);
        RundownStatusFilter statusFilter = status == null ? RundownStatusFilter.ALL : status;
        Stream<RundownItem> items = itemRepository.findByAcaraId(acaraId).stream()
                .filter(statusFilter::matches);
        if (kategori != null) {
            items = items.filter(item -> item.getKategori() == kategori);
        }
        if (keyword != null && !keyword.isBlank()) {
            String normalizedKeyword = keyword.trim().toLowerCase(Locale.ROOT);
            items = items.filter(item -> item.getJudul().toLowerCase(Locale.ROOT).contains(normalizedKeyword));
        }
        return items.sorted(Comparator.comparing(
                RundownItem::getWaktuMulai,
                Comparator.nullsLast(Comparator.naturalOrder())
        ).thenComparingInt(RundownItem::getId)).toList();
    }

    /** Mengambil semua item acara tanpa pemeriksaan kepemilikan untuk admin. */
    public List<RundownItem> listItemsByAcara(int acaraId) {
        return itemRepository.findByAcaraId(acaraId);
    }

    /** Menambahkan item setelah memeriksa acara, seksi, judul, kategori, dan waktu. */
    public RundownItem addItem(
            int userId,
            int acaraId,
            Integer seksiId,
            KategoriItem kategori,
            String judul,
            String deskripsi,
            LocalTime waktuMulai,
            LocalTime waktuSelesai
    ) throws EntityNotFoundException, ValidationException {
        requireOwnedAcara(userId, acaraId);
        validateItem(kategori, judul, waktuMulai, waktuSelesai);
        validateSeksi(acaraId, seksiId);
        return itemRepository.save(
                acaraId,
                seksiId,
                kategori,
                judul.trim(),
                deskripsi == null ? "" : deskripsi.trim(),
                waktuMulai,
                waktuSelesai
        );
    }

    /** Mengubah field item yang diberikan; flag clear mengosongkan seksi atau kedua waktunya. */
    public void updateItemForUser(
            int userId,
            int id,
            Integer seksiId,
            boolean clearSeksi,
            String judul,
            String deskripsi,
            LocalTime waktuMulai,
            LocalTime waktuSelesai,
            boolean clearWaktu
    ) throws EntityNotFoundException, ValidationException {
        RundownItem item = requireOwnedItem(userId, id);
        if (judul != null) {
            validateJudul(judul);
        }
        Integer updatedSeksiId;
        if (clearSeksi) {
            updatedSeksiId = null;
        } else if (seksiId == null) {
            updatedSeksiId = item.getSeksiId();
        } else {
            updatedSeksiId = seksiId;
        }
        if (!clearSeksi && seksiId != null) {
            validateSeksi(item.getAcaraId(), seksiId);
        }
        LocalTime updatedWaktuMulai;
        if (clearWaktu) {
            updatedWaktuMulai = null;
        } else if (waktuMulai == null) {
            updatedWaktuMulai = item.getWaktuMulai();
        } else {
            updatedWaktuMulai = waktuMulai;
        }
        LocalTime updatedWaktuSelesai;
        if (clearWaktu) {
            updatedWaktuSelesai = null;
        } else if (waktuSelesai == null) {
            updatedWaktuSelesai = item.getWaktuSelesai();
        } else {
            updatedWaktuSelesai = waktuSelesai;
        }
        validateWaktu(updatedWaktuMulai, updatedWaktuSelesai);

        item.changeSeksiId(updatedSeksiId);
        if (judul != null) {
            item.changeJudul(judul.trim());
        }
        if (deskripsi != null) {
            item.changeDeskripsi(deskripsi.trim());
        }
        item.changeWaktuMulai(updatedWaktuMulai);
        item.changeWaktuSelesai(updatedWaktuSelesai);
        itemRepository.update(item);
    }

    /** Mengubah status selesai item milik pengguna. */
    public void setSelesai(int userId, int id, boolean selesai)
            throws EntityNotFoundException, ValidationException {
        RundownItem item = requireOwnedItem(userId, id);
        item.changeSelesai(selesai);
        itemRepository.update(item);
    }

    /** Menghapus item milik pengguna. */
    public void removeItemForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        RundownItem item = requireOwnedItem(userId, id);
        if (!itemRepository.deleteById(item.getId())) {
            throw new EntityNotFoundException("Item rundown", id);
        }
    }

    private RundownItem requireOwnedItem(int userId, int id) throws EntityNotFoundException, ValidationException {
        Optional<RundownItem> found = itemRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException("Item rundown", id);
        }
        RundownItem item = found.get();
        Optional<Acara> acaraFound = acaraRepository.findById(item.getAcaraId());
        if (acaraFound.isEmpty()) {
            throw new EntityNotFoundException("Acara", item.getAcaraId());
        }
        if (acaraFound.get().getUserId() != userId) {
            throw new ValidationException("Item rundown bukan milik pengguna ini");
        }
        return item;
    }

    private Acara requireOwnedAcara(int userId, int acaraId) throws EntityNotFoundException, ValidationException {
        Optional<Acara> found = acaraRepository.findById(acaraId);
        if (found.isEmpty()) {
            throw new EntityNotFoundException("Acara", acaraId);
        }
        Acara acara = found.get();
        if (acara.getUserId() != userId) {
            throw new ValidationException("Acara bukan milik pengguna ini");
        }
        return acara;
    }

    private void validateSeksi(int acaraId, Integer seksiId) throws EntityNotFoundException, ValidationException {
        if (seksiId == null) {
            return;
        }
        Optional<Seksi> found = seksiRepository.findById(seksiId);
        if (found.isEmpty()) {
            throw new EntityNotFoundException("Seksi", seksiId);
        }
        if (found.get().getAcaraId() != acaraId) {
            throw new ValidationException("Seksi bukan milik acara ini");
        }
    }

    private static void validateItem(
            KategoriItem kategori,
            String judul,
            LocalTime waktuMulai,
            LocalTime waktuSelesai
    ) throws ValidationException {
        if (kategori == null) {
            throw new ValidationException("Kategori item wajib diisi");
        }
        validateJudul(judul);
        validateWaktu(waktuMulai, waktuSelesai);
    }

    private static void validateJudul(String judul) throws ValidationException {
        if (judul == null || judul.trim().isEmpty()) {
            throw new ValidationException("Judul item tidak boleh kosong");
        }
    }

    private static void validateWaktu(LocalTime waktuMulai, LocalTime waktuSelesai) throws ValidationException {
        if (waktuMulai != null && waktuSelesai != null && waktuSelesai.isBefore(waktuMulai)) {
            throw new ValidationException("Waktu selesai tidak boleh sebelum waktu mulai");
        }
    }
}
