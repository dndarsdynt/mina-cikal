package mina.cikal.model;

import java.sql.Timestamp;

/**
 * Model entitas pengguna aplikasi (tabel users).
 * Tidak menyimpan kata sandi asli maupun hash di objek sesi/tampilan (KNF-01).
 */
public class User {

    private int idUser;
    private String username;
    private String namaLengkap;
    private String peran; // "Pemilik" atau "Petugas"
    private boolean statusAktif;
    private Timestamp createdAt;

    public User() {
    }

    public User(int idUser, String username, String namaLengkap, String peran, boolean statusAktif, Timestamp createdAt) {
        this.idUser = idUser;
        this.username = username;
        this.namaLengkap = namaLengkap;
        this.peran = peran;
        this.statusAktif = statusAktif;
        this.createdAt = createdAt;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getPeran() {
        return peran;
    }

    public void setPeran(String peran) {
        this.peran = peran;
    }

    public boolean isStatusAktif() {
        return statusAktif;
    }

    public void setStatusAktif(boolean statusAktif) {
        this.statusAktif = statusAktif;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isPemilik() {
        return "Pemilik".equalsIgnoreCase(peran);
    }

    @Override
    public String toString() {
        return namaLengkap + " (" + peran + ")";
    }
}
