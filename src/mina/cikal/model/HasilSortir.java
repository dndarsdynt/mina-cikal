package mina.cikal.model;

import java.math.BigDecimal;
import java.sql.Date;

/**
 * Model entitas hasil sortir benih per siklus dan per bak (tabel hasil_sortir).
 */
public class HasilSortir {

    private int idHasil;
    private int idPembenihan;
    private int idBak;
    private Date tanggalSortir;
    private int jumlahBenih;

    // Properti tampilan hasil JOIN dengan bak_sortir
    private int nomorBak;
    private int ukuranMinCm;
    private int ukuranMaxCm;
    private BigDecimal diameterLubangMm;

    public HasilSortir() {
    }

    public int getIdHasil() {
        return idHasil;
    }

    public void setIdHasil(int idHasil) {
        this.idHasil = idHasil;
    }

    public int getIdPembenihan() {
        return idPembenihan;
    }

    public void setIdPembenihan(int idPembenihan) {
        this.idPembenihan = idPembenihan;
    }

    public int getIdBak() {
        return idBak;
    }

    public void setIdBak(int idBak) {
        this.idBak = idBak;
    }

    public Date getTanggalSortir() {
        return tanggalSortir;
    }

    public void setTanggalSortir(Date tanggalSortir) {
        this.tanggalSortir = tanggalSortir;
    }

    public int getJumlahBenih() {
        return jumlahBenih;
    }

    public void setJumlahBenih(int jumlahBenih) {
        this.jumlahBenih = jumlahBenih;
    }

    public int getNomorBak() {
        return nomorBak;
    }

    public void setNomorBak(int nomorBak) {
        this.nomorBak = nomorBak;
    }

    public int getUkuranMinCm() {
        return ukuranMinCm;
    }

    public void setUkuranMinCm(int ukuranMinCm) {
        this.ukuranMinCm = ukuranMinCm;
    }

    public int getUkuranMaxCm() {
        return ukuranMaxCm;
    }

    public void setUkuranMaxCm(int ukuranMaxCm) {
        this.ukuranMaxCm = ukuranMaxCm;
    }

    public BigDecimal getDiameterLubangMm() {
        return diameterLubangMm;
    }

    public void setDiameterLubangMm(BigDecimal diameterLubangMm) {
        this.diameterLubangMm = diameterLubangMm;
    }
}
