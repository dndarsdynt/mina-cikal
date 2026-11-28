package mina.cikal.model;

import java.sql.Date;

/**
 * Model entitas aktivitas harian pembenihan (tabel aktivitas_pembenihan).
 */
public class AktivitasPembenihan {

    private int idAktivitas;
    private int idPembenihan;
    private Date tanggalAktivitas;
    private String jenisAktivitas; // "Pemijahan", "Penetasan", "Puasa", "Pemberian Pakan", "Penambahan Air"
    private String jenisPakan;     // Nullable kecuali jenisAktivitas = "Pemberian Pakan"
    private String keterangan;

    public AktivitasPembenihan() {
    }

    public AktivitasPembenihan(int idAktivitas, int idPembenihan, Date tanggalAktivitas,
            String jenisAktivitas, String jenisPakan, String keterangan) {
        this.idAktivitas = idAktivitas;
        this.idPembenihan = idPembenihan;
        this.tanggalAktivitas = tanggalAktivitas;
        this.jenisAktivitas = jenisAktivitas;
        this.jenisPakan = jenisPakan;
        this.keterangan = keterangan;
    }

    public int getIdAktivitas() {
        return idAktivitas;
    }

    public void setIdAktivitas(int idAktivitas) {
        this.idAktivitas = idAktivitas;
    }

    public int getIdPembenihan() {
        return idPembenihan;
    }

    public void setIdPembenihan(int idPembenihan) {
        this.idPembenihan = idPembenihan;
    }

    public Date getTanggalAktivitas() {
        return tanggalAktivitas;
    }

    public void setTanggalAktivitas(Date tanggalAktivitas) {
        this.tanggalAktivitas = tanggalAktivitas;
    }

    public String getJenisAktivitas() {
        return jenisAktivitas;
    }

    public void setJenisAktivitas(String jenisAktivitas) {
        this.jenisAktivitas = jenisAktivitas;
    }

    public String getJenisPakan() {
        return jenisPakan;
    }

    public void setJenisPakan(String jenisPakan) {
        this.jenisPakan = jenisPakan;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }
}
