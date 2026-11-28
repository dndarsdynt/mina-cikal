package mina.cikal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.model.Kolam;
import mina.cikal.util.KoneksiDB;
import mina.cikal.util.UserSession;

/**
 * Kelas akses data (DAO) untuk tabel kolam (KF-04, KF-05, KNF-07).
 */
public class KolamDAO {

    /**
     * Mengambil daftar kolam dengan filter pencarian opsional (boleh diakses Pemilik & Petugas).
     */
    public List<Kolam> findAll(String keyword) throws SQLException {
        List<Kolam> list = new ArrayList<>();
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        String sql = hasKeyword
                ? "SELECT id_kolam, kode_kolam, nama_kolam, keterangan FROM kolam "
                  + "WHERE kode_kolam LIKE ? OR nama_kolam LIKE ? OR COALESCE(keterangan, '') LIKE ? "
                  + "ORDER BY kode_kolam ASC"
                : "SELECT id_kolam, kode_kolam, nama_kolam, keterangan FROM kolam ORDER BY kode_kolam ASC";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Kolam(
                            rs.getInt("id_kolam"),
                            rs.getString("kode_kolam"),
                            rs.getString("nama_kolam"),
                            rs.getString("keterangan")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Menambahkan kolam baru (khusus Pemilik, KF-05 / KNF-02).
     */
    public void insert(Kolam kolam) throws SQLException {
        UserSession.requirePemilik();
        String sql = "INSERT INTO kolam (kode_kolam, nama_kolam, keterangan) VALUES (?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kolam.getKodeKolam().trim().toUpperCase());
            ps.setString(2, kolam.getNamaKolam().trim());
            String ket = kolam.getKeterangan() != null ? kolam.getKeterangan().trim() : "";
            ps.setString(3, ket.isEmpty() ? null : ket);
            ps.executeUpdate();
        }
    }

    /**
     * Mengubah data kolam berdasarkan id_kolam (khusus Pemilik, KF-05 / KNF-02).
     */
    public void update(Kolam kolam) throws SQLException {
        UserSession.requirePemilik();
        String sql = "UPDATE kolam SET kode_kolam = ?, nama_kolam = ?, keterangan = ? WHERE id_kolam = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kolam.getKodeKolam().trim().toUpperCase());
            ps.setString(2, kolam.getNamaKolam().trim());
            String ket = kolam.getKeterangan() != null ? kolam.getKeterangan().trim() : "";
            ps.setString(3, ket.isEmpty() ? null : ket);
            ps.setInt(4, kolam.getIdKolam());
            ps.executeUpdate();
        }
    }

    /**
     * Menghapus data kolam (khusus Pemilik; ditolak oleh FK RESTRICT bila sudah dipakai pembenihan).
     */
    public void delete(int idKolam) throws SQLException {
        UserSession.requirePemilik();
        String sql = "DELETE FROM kolam WHERE id_kolam = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKolam);
            ps.executeUpdate();
        }
    }

    /**
     * Menerjemahkan kesalahan SQL kolam menjadi pesan Bahasa Indonesia (KNF-05).
     */
    public static String formatError(SQLException ex) {
        int code = ex.getErrorCode();
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (code == 1062 || msg.contains("uq_kolam_kode") || msg.contains("Duplicate entry")) {
            return "Kode kolam sudah terdaftar. Gunakan kode kolam yang berbeda.";
        }
        if (code == 1451 || (ex instanceof SQLIntegrityConstraintViolationException && msg.contains("FOREIGN KEY"))) {
            return "Data kolam tidak dapat dihapus karena sudah digunakan pada siklus pembenihan.";
        }
        return KoneksiDB.formatError(ex);
    }
}
