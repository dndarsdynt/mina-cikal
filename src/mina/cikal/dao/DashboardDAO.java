package mina.cikal.dao;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.util.KoneksiDB;

/**
 * DAO untuk mengambil ringkasan metrik dan daftar siklus pembenihan aktif pada DashboardView.
 */
public class DashboardDAO {

    /**
     * DTO ringkasan statistik KPI pada kartu Dashboard.
     */
    public static class Summary {

        private int totalKolam;
        private int kolamAktif;
        private int jantanTersedia;
        private int betinaTersedia;
        private int pasanganSejenisSiap;
        private int pembenihanAktif;
        private long hasilSortirBulanIni;
        private final List<ActiveCycle> activeCycles = new ArrayList<>();

        public int getTotalKolam() {
            return totalKolam;
        }

        public int getKolamAktif() {
            return kolamAktif;
        }

        public int getJantanTersedia() {
            return jantanTersedia;
        }

        public int getBetinaTersedia() {
            return betinaTersedia;
        }

        public int getTotalIndukanTersedia() {
            return jantanTersedia + betinaTersedia;
        }

        public int getPasanganSejenisSiap() {
            return pasanganSejenisSiap;
        }

        public int getPembenihanAktif() {
            return pembenihanAktif;
        }

        public long getHasilSortirBulanIni() {
            return hasilSortirBulanIni;
        }

        public List<ActiveCycle> getActiveCycles() {
            return activeCycles;
        }
    }

    /**
     * DTO baris siklus pembenihan berstatus Berjalan beserta aktivitas terakhirnya.
     */
    public static class ActiveCycle {

        private int idPembenihan;
        private String kodePembenihan;
        private String kodeKolam;
        private String namaKolam;
        private String kodeJantan;
        private String strainJantan;
        private String kodeBetina;
        private String strainBetina;
        private Date tanggalMulai;
        private String jenisAktivitasTerakhir;
        private String jenisPakanTerakhir;
        private String statusPembenihan;

        public int getIdPembenihan() {
            return idPembenihan;
        }

        public String getKodePembenihan() {
            return kodePembenihan;
        }

        public String getKolamDisplay() {
            return kodeKolam + " - " + namaKolam;
        }

        public String getJantanDisplay() {
            return kodeJantan + " (" + strainJantan + ")";
        }

        public String getBetinaDisplay() {
            return kodeBetina + " (" + strainBetina + ")";
        }

        public Date getTanggalMulai() {
            return tanggalMulai;
        }

        public String getAktivitasTerakhirDisplay() {
            if (jenisAktivitasTerakhir == null || jenisAktivitasTerakhir.isBlank()) {
                return "Belum ada aktivitas";
            }
            if ("Pemberian Pakan".equals(jenisAktivitasTerakhir)
                    && jenisPakanTerakhir != null && !jenisPakanTerakhir.isBlank()) {
                return jenisAktivitasTerakhir + " (" + jenisPakanTerakhir + ")";
            }
            return jenisAktivitasTerakhir;
        }

        public String getStatusPembenihan() {
            return statusPembenihan;
        }
    }

