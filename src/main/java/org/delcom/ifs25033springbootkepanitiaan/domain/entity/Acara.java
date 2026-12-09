package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity yang merepresentasikan acara milik seorang pengguna.
 */
public class Acara {
    private final int id;
    private final int userId;
    private String nama;
    private LocalDate tanggal;
    private String lokasi;
    private String deskripsi;
    private String coverPath;
    private final LocalDateTime createdAt;

    public Acara(
            int id,
            int userId,
            String nama,
            LocalDate tanggal,
            String lokasi,
            String deskripsi,
            String coverPath
    ) {
        this(id, userId, nama, tanggal, lokasi, deskripsi, coverPath, LocalDateTime.now());
    }

    public Acara(
            int id,
            int userId,
            String nama,
            LocalDate tanggal,
            String lokasi,
            String deskripsi,
            String coverPath,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.nama = nama;
        this.tanggal = tanggal;
        this.lokasi = lokasi;
        this.deskripsi = deskripsi == null ? "" : deskripsi;
        this.coverPath = coverPath;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getNama() {
        return nama;
    }

    public LocalDate getTanggal() {
        return tanggal;
    }

    public String getLokasi() {
        return lokasi;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public String getCoverPath() {
        return coverPath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void changeNama(String nama) {
        this.nama = nama;
    }

    public void changeTanggal(LocalDate tanggal) {
        this.tanggal = tanggal;
    }

    public void changeLokasi(String lokasi) {
        this.lokasi = lokasi;
    }

    public void changeDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi == null ? "" : deskripsi;
    }

    public void changeCoverPath(String coverPath) {
        this.coverPath = coverPath;
    }
}
