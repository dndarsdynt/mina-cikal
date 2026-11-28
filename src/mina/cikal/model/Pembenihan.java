package mina.cikal.model;

import java.sql.Date;

/**
 * Model entitas siklus pembenihan (tabel pembenihan).
 */
public class Pembenihan {

    private int idPembenihan;
    private String kodePembenihan;
    private int idKolam;
    private int idIndukanJantan;
    private int idIndukanBetina;
    private int idUser;
    private Date tanggalMulai;
    private Date tanggalSelesai;
    private Integer perkiraanJumlahTelur;
    private String statusPembenihan; // "Berjalan", "Selesai", "Dibatalkan"
    private String catatan;

    // Properti tampilan hasil JOIN
    private String kodeKolam;
    private String namaKolam;
    private String kodeJantan;
    private String strainJantan;
    private String kodeBetina;
    private String strainBetina;
    private String namaPencatat;

    public Pembenihan() {
    }

    public int getIdPembenihan() {
        return idPembenihan;
    }

    public void setIdPembenihan(int idPembenihan) {
        this.idPembenihan = idPembenihan;
    }

    public String getKodePembenihan() {
        return kodePembenihan;
    }

    public void setKodePembenihan(String kodePembenihan) {
        this.kodePembenihan = kodePembenihan;
    }

    public int getIdKolam() {
        return idKolam;
    }

    public void setIdKolam(int idKolam) {
        this.idKolam = idKolam;
    }

    public int getIdIndukanJantan() {
        return idIndukanJantan;
    }

    public void setIdIndukanJantan(int idIndukanJantan) {
        this.idIndukanJantan = idIndukanJantan;
    }

    public int getIdIndukanBetina() {
        return idIndukanBetina;
    }

    public void setIdIndukanBetina(int idIndukanBetina) {
        this.idIndukanBetina = idIndukanBetina;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public Date getTanggalMulai() {
        return tanggalMulai;
    }

    public void setTanggalMulai(Date tanggalMulai) {
        this.tanggalMulai = tanggalMulai;
    }

    public Date getTanggalSelesai() {
        return tanggalSelesai;
    }

    public void setTanggalSelesai(Date tanggalSelesai) {
        this.tanggalSelesai = tanggalSelesai;
    }

    public Integer getPerkiraanJumlahTelur() {
        return perkiraanJumlahTelur;
    }

    public void setPerkiraanJumlahTelur(Integer perkiraanJumlahTelur) {
        this.perkiraanJumlahTelur = perkiraanJumlahTelur;
    }

    public String getStatusPembenihan() {
        return statusPembenihan;
    }

    public void setStatusPembenihan(String statusPembenihan) {
        this.statusPembenihan = statusPembenihan;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
    }

    public String getKodeKolam() {
        return kodeKolam;
    }

    public void setKodeKolam(String kodeKolam) {
        this.kodeKolam = kodeKolam;
    }

    public String getNamaKolam() {
        return namaKolam;
    }

    public void setNamaKolam(String namaKolam) {
        this.namaKolam = namaKolam;
    }

    public String getKodeJantan() {
        return kodeJantan;
    }

    public void setKodeJantan(String kodeJantan) {
        this.kodeJantan = kodeJantan;
    }

    public String getStrainJantan() {
        return strainJantan;
    }

    public void setStrainJantan(String strainJantan) {
        this.strainJantan = strainJantan;
    }

    public String getKodeBetina() {
        return kodeBetina;
    }

    public void setKodeBetina(String kodeBetina) {
        this.kodeBetina = kodeBetina;
    }

    public String getStrainBetina() {
        return strainBetina;
    }

    public void setStrainBetina(String strainBetina) {
        this.strainBetina = strainBetina;
    }

    public String getNamaPencatat() {
        return namaPencatat;
    }

    public void setNamaPencatat(String namaPencatat) {
        this.namaPencatat = namaPencatat;
    }

    @Override
    public String toString() {
        if (kodeKolam != null) {
            return kodePembenihan + " (" + kodeKolam + " - " + statusPembenihan + ")";
        }
        return kodePembenihan;
    }
}
