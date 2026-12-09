package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;

import java.util.List;
import java.util.Optional;

/**
 * Mengelola seksi dan memastikan akses melalui acara induknya.
 */
public class SeksiUseCase {
    private final ISeksiRepository seksiRepository;
    private final IAcaraRepository acaraRepository;

    public SeksiUseCase(ISeksiRepository seksiRepository, IAcaraRepository acaraRepository) {
        this.seksiRepository = seksiRepository;
        this.acaraRepository = acaraRepository;
    }

    /** Mengambil seksi setelah memeriksa kepemilikan acara. */
    public List<Seksi> listSeksi(int userId, int acaraId) throws EntityNotFoundException, ValidationException {
        requireOwnedAcara(userId, acaraId);
        return seksiRepository.findByAcaraId(acaraId);
    }

    /** Mengambil seksi acara tanpa pemeriksaan kepemilikan untuk admin. */
    public List<Seksi> listSeksiByAcara(int acaraId) {
        return seksiRepository.findByAcaraId(acaraId);
    }

    /** Menambahkan seksi dengan nama yang sudah divalidasi. */
    public Seksi addSeksi(int userId, int acaraId, String nama, String ketua, String deskripsi)
            throws EntityNotFoundException, ValidationException {
        requireOwnedAcara(userId, acaraId);
        validateNama(nama);
        return seksiRepository.save(
                acaraId, nama.trim(), trimNullable(ketua), deskripsi == null ? "" : deskripsi.trim()
        );
    }

    /** Mengubah field seksi yang diberikan; nilai null tidak mengubah field. */
    public void updateSeksiForUser(int userId, int id, String nama, String ketua, String deskripsi)
            throws EntityNotFoundException, ValidationException {
        Seksi seksi = requireOwnedSeksi(userId, id);
        if (nama != null) {
            validateNama(nama);
            seksi.changeNama(nama.trim());
        }
        if (ketua != null) {
            seksi.changeKetua(ketua.trim());
        }
        if (deskripsi != null) {
            seksi.changeDeskripsi(deskripsi.trim());
        }
        seksiRepository.update(seksi);
    }

    /** Menghapus seksi setelah memastikan acara induknya dimiliki pengguna. */
    public void removeSeksiForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        Seksi seksi = requireOwnedSeksi(userId, id);
        if (!seksiRepository.deleteById(seksi.getId())) {
            throw new EntityNotFoundException("Seksi", id);
        }
    }

    private Seksi requireOwnedSeksi(int userId, int id) throws EntityNotFoundException, ValidationException {
        Optional<Seksi> found = seksiRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException("Seksi", id);
        }
        Seksi seksi = found.get();
        Optional<Acara> acaraFound = acaraRepository.findById(seksi.getAcaraId());
        if (acaraFound.isEmpty()) {
            throw new EntityNotFoundException("Acara", seksi.getAcaraId());
        }
        if (acaraFound.get().getUserId() != userId) {
            throw new ValidationException("Seksi bukan milik pengguna ini");
        }
        return seksi;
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

    private static void validateNama(String nama) throws ValidationException {
        if (nama == null || nama.trim().isEmpty()) {
            throw new ValidationException("Nama seksi tidak boleh kosong");
        }
    }

    private static String trimNullable(String value) {
        return value == null ? null : value.trim();
    }
}
