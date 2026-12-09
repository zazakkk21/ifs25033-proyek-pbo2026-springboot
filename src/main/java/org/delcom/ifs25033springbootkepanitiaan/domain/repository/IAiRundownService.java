package org.delcom.ifs25033springbootkepanitiaan.domain.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;

import java.util.List;

/**
 * Port layanan AI untuk membuat rancangan rundown dan persiapan.
 */
public interface IAiRundownService {
    List<AiGeneratedItem> generate(String namaAcara, String deskripsi, String instruksi) throws DomainException;
}
