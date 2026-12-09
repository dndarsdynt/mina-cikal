package mina.cikal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mina.cikal.model.User;
import mina.cikal.util.KoneksiDB;
import mina.cikal.util.PasswordUtil;
import mina.cikal.util.UserSession;

/**
 * Kelas akses data (DAO) untuk tabel users: autentikasi login dan pengelolaan akun petugas (KNF-07).
 */
public class UserDAO {

    /**
     * Memverifikasi username dan kata sandi pengguna saat login (KF-01, KNF-01).
     * Mengembalikan objek User jika valid dan akun aktif, atau null jika gagal.
     */
    public User authenticate(String username, String plainPassword) throws SQLException {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isEmpty()) {
            return null;
        }
        String sql = "SELECT id_user, username, password_hash, nama_lengkap, peran, status_aktif, created_at "
                + "FROM users WHERE username = ? LIMIT 1";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                boolean aktif = rs.getInt("status_aktif") == 1;
                String storedHash = rs.getString("password_hash");
                if (!aktif || !PasswordUtil.verify(plainPassword, storedHash)) {
                    return null;
                }
                return mapUser(rs);
            }
        }
    }

    /**
     * Mengambil seluruh daftar akun ber-peran Petugas (khusus Pemilik, KF-13).
     */
    public List<User> findAllPetugas() throws SQLException {
        return findAllPetugas(null);
    }

    /**
     * Mengambil daftar akun ber-peran Petugas dengan filter pencarian opsional (khusus Pemilik, KF-13).
     */
    public List<User> findAllPetugas(String keyword) throws SQLException {
        UserSession.requirePemilik();
        List<User> list = new ArrayList<>();
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        String sql = hasKeyword
                ? "SELECT id_user, username, nama_lengkap, peran, status_aktif, created_at "
                  + "FROM users WHERE peran = 'Petugas' "
                  + "AND (username LIKE ? OR nama_lengkap LIKE ? "
                  + "OR CASE WHEN status_aktif = 1 THEN 'Aktif' ELSE 'Nonaktif' END LIKE ?) "
                  + "ORDER BY id_user ASC"
                : "SELECT id_user, username, nama_lengkap, peran, status_aktif, created_at "
                  + "FROM users WHERE peran = 'Petugas' ORDER BY id_user ASC";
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
                    list.add(mapUser(rs));
                }
            }
        }
        return list;
    }

    /**
     * Menambahkan akun Petugas baru dengan kata sandi ter-hash BCrypt.
     */
    public void insertPetugas(String username, String namaLengkap, String plainPassword, boolean aktif) throws SQLException {
        UserSession.requirePemilik();
        String sql = "INSERT INTO users (username, password_hash, nama_lengkap, peran, status_aktif) "
                + "VALUES (?, ?, ?, 'Petugas', ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, PasswordUtil.hash(plainPassword));
            ps.setString(3, namaLengkap.trim());
            ps.setInt(4, aktif ? 1 : 0);
            ps.executeUpdate();
        }
    }

    /**
     * Memperbarui data akun Petugas (hanya mengubah kata sandi jika plainPasswordOrNull diisi).
     */
    public void updatePetugas(int idUser, String username, String namaLengkap, String plainPasswordOrNull, boolean aktif) throws SQLException {
        UserSession.requirePemilik();
        boolean gantiPassword = plainPasswordOrNull != null && !plainPasswordOrNull.isEmpty();
        String sql = gantiPassword
                ? "UPDATE users SET username = ?, nama_lengkap = ?, password_hash = ?, status_aktif = ? WHERE id_user = ? AND peran = 'Petugas'"
                : "UPDATE users SET username = ?, nama_lengkap = ?, status_aktif = ? WHERE id_user = ? AND peran = 'Petugas'";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setString(idx++, username.trim());
            ps.setString(idx++, namaLengkap.trim());
            if (gantiPassword) {
                ps.setString(idx++, PasswordUtil.hash(plainPasswordOrNull));
            }
            ps.setInt(idx++, aktif ? 1 : 0);
            ps.setInt(idx, idUser);
            ps.executeUpdate();
        }
    }

    /**
     * Menghapus akun Petugas (akun Pemilik tidak dapat dihapus dari form ini).
     */
    public void deletePetugas(int idUser) throws SQLException {
        UserSession.requirePemilik();
        String sql = "DELETE FROM users WHERE id_user = ? AND peran = 'Petugas'";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUser);
            ps.executeUpdate();
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id_user"),
                rs.getString("username"),
                rs.getString("nama_lengkap"),
                rs.getString("peran"),
                rs.getInt("status_aktif") == 1,
                rs.getTimestamp("created_at")
        );
    }

    /**
     * Memetakan kesalahan SQL tabel users ke pesan bahasa Indonesia yang mudah dipahami.
     */
    public static String formatError(SQLException ex) {
        int code = ex.getErrorCode();
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (code == 1062 || msg.contains("uq_users_username") || msg.contains("Duplicate entry")) {
            return "Username tersebut sudah digunakan oleh akun lain. Gunakan username berbeda.";
        }
        if (code == 1451 || msg.contains("fk_pembenihan_user") || msg.contains("foreign key constraint")) {
            return "Akun petugas tidak dapat dihapus karena sudah pernah mencatat data pembenihan. Nonaktifkan centang 'Akun aktif' melalui Ubah.";
        }
        return KoneksiDB.formatError(ex);
    }
}
