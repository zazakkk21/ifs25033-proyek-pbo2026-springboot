package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Entity yang merepresentasikan satu item rundown atau persiapan acara.
 */
public class RundownItem {
    private final int id;
    private final int acaraId;
    private Integer seksiId;
    private KategoriItem kategori;
    private String judul;
    private String deskripsi;
    private LocalTime waktuMulai;
    private LocalTime waktuSelesai;
    private boolean selesai;
    private LocalDateTime selesaiPada;

    public RundownItem(
            int id,
            int acaraId,
            Integer seksiId,
            KategoriItem kategori,
            String judul,
            String deskripsi,
            LocalTime waktuMulai,
            LocalTime waktuSelesai,
            boolean selesai,
            LocalDateTime selesaiPada
    ) {
        this.id = id;
        this.acaraId = acaraId;
        this.seksiId = seksiId;
        this.kategori = kategori;
        this.judul = judul;
        this.deskripsi = deskripsi == null ? "" : deskripsi;
        this.waktuMulai = waktuMulai;
        this.waktuSelesai = waktuSelesai;
        this.selesai = selesai;
        this.selesaiPada = selesaiPada;
    }

    public int getId() {
        return id;
    }

    public int getAcaraId() {
        return acaraId;
    }

    public Integer getSeksiId() {
        return seksiId;
    }

    public void changeSeksiId(Integer seksiId) {
        this.seksiId = seksiId;
    }

    public KategoriItem getKategori() {
        return kategori;
    }

    public String getJudul() {
        return judul;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public LocalTime getWaktuMulai() {
        return waktuMulai;
    }

    public LocalTime getWaktuSelesai() {
        return waktuSelesai;
    }

    public boolean isSelesai() {
        return selesai;
    }

    public LocalDateTime getSelesaiPada() {
        return selesaiPada;
    }

    public Optional<Duration> durasi() {
        if (waktuMulai == null || waktuSelesai == null || waktuSelesai.isBefore(waktuMulai)) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(waktuMulai, waktuSelesai));
    }

    public void changeKategori(KategoriItem kategori) {
        this.kategori = kategori;
    }

    public void changeJudul(String judul) {
        this.judul = judul;
    }

    public void changeDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi == null ? "" : deskripsi;
    }

    public void changeWaktuMulai(LocalTime waktuMulai) {
        this.waktuMulai = waktuMulai;
    }

    public void changeWaktuSelesai(LocalTime waktuSelesai) {
        this.waktuSelesai = waktuSelesai;
    }

    public void changeSelesai(boolean selesai) {
        this.selesai = selesai;
        if (selesai) {
            if (this.selesaiPada == null) {
                this.selesaiPada = LocalDateTime.now();
            }
        } else {
            this.selesaiPada = null;
        }
    }
}
