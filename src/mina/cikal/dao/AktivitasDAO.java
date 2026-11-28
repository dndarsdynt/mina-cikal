package mina.cikal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.model.AktivitasPembenihan;
import mina.cikal.util.KoneksiDB;

/**
 * Kelas akses data (DAO) untuk tabel aktivitas_pembenihan (KF-09, KF-10, KF-11, AB-07, AB-08, AB-12).
 */
public class AktivitasDAO {

    /**
     * Mengambil riwayat aktivitas siklus tertentu, diurutkan menurut tanggal (AB-07).
     */
    public List<AktivitasPembenihan> findByPembenihan(int idPembenihan) throws SQLException {
        List<AktivitasPembenihan> list = new ArrayList<>();
        String sql = "SELECT id_aktivitas, id_pembenihan, tanggal_aktivitas, jenis_aktivitas, jenis_pakan, keterangan "
                + "FROM aktivitas_pembenihan WHERE id_pembenihan = ? "
                + "ORDER BY tanggal_aktivitas ASC, id_aktivitas ASC";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembenihan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AktivitasPembenihan(
                            rs.getInt("id_aktivitas"),
                            rs.getInt("id_pembenihan"),
                            rs.getDate("tanggal_aktivitas"),
                            rs.getString("jenis_aktivitas"),
                            rs.getString("jenis_pakan"),
                            rs.getString("keterangan")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Menyimpan aktivitas harian pembenihan dalam transaksi JDBC (commit/rollback).
     * Trigger trg_aktivitas_ai otomatis mengubah status indukan menjadi Istirahat saat Pemijahan dicatat.
     */
    public void insert(AktivitasPembenihan a) throws SQLException {
        String sql = "INSERT INTO aktivitas_pembenihan "
                + "(id_pembenihan, tanggal_aktivitas, jenis_aktivitas, jenis_pakan, keterangan) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, a.getIdPembenihan());
                ps.setDate(2, a.getTanggalAktivitas());
                ps.setString(3, a.getJenisAktivitas());
                String pakan = "Pemberian Pakan".equals(a.getJenisAktivitas()) ? a.getJenisPakan() : null;
                if (pakan != null && !pakan.isBlank()) {
                    ps.setString(4, pakan);
                } else {
                    ps.setNull(4, Types.VARCHAR);
                }
                String ket = a.getKeterangan() != null ? a.getKeterangan().trim() : "";
                if (ket.isEmpty()) {
                    ps.setNull(5, Types.VARCHAR);
                } else {
                    ps.setString(5, ket);
                }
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

    /**
     * Memperbarui aktivitas pembenihan dalam transaksi JDBC (commit/rollback).
     */
    public void update(AktivitasPembenihan a) throws SQLException {
        String sql = "UPDATE aktivitas_pembenihan SET tanggal_aktivitas = ?, jenis_aktivitas = ?, "
                + "jenis_pakan = ?, keterangan = ? WHERE id_aktivitas = ?";
        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setDate(1, a.getTanggalAktivitas());
                    ps.setString(2, a.getJenisAktivitas());
                    String pakan = "Pemberian Pakan".equals(a.getJenisAktivitas()) ? a.getJenisPakan() : null;
                    if (pakan != null && !pakan.isBlank()) {
                        ps.setString(3, pakan);
                    } else {
                        ps.setNull(3, Types.VARCHAR);
                    }
                    String ket = a.getKeterangan() != null ? a.getKeterangan().trim() : "";
                    if (ket.isEmpty()) {
                        ps.setNull(4, Types.VARCHAR);
                    } else {
                        ps.setString(4, ket);
                    }
                    ps.setInt(5, a.getIdAktivitas());
                    ps.executeUpdate();
                }

                // Jika jenis aktivitas diubah menjadi Pemijahan, pastikan kedua indukan masuk status Istirahat (AB-12)
                if ("Pemijahan".equals(a.getJenisAktivitas())) {
                    String restSql = "UPDATE indukan SET status_indukan = 'Istirahat' "
                            + "WHERE id_indukan IN ("
                            + "SELECT id_indukan_jantan FROM pembenihan WHERE id_pembenihan = ? "
                            + "UNION ALL "
                            + "SELECT id_indukan_betina FROM pembenihan WHERE id_pembenihan = ?)";
                    try (PreparedStatement psRest = conn.prepareStatement(restSql)) {
                        psRest.setInt(1, a.getIdPembenihan());
                        psRest.setInt(2, a.getIdPembenihan());
                        psRest.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void delete(int idAktivitas) throws SQLException {
        String sql = "DELETE FROM aktivitas_pembenihan WHERE id_aktivitas = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAktivitas);
            ps.executeUpdate();
        }
    }

    public static String formatError(SQLException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (msg.contains("chk_aktivitas_pakan")) {
            return "Jenis pakan wajib dipilih untuk Pemberian Pakan dan dikosongkan untuk aktivitas lainnya.";
        }
        return KoneksiDB.formatError(ex);
    }
}
