package mina.cikal.dao;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.model.Indukan;
import mina.cikal.model.Kolam;
import mina.cikal.model.Pembenihan;
import mina.cikal.util.KoneksiDB;

/**
 * Kelas akses data (DAO) untuk tabel pembenihan (KF-08, AB-01 s/d AB-05, AB-11, AB-12, KNF-07).
 * Menggunakan transaksi JDBC eksplisit (commit/rollback) pada operasi tulis.
 */
public class PembenihanDAO {

    private static final DateTimeFormatter KODE_MONTH_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    /**
     * Membangkitkan kode pembenihan otomatis: PB-yyyyMM-nnn berdasarkan tanggal mulai (AB-02).
     */
    public String generateNextKode(LocalDate tanggalMulai) throws SQLException {
        LocalDate ref = tanggalMulai != null ? tanggalMulai : LocalDate.now();
        String prefix = "PB-" + ref.format(KODE_MONTH_FMT) + "-";
        String sql = "SELECT kode_pembenihan FROM pembenihan WHERE kode_pembenihan LIKE ?";
        int maxNum = 0;

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String kode = rs.getString("kode_pembenihan");
                    if (kode != null && kode.length() > prefix.length()) {
                        try {
                            int num = Integer.parseInt(kode.substring(prefix.length()).trim());
                            if (num > maxNum) {
                                maxNum = num;
                            }
                        } catch (NumberFormatException ignored) {
                            // Abaikan kode berformat non-standar
                        }
                    }
                }
            }
        }
        return prefix + String.format("%03d", maxNum + 1);
    }

    /**
     * Mengambil seluruh data siklus pembenihan beserta relasi kolam, indukan jantan/betina, dan pencatat.
     */
    public List<Pembenihan> findAll() throws SQLException {
        List<Pembenihan> list = new ArrayList<>();
        String sql = "SELECT p.id_pembenihan, p.kode_pembenihan, p.id_kolam, p.id_indukan_jantan, "
                + "p.id_indukan_betina, p.id_user, p.tanggal_mulai, p.tanggal_selesai, "
                + "p.perkiraan_jumlah_telur, p.status_pembenihan, p.catatan, "
                + "k.kode_kolam, k.nama_kolam, "
                + "ij.kode_indukan AS kode_jantan, ij.strain AS strain_jantan, "
                + "ib.kode_indukan AS kode_betina, ib.strain AS strain_betina, "
                + "u.nama_lengkap AS nama_pencatat "
                + "FROM pembenihan p "
                + "JOIN kolam k ON k.id_kolam = p.id_kolam "
                + "JOIN indukan ij ON ij.id_indukan = p.id_indukan_jantan "
                + "JOIN indukan ib ON ib.id_indukan = p.id_indukan_betina "
                + "JOIN users u ON u.id_user = p.id_user "
                + "ORDER BY CASE WHEN p.status_pembenihan = 'Berjalan' THEN 0 ELSE 1 END, "
                + "p.tanggal_mulai DESC, p.id_pembenihan DESC";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapPembenihan(rs));
            }
        }
        return list;
    }

    public Pembenihan findById(int idPembenihan) throws SQLException {
        String sql = "SELECT p.id_pembenihan, p.kode_pembenihan, p.id_kolam, p.id_indukan_jantan, "
                + "p.id_indukan_betina, p.id_user, p.tanggal_mulai, p.tanggal_selesai, "
                + "p.perkiraan_jumlah_telur, p.status_pembenihan, p.catatan, "
                + "k.kode_kolam, k.nama_kolam, "
                + "ij.kode_indukan AS kode_jantan, ij.strain AS strain_jantan, "
                + "ib.kode_indukan AS kode_betina, ib.strain AS strain_betina, "
                + "u.nama_lengkap AS nama_pencatat "
                + "FROM pembenihan p "
                + "JOIN kolam k ON k.id_kolam = p.id_kolam "
                + "JOIN indukan ij ON ij.id_indukan = p.id_indukan_jantan "
                + "JOIN indukan ib ON ib.id_indukan = p.id_indukan_betina "
                + "JOIN users u ON u.id_user = p.id_user "
                + "WHERE p.id_pembenihan = ? LIMIT 1";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembenihan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapPembenihan(rs) : null;
            }
        }
    }

    /**
     * Memperbarui status indukan Istirahat -> Tersedia (AB-12) lalu mengambil daftar kolam.
     */
    public List<Kolam> findAllKolam() throws SQLException {
        List<Kolam> list = new ArrayList<>();
        String sql = "SELECT id_kolam, kode_kolam, nama_kolam, keterangan FROM kolam ORDER BY kode_kolam ASC";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Kolam(
                        rs.getInt("id_kolam"),
                        rs.getString("kode_kolam"),
                        rs.getString("nama_kolam"),
                        rs.getString("keterangan")
                ));
            }
        }
        return list;
    }

    /**
     * Memperbarui status istirahat indukan via sp_perbarui_status_istirahat(), lalu mengambil indukan Tersedia.
     */
    public List<Indukan> findIndukanTersedia(String jenisKelamin) throws SQLException {
        List<Indukan> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection()) {
            try (CallableStatement cs = conn.prepareCall("{CALL sp_perbarui_status_istirahat()}")) {
                cs.execute();
            }
            String sql = "SELECT id_indukan, kode_indukan, jenis_kelamin, strain, berat_gram, status_indukan "
                    + "FROM indukan WHERE jenis_kelamin = ? AND status_indukan = 'Tersedia' ORDER BY kode_indukan ASC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, jenisKelamin);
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
        }
        return list;
    }

    public Indukan findIndukanById(int idIndukan) throws SQLException {
        String sql = "SELECT id_indukan, kode_indukan, jenis_kelamin, strain, berat_gram, status_indukan "
                + "FROM indukan WHERE id_indukan = ? LIMIT 1";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idIndukan);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Indukan(
                        rs.getInt("id_indukan"),
                        rs.getString("kode_indukan"),
                        rs.getString("jenis_kelamin"),
                        rs.getString("strain"),
                        rs.getBigDecimal("berat_gram"),
                        rs.getString("status_indukan")
                );
            }
        }
    }

    /**
     * Menyimpan siklus pembenihan baru dalam transaksi JDBC (commit/rollback).
     * Trigger basis data otomatis memvalidasi pasangan (AB-04, AB-05), menegakkan AB-11,
     * dan memperbarui status kedua indukan menjadi Digunakan.
     */
    public int insert(Pembenihan p) throws SQLException {
        String sql = "INSERT INTO pembenihan (kode_pembenihan, id_kolam, id_indukan_jantan, "
                + "id_indukan_betina, id_user, tanggal_mulai, tanggal_selesai, "
                + "perkiraan_jumlah_telur, status_pembenihan, catatan) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try {
                validatePasanganSameStrain(conn, p.getIdIndukanJantan(), p.getIdIndukanBetina());
                try (PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, p.getKodePembenihan());
                    ps.setInt(2, p.getIdKolam());
                    ps.setInt(3, p.getIdIndukanJantan());
                    ps.setInt(4, p.getIdIndukanBetina());
                    ps.setInt(5, p.getIdUser());
                    ps.setDate(6, p.getTanggalMulai());
                    if (p.getTanggalSelesai() != null) {
                        ps.setDate(7, p.getTanggalSelesai());
                    } else {
                        ps.setNull(7, Types.DATE);
                    }
                    if (p.getPerkiraanJumlahTelur() != null) {
                        ps.setInt(8, p.getPerkiraanJumlahTelur());
                    } else {
                        ps.setNull(8, Types.INTEGER);
                    }
                    ps.setString(9, p.getStatusPembenihan());
                    String cat = p.getCatatan() != null ? p.getCatatan().trim() : "";
                    if (cat.isEmpty()) {
                        ps.setNull(10, Types.VARCHAR);
                    } else {
                        ps.setString(10, cat);
                    }
                    ps.executeUpdate();

                    int generatedId = 0;
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedId = keys.getInt(1);
                        }
                    }
                    conn.commit();
                    return generatedId;
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Memperbarui siklus pembenihan dalam transaksi JDBC (commit/rollback).
     * Mengelola penggantian pasangan indukan (bila diganti saat ubah) maupun pembatalan sebelum pemijahan.
     */
    public void update(Pembenihan p) throws SQLException {
        String selectOldSql = "SELECT id_indukan_jantan, id_indukan_betina, status_pembenihan "
                + "FROM pembenihan WHERE id_pembenihan = ? FOR UPDATE";
        String updateSql = "UPDATE pembenihan SET id_kolam = ?, id_indukan_jantan = ?, id_indukan_betina = ?, "
                + "tanggal_mulai = ?, tanggal_selesai = ?, perkiraan_jumlah_telur = ?, "
                + "status_pembenihan = ?, catatan = ? WHERE id_pembenihan = ?";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int oldJantan = 0;
                int oldBetina = 0;
                try (PreparedStatement psOld = conn.prepareStatement(selectOldSql)) {
                    psOld.setInt(1, p.getIdPembenihan());
                    try (ResultSet rs = psOld.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Data pembenihan tidak ditemukan.");
                        }
                        oldJantan = rs.getInt("id_indukan_jantan");
                        oldBetina = rs.getInt("id_indukan_betina");
                    }
                }

                // Jika pasangan baru berbeda dari sebelumnya, pastikan penggantinya berstatus Tersedia
                if (p.getIdIndukanJantan() != oldJantan) {
                    ensureIndukanTersedia(conn, p.getIdIndukanJantan(), "Indukan jantan pengganti");
                }
                if (p.getIdIndukanBetina() != oldBetina) {
                    ensureIndukanTersedia(conn, p.getIdIndukanBetina(), "Indukan betina pengganti");
                }
                validatePasanganSameStrain(conn, p.getIdIndukanJantan(), p.getIdIndukanBetina());

                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, p.getIdKolam());
                    ps.setInt(2, p.getIdIndukanJantan());
                    ps.setInt(3, p.getIdIndukanBetina());
                    ps.setDate(4, p.getTanggalMulai());
                    if (p.getTanggalSelesai() != null) {
                        ps.setDate(5, p.getTanggalSelesai());
                    } else {
                        ps.setNull(5, Types.DATE);
                    }
                    if (p.getPerkiraanJumlahTelur() != null) {
                        ps.setInt(6, p.getPerkiraanJumlahTelur());
                    } else {
                        ps.setNull(6, Types.INTEGER);
                    }
                    ps.setString(7, p.getStatusPembenihan());
                    String cat = p.getCatatan() != null ? p.getCatatan().trim() : "";
                    if (cat.isEmpty()) {
                        ps.setNull(8, Types.VARCHAR);
                    } else {
                        ps.setString(8, cat);
                    }
                    ps.setInt(9, p.getIdPembenihan());
                    ps.executeUpdate();
                }

                // Lepaskan indukan lama yang tidak lagi dipakai (hanya jika masih 'Digunakan', bukan 'Istirahat')
                if (p.getIdIndukanJantan() != oldJantan) {
                    setStatusIfCurrent(conn, oldJantan, "Digunakan", "Tersedia");
                    if ("Berjalan".equals(p.getStatusPembenihan())) {
                        setStatusIfCurrent(conn, p.getIdIndukanJantan(), "Tersedia", "Digunakan");
                    }
                }
                if (p.getIdIndukanBetina() != oldBetina) {
                    setStatusIfCurrent(conn, oldBetina, "Digunakan", "Tersedia");
                    if ("Berjalan".equals(p.getStatusPembenihan())) {
                        setStatusIfCurrent(conn, p.getIdIndukanBetina(), "Tersedia", "Digunakan");
                    }
                }

                // Bila siklus dibatalkan sebelum aktivitas Pemijahan terjadi, kembalikan status 'Digunakan' -> 'Tersedia'
                if ("Dibatalkan".equals(p.getStatusPembenihan())) {
                    setStatusIfCurrent(conn, p.getIdIndukanJantan(), "Digunakan", "Tersedia");
                    setStatusIfCurrent(conn, p.getIdIndukanBetina(), "Digunakan", "Tersedia");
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

    /**
     * Menghapus siklus pembenihan beserta aktivitas dan hasil sortir (CASCADE + trigger AFTER DELETE).
     */
    public void delete(int idPembenihan) throws SQLException {
        String sql = "DELETE FROM pembenihan WHERE id_pembenihan = ?";
        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idPembenihan);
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

    private void ensureIndukanTersedia(Connection conn, int idIndukan, String label) throws SQLException {
        String sql = "SELECT status_indukan FROM indukan WHERE id_indukan = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idIndukan);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !"Tersedia".equals(rs.getString("status_indukan"))) {
                    throw new SQLException(label + " harus berstatus Tersedia.", "45000", 1644);
                }
            }
        }
    }

    /**
     * Memastikan pasangan indukan berjenis kelamin Jantan-Betina dan berasal dari strain yang sama (AB-04).
     */
    private void validatePasanganSameStrain(Connection conn, int idJantan, int idBetina) throws SQLException {
        String sql = "SELECT id_indukan, jenis_kelamin, strain FROM indukan WHERE id_indukan IN (?, ?)";
        String jkJantan = null;
        String strainJantan = null;
        String jkBetina = null;
        String strainBetina = null;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idJantan);
            ps.setInt(2, idBetina);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id_indukan");
                    if (id == idJantan) {
                        jkJantan = rs.getString("jenis_kelamin");
                        strainJantan = rs.getString("strain");
                    }
                    if (id == idBetina) {
                        jkBetina = rs.getString("jenis_kelamin");
                        strainBetina = rs.getString("strain");
                    }
                }
            }
        }

        if (!"Jantan".equalsIgnoreCase(jkJantan)) {
            throw new SQLException("Indukan jantan harus berjenis Jantan.", "45000", 1644);
        }
        if (!"Betina".equalsIgnoreCase(jkBetina)) {
            throw new SQLException("Indukan betina harus berjenis Betina.", "45000", 1644);
        }
        if (strainJantan == null || !strainJantan.equalsIgnoreCase(strainBetina)) {
            throw new SQLException(
                    "Perkawinan silang antar strain tidak diperbolehkan (AB-04). "
                    + "Pasangan indukan wajib sesama strain (Mutiara x Mutiara atau Masamo x Masamo).",
                    "45000", 1644);
        }
    }

    private void setStatusIfCurrent(Connection conn, int idIndukan, String expectedStatus, String newStatus) throws SQLException {
        String sql = "UPDATE indukan SET status_indukan = ? WHERE id_indukan = ? AND status_indukan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, idIndukan);
            ps.setString(3, expectedStatus);
            ps.executeUpdate();
        }
    }

    private Pembenihan mapPembenihan(ResultSet rs) throws SQLException {
        Pembenihan p = new Pembenihan();
        p.setIdPembenihan(rs.getInt("id_pembenihan"));
        p.setKodePembenihan(rs.getString("kode_pembenihan"));
        p.setIdKolam(rs.getInt("id_kolam"));
        p.setIdIndukanJantan(rs.getInt("id_indukan_jantan"));
        p.setIdIndukanBetina(rs.getInt("id_indukan_betina"));
        p.setIdUser(rs.getInt("id_user"));
        p.setTanggalMulai(rs.getDate("tanggal_mulai"));
        p.setTanggalSelesai(rs.getDate("tanggal_selesai"));
        int telur = rs.getInt("perkiraan_jumlah_telur");
        p.setPerkiraanJumlahTelur(rs.wasNull() ? null : telur);
        p.setStatusPembenihan(rs.getString("status_pembenihan"));
        p.setCatatan(rs.getString("catatan"));
        p.setKodeKolam(rs.getString("kode_kolam"));
        p.setNamaKolam(rs.getString("nama_kolam"));
        p.setKodeJantan(rs.getString("kode_jantan"));
        p.setStrainJantan(rs.getString("strain_jantan"));
        p.setKodeBetina(rs.getString("kode_betina"));
        p.setStrainBetina(rs.getString("strain_betina"));
        p.setNamaPencatat(rs.getString("nama_pencatat"));
        return p;
    }

    public static String formatError(SQLException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (msg.contains("uq_pembenihan_kolam_aktif")) {
            return "Kolam yang dipilih masih menjalankan siklus pembenihan berstatus Berjalan (AB-11).";
        }
        if (msg.contains("uq_pembenihan_kode")) {
            return "Kode pembenihan sudah terdaftar. Muat ulang formulir untuk kode baru.";
        }
        if (msg.contains("chk_pembenihan_tanggal")) {
            return "Tanggal selesai tidak boleh lebih awal daripada tanggal mulai.";
        }
        if ("45000".equals(ex.getSQLState()) && !msg.isEmpty()) {
            return msg;
        }
        return KoneksiDB.formatError(ex);
    }
}
