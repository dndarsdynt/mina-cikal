package mina.cikal.model;

import java.math.BigDecimal;

/**
 * Model entitas indukan lele jantan dan betina (tabel indukan).
 */
public class Indukan {

    private int idIndukan;
    private String kodeIndukan;
    private String jenisKelamin; // "Jantan" atau "Betina"
    private String strain;       // "Mutiara" atau "Masamo"
    private BigDecimal beratGram;
    private String statusIndukan; // "Tersedia", "Digunakan", "Istirahat", "Tidak Aktif"

    public Indukan() {
    }

    public Indukan(int idIndukan, String kodeIndukan, String jenisKelamin, String strain, BigDecimal beratGram, String statusIndukan) {
        this.idIndukan = idIndukan;
        this.kodeIndukan = kodeIndukan;
        this.jenisKelamin = jenisKelamin;
        this.strain = strain;
        this.beratGram = beratGram;
        this.statusIndukan = statusIndukan;
    }

    public int getIdIndukan() {
        return idIndukan;
    }

    public void setIdIndukan(int idIndukan) {
        this.idIndukan = idIndukan;
    }

    public String getKodeIndukan() {
        return kodeIndukan;
    }

    public void setKodeIndukan(String kodeIndukan) {
        this.kodeIndukan = kodeIndukan;
    }

    public String getJenisKelamin() {
        return jenisKelamin;
    }

    public void setJenisKelamin(String jenisKelamin) {
        this.jenisKelamin = jenisKelamin;
    }

    public String getStrain() {
        return strain;
    }

    public void setStrain(String strain) {
        this.strain = strain;
    }

    public BigDecimal getBeratGram() {
        return beratGram;
    }

    public void setBeratGram(BigDecimal beratGram) {
        this.beratGram = beratGram;
    }

    public String getStatusIndukan() {
        return statusIndukan;
    }

    public void setStatusIndukan(String statusIndukan) {
        this.statusIndukan = statusIndukan;
    }

    @Override
    public String toString() {
        return kodeIndukan + " - " + strain + " (" + statusIndukan + ")";
    }
}
