package mina.cikal.model;

import java.math.BigDecimal;

/**
 * Model data acuan bak sortir 1 sampai 10 (tabel bak_sortir).
 */
public class BakSortir {

    private int idBak;
    private int nomorBak;
    private int ukuranMinCm;
    private int ukuranMaxCm;
    private BigDecimal diameterLubangMm;

    public BakSortir() {
    }

    public BakSortir(int idBak, int nomorBak, int ukuranMinCm, int ukuranMaxCm, BigDecimal diameterLubangMm) {
        this.idBak = idBak;
        this.nomorBak = nomorBak;
        this.ukuranMinCm = ukuranMinCm;
        this.ukuranMaxCm = ukuranMaxCm;
        this.diameterLubangMm = diameterLubangMm;
    }

    public int getIdBak() {
        return idBak;
    }

    public void setIdBak(int idBak) {
        this.idBak = idBak;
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

    public String formatInfo() {
        String diam = diameterLubangMm != null ? diameterLubangMm.stripTrailingZeros().toPlainString() : "-";
        return "Info: ukuran " + ukuranMinCm + "-" + ukuranMaxCm + " cm  |  lubang " + diam + " mm (dari tabel bak_sortir)";
    }

    @Override
    public String toString() {
        return "Bak " + nomorBak + " (" + ukuranMinCm + "-" + ukuranMaxCm + " cm)";
    }
}
