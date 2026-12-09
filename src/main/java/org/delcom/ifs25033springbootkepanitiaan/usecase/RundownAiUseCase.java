package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAiRundownService;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;

import java.util.List;
import java.util.Optional;

/**
 * Mengatur permintaan rancangan AI dan penyimpanan item yang disetujui.
 */
public class RundownAiUseCase {
    private final IAiRundownService aiService;
    private final IRundownItemRepository itemRepository;
    private final IAcaraRepository acaraRepository;

    public RundownAiUseCase(
            IAiRundownService aiService,
            IRundownItemRepository itemRepository,
            IAcaraRepository acaraRepository
    ) {
        this.aiService = aiService;
        this.itemRepository = itemRepository;
        this.acaraRepository = acaraRepository;
    }

    /** Meminta rancangan AI untuk acara milik pengguna. */
    public List<AiGeneratedItem> generate(int userId, int acaraId, String instruksi)
            throws DomainException {
        Acara acara = requireOwnedAcara(userId, acaraId);
        if (instruksi == null || instruksi.trim().isEmpty()) {
            throw new ValidationException("Instruksi AI tidak boleh kosong");
        }
        return aiService.generate(acara.getNama(), acara.getDeskripsi(), instruksi.trim());
    }

    /** Menyimpan rancangan AI yang telah dipilih pengguna untuk acaranya. */
    public List<RundownItem> saveGenerated(int userId, int acaraId, List<AiGeneratedItem> items)
            throws EntityNotFoundException, ValidationException {
        requireOwnedAcara(userId, acaraId);
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada item untuk disimpan");
        }
        return items.stream()
                .map(item -> itemRepository.save(
                        acaraId,
                        null,
                        item.kategori(),
                        item.judul().trim(),
                        item.deskripsi().trim(),
                        item.waktuMulai(),
                        item.waktuSelesai()
                ))
                .toList();
    }

    private Acara requireOwnedAcara(int userId, int acaraId)
            throws EntityNotFoundException, ValidationException {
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
}
