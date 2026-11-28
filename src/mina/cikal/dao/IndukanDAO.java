package mina.cikal.dao;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.model.Indukan;
import mina.cikal.util.KoneksiDB;
import mina.cikal.util.UserSession;

/**
 * Kelas akses data (DAO) untuk tabel indukan (KF-06, KF-07, AB-06, AB-12, KNF-07).
 */
public class IndukanDAO {

    /**
     * Memanggil prosedur sp_perbarui_status_istirahat() sebelum memuat data indukan
     * agar indukan yang telah melewati masa istirahat 1 bulan kembali berstatus Tersedia (AB-12).
     */
    public void perbaruiStatusIstirahat() throws SQLException {
        try (Connection conn = KoneksiDB.getConnection();
             CallableStatement cs = conn.prepareCall("{CALL sp_perbarui_status_istirahat()}")) {
            cs.execute();
        }
    }

    /**
     * Membangkitkan kode indukan otomatis: J001, J002... untuk Jantan; B001, B002... untuk Betina (AB-06).
     */
    public String generateNextKode(String jenisKelamin) throws SQLException {
        String prefix = "Betina".equalsIgnoreCase(jenisKelamin) ? "B" : "J";
        String sql = "SELECT kode_indukan FROM indukan WHERE kode_indukan LIKE ?";
        int maxNumber = 0;

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String kode = rs.getString("kode_indukan");
                    if (kode != null && kode.length() > 1) {
                        String digits = kode.substring(1).trim();
                        try {
                            int num = Integer.parseInt(digits);
                            if (num > maxNumber) {
                                maxNumber = num;
                            }
                        } catch (NumberFormatException ignored) {
                            // Abaikan kode non-standar
                        }
                    }
                }
            }
        }
        return String.format("%s%03d", prefix, maxNumber + 1);
    }

    /**
     * Mengambil daftar indukan dengan filter jenis kelamin/status serta kata kunci pencarian (KF-06).
     */
    public List<Indukan> findAll(String filter, String keyword) throws SQLException {
        perbaruiStatusIstirahat();

        List<Indukan> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT id_indukan, kode_indukan, jenis_kelamin, strain, berat_gram, status_indukan "
                + "FROM indukan WHERE 1=1");
        List<String> params = new ArrayList<>();

        if (filter != null && !"Semua".equalsIgnoreCase(filter)) {
            if ("Jantan".equalsIgnoreCase(filter) || "Betina".equalsIgnoreCase(filter)) {
                sql.append(" AND jenis_kelamin = ?");
                params.add(filter);
            } else {
                sql.append(" AND status_indukan = ?");
                params.add(filter);
            }
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (kode_indukan LIKE ? OR strain LIKE ? OR jenis_kelamin LIKE ? OR status_indukan LIKE ?)");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        sql.append(" ORDER BY kode_indukan ASC");

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Indukan(
                            rs.getInt("id_indukan"),
                            rs.getString("kode_indukan"),
                            rs.getString("jenis_kelamin"),
                            rs.getString("strain"),
                            rs.getBigDecimal("berat_gram"),
                            rs.getString("status_indukan")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Menambahkan data indukan baru (khusus Pemilik, KF-07 / KNF-02).
     */
    public void insert(Indukan indukan) throws SQLException {
        UserSession.requirePemilik();
        String sql = "INSERT INTO indukan (kode_indukan, jenis_kelamin, strain, berat_gram, status_indukan) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, indukan.getKodeIndukan().trim().toUpperCase());
            ps.setString(2, indukan.getJenisKelamin());
            ps.setString(3, indukan.getStrain());
            ps.setBigDecimal(4, indukan.getBeratGram());
            ps.setString(5, indukan.getStatusIndukan());
            ps.executeUpdate();
        }
    }

    /**
     * Memperbarui data indukan (khusus Pemilik, KF-07 / KNF-02).
     */
    public void update(Indukan indukan) throws SQLException {
        UserSession.requirePemilik();
        String sql = "UPDATE indukan SET kode_indukan = ?, jenis_kelamin = ?, strain = ?, "
                + "berat_gram = ?, status_indukan = ? WHERE id_indukan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, indukan.getKodeIndukan().trim().toUpperCase());
            ps.setString(2, indukan.getJenisKelamin());
            ps.setString(3, indukan.getStrain());
            ps.setBigDecimal(4, indukan.getBeratGram());
            ps.setString(5, indukan.getStatusIndukan());
            ps.setInt(6, indukan.getIdIndukan());
            ps.executeUpdate();
        }
    }

    /**
     * Menghapus data indukan (khusus Pemilik; ditolak bila sudah dipakai siklus pembenihan).
     */
    public void delete(int idIndukan) throws SQLException {
        UserSession.requirePemilik();
        String sql = "DELETE FROM indukan WHERE id_indukan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idIndukan);
            ps.executeUpdate();
        }
    }

    /**
     * Menerjemahkan kesalahan SQL indukan menjadi pesan Bahasa Indonesia (KNF-05).
     */
    public static String formatError(SQLException ex) {
        int code = ex.getErrorCode();
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (code == 1062 || msg.contains("uq_indukan_kode") || msg.contains("Duplicate entry")) {
            return "Kode indukan sudah terdaftar. Muat ulang formulir untuk memperoleh kode terbaru.";
        }
        if (code == 1451 || (ex instanceof SQLIntegrityConstraintViolationException && msg.contains("FOREIGN KEY"))) {
            return "Data indukan tidak dapat dihapus karena sudah digunakan pada siklus pembenihan.";
        }
        if (msg.contains("chk_indukan_berat")) {
            return "Berat indukan harus lebih dari 0 gram.";
        }
        if (msg.contains("chk_indukan_kode")) {
            return "Awalan kode indukan harus sesuai jenis kelamin (J untuk Jantan, B untuk Betina).";
        }
        return KoneksiDB.formatError(ex);
    }
}
