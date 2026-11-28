package mina.cikal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.model.BakSortir;
import mina.cikal.model.HasilSortir;
import mina.cikal.util.KoneksiDB;

/**
 * Kelas akses data (DAO) untuk tabel bak_sortir dan hasil_sortir (KF-12, AB-09, KNF-07).
 */
public class HasilSortirDAO {

    /**
     * Mengambil daftar referensi bak sortir 1 sampai 10 (tabel bak_sortir).
     */
    public List<BakSortir> findAllBakSortir() throws SQLException {
        List<BakSortir> list = new ArrayList<>();
        String sql = "SELECT id_bak, nomor_bak, ukuran_min_cm, ukuran_max_cm, diameter_lubang_mm "
                + "FROM bak_sortir ORDER BY nomor_bak ASC";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new BakSortir(
                        rs.getInt("id_bak"),
                        rs.getInt("nomor_bak"),
                        rs.getInt("ukuran_min_cm"),
                        rs.getInt("ukuran_max_cm"),
                        rs.getBigDecimal("diameter_lubang_mm")
                ));
            }
        }
        return list;
    }

    /**
     * Mengambil daftar hasil sortir per bak untuk satu siklus pembenihan tertentu.
     */
    public List<HasilSortir> findByPembenihan(int idPembenihan) throws SQLException {
        List<HasilSortir> list = new ArrayList<>();
        String sql = "SELECT h.id_hasil, h.id_pembenihan, h.id_bak, h.tanggal_sortir, h.jumlah_benih, "
                + "b.nomor_bak, b.ukuran_min_cm, b.ukuran_max_cm, b.diameter_lubang_mm "
                + "FROM hasil_sortir h "
                + "JOIN bak_sortir b ON b.id_bak = h.id_bak "
                + "WHERE h.id_pembenihan = ? "
                + "ORDER BY b.nomor_bak ASC";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembenihan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HasilSortir hs = new HasilSortir();
                    hs.setIdHasil(rs.getInt("id_hasil"));
                    hs.setIdPembenihan(rs.getInt("id_pembenihan"));
                    hs.setIdBak(rs.getInt("id_bak"));
                    hs.setTanggalSortir(rs.getDate("tanggal_sortir"));
                    hs.setJumlahBenih(rs.getInt("jumlah_benih"));
                    hs.setNomorBak(rs.getInt("nomor_bak"));
                    hs.setUkuranMinCm(rs.getInt("ukuran_min_cm"));
                    hs.setUkuranMaxCm(rs.getInt("ukuran_max_cm"));
                    hs.setDiameterLubangMm(rs.getBigDecimal("diameter_lubang_mm"));
                    list.add(hs);
                }
            }
        }
        return list;
    }

    /**
     * Menghitung total benih hasil sortir siklus terpilih menggunakan SUM di basis data (KF-12).
     */
    public long hitungTotalBenih(int idPembenihan) throws SQLException {
        String sql = "SELECT COALESCE(SUM(jumlah_benih), 0) AS total FROM hasil_sortir WHERE id_pembenihan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembenihan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("total") : 0L;
            }
        }
    }

    public void insert(HasilSortir hs) throws SQLException {
        String sql = "INSERT INTO hasil_sortir (id_pembenihan, id_bak, tanggal_sortir, jumlah_benih) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, hs.getIdPembenihan());
                ps.setInt(2, hs.getIdBak());
                ps.setDate(3, hs.getTanggalSortir());
                ps.setInt(4, hs.getJumlahBenih());
                ps.executeUpdate();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void update(HasilSortir hs) throws SQLException {
        String sql = "UPDATE hasil_sortir SET id_bak = ?, tanggal_sortir = ?, jumlah_benih = ? WHERE id_hasil = ?";
        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, hs.getIdBak());
                ps.setDate(2, hs.getTanggalSortir());
                ps.setInt(3, hs.getJumlahBenih());
                ps.setInt(4, hs.getIdHasil());
                ps.executeUpdate();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void delete(int idHasil) throws SQLException {
        String sql = "DELETE FROM hasil_sortir WHERE id_hasil = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idHasil);
            ps.executeUpdate();
        }
    }

    public static String formatError(SQLException ex) {
        int code = ex.getErrorCode();
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (code == 1062 || msg.contains("uq_hasil_pembenihan_bak") || msg.contains("Duplicate entry")) {
            return "Hasil sortir untuk bak ini pada siklus tersebut sudah tercatat (AB-09). Pilih baris pada tabel lalu klik Ubah.";
        }
        return KoneksiDB.formatError(ex);
    }
}