    /**
     * Memperbarui status indukan istirahat (AB-12) dan memuat seluruh ringkasan Dashboard dalam satu koneksi.
     */
    public Summary loadSummary() throws SQLException {
        Summary summary = new Summary();
        try (Connection conn = KoneksiDB.getConnection()) {
            try (CallableStatement cs = conn.prepareCall("{CALL sp_perbarui_status_istirahat()}")) {
                cs.execute();
            }

            summary.totalKolam = querySingleInt(conn, "SELECT COUNT(*) FROM kolam");
            summary.kolamAktif = querySingleInt(conn,
                    "SELECT COUNT(DISTINCT id_kolam) FROM pembenihan WHERE status_pembenihan = 'Berjalan'");
            summary.pembenihanAktif = querySingleInt(conn,
                    "SELECT COUNT(*) FROM pembenihan WHERE status_pembenihan = 'Berjalan'");

            String sqlIndukan = "SELECT strain, jenis_kelamin, COUNT(*) AS jml "
                    + "FROM indukan WHERE status_indukan = 'Tersedia' GROUP BY strain, jenis_kelamin";
            int jMut = 0, bMut = 0, jMas = 0, bMas = 0;
            try (PreparedStatement ps = conn.prepareStatement(sqlIndukan);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String strain = rs.getString("strain");
                    String jk = rs.getString("jenis_kelamin");
                    int jml = rs.getInt("jml");
                    if ("Jantan".equalsIgnoreCase(jk)) {
                        summary.jantanTersedia += jml;
                        if ("Mutiara".equalsIgnoreCase(strain)) {
                            jMut += jml;
                        } else if ("Masamo".equalsIgnoreCase(strain)) {
                            jMas += jml;
                        }
                    } else if ("Betina".equalsIgnoreCase(jk)) {
                        summary.betinaTersedia += jml;
                        if ("Mutiara".equalsIgnoreCase(strain)) {
                            bMut += jml;
                        } else if ("Masamo".equalsIgnoreCase(strain)) {
                            bMas += jml;
                        }
                    }
                }
            }
            summary.pasanganSejenisSiap = Math.min(jMut, bMut) + Math.min(jMas, bMas);

            String sqlSortir = "SELECT COALESCE(SUM(jumlah_benih), 0) "
                    + "FROM hasil_sortir "
                    + "WHERE MONTH(tanggal_sortir) = MONTH(CURDATE()) "
                    + "AND YEAR(tanggal_sortir) = YEAR(CURDATE())";
            summary.hasilSortirBulanIni = querySingleLong(conn, sqlSortir);

            String sqlActive = "SELECT p.id_pembenihan, p.kode_pembenihan, "
                    + "k.kode_kolam, k.nama_kolam, "
                    + "ij.kode_indukan AS kode_jantan, ij.strain AS strain_jantan, "
                    + "ib.kode_indukan AS kode_betina, ib.strain AS strain_betina, "
                    + "p.tanggal_mulai, p.status_pembenihan, "
                    + "(SELECT a.jenis_aktivitas FROM aktivitas_pembenihan a "
                    + "  WHERE a.id_pembenihan = p.id_pembenihan "
                    + "  ORDER BY a.tanggal_aktivitas DESC, a.id_aktivitas DESC LIMIT 1) AS jenis_aktivitas_terakhir, "
                    + "(SELECT a.jenis_pakan FROM aktivitas_pembenihan a "
                    + "  WHERE a.id_pembenihan = p.id_pembenihan "
                    + "  ORDER BY a.tanggal_aktivitas DESC, a.id_aktivitas DESC LIMIT 1) AS jenis_pakan_terakhir "
                    + "FROM pembenihan p "
                    + "JOIN kolam k ON k.id_kolam = p.id_kolam "
                    + "JOIN indukan ij ON ij.id_indukan = p.id_indukan_jantan "
                    + "JOIN indukan ib ON ib.id_indukan = p.id_indukan_betina "
                    + "WHERE p.status_pembenihan = 'Berjalan' "
                    + "ORDER BY p.tanggal_mulai DESC, p.id_pembenihan DESC";
            try (PreparedStatement ps = conn.prepareStatement(sqlActive);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ActiveCycle row = new ActiveCycle();
                    row.idPembenihan = rs.getInt("id_pembenihan");
                    row.kodePembenihan = rs.getString("kode_pembenihan");
                    row.kodeKolam = rs.getString("kode_kolam");
                    row.namaKolam = rs.getString("nama_kolam");
                    row.kodeJantan = rs.getString("kode_jantan");
                    row.strainJantan = rs.getString("strain_jantan");
                    row.kodeBetina = rs.getString("kode_betina");
                    row.strainBetina = rs.getString("strain_betina");
                    row.tanggalMulai = rs.getDate("tanggal_mulai");
                    row.jenisAktivitasTerakhir = rs.getString("jenis_aktivitas_terakhir");
                    row.jenisPakanTerakhir = rs.getString("jenis_pakan_terakhir");
                    row.statusPembenihan = rs.getString("status_pembenihan");
                    summary.activeCycles.add(row);
                }
            }
        }
        return summary;
    }

    private int querySingleInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private long querySingleLong(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}
