package org.delcom.ifs25033springbootkepanitiaan.domain.entity;

/**
 * Entity yang merepresentasikan seksi dalam sebuah acara.
 */
public class Seksi {
    private final int id;
    private final int acaraId;
    private String nama;
    private String ketua;
    private String deskripsi;

    public Seksi(int id, int acaraId, String nama, String ketua, String deskripsi) {
        this.id = id;
        this.acaraId = acaraId;
        this.nama = nama;
        this.ketua = ketua == null ? "" : ketua;
        this.deskripsi = deskripsi == null ? "" : deskripsi;
    }

    public int getId() {
        return id;
    }

    public int getAcaraId() {
        return acaraId;
    }

    public String getNama() {
        return nama;
    }

    public String getKetua() {
        return ketua;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void changeNama(String nama) {
        this.nama = nama;
    }

    public void changeKetua(String ketua) {
        this.ketua = ketua == null ? "" : ketua;
    }

    public void changeDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi == null ? "" : deskripsi;
    }
}
