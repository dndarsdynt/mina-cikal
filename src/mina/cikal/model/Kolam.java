package mina.cikal.model;

/**
 * Model entitas kolam pembenihan (tabel kolam).
 */
public class Kolam {

    private int idKolam;
    private String kodeKolam;
    private String namaKolam;
    private String keterangan;

    public Kolam() {
    }

    public Kolam(int idKolam, String kodeKolam, String namaKolam, String keterangan) {
        this.idKolam = idKolam;
        this.kodeKolam = kodeKolam;
        this.namaKolam = namaKolam;
        this.keterangan = keterangan;
    }

    public int getIdKolam() {
        return idKolam;
    }

    public void setIdKolam(int idKolam) {
        this.idKolam = idKolam;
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

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    @Override
    public String toString() {
        return kodeKolam + " - " + namaKolam;
    }
}
