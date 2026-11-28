package mina.cikal.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Pengelola koneksi JDBC ke basis data db_mina_cikal (MySQL 8.4 / MariaDB 10.x).
 */
public final class KoneksiDB {

    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DB = "db_mina_cikal";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = "";

    private static String host = DEFAULT_HOST;
    private static String port = DEFAULT_PORT;
    private static String dbName = DEFAULT_DB;
    private static String user = DEFAULT_USER;
    private static String password = DEFAULT_PASS;

    static {
        loadConfig();
    }

    private KoneksiDB() {
    }

    private static void loadConfig() {
        File cfgFile = new File("db.properties");
        if (!cfgFile.exists()) {
            cfgFile = new File("config/db.properties");
        }
        if (cfgFile.exists()) {
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(cfgFile)) {
                props.load(fis);
                host = props.getProperty("db.host", DEFAULT_HOST).trim();
                port = props.getProperty("db.port", DEFAULT_PORT).trim();
                dbName = props.getProperty("db.name", DEFAULT_DB).trim();
                user = props.getProperty("db.user", DEFAULT_USER).trim();
                password = props.getProperty("db.password", DEFAULT_PASS);
            } catch (IOException ignored) {
                // Gunakan konfigurasi bawaan bila berkas konfigurasi gagal dibaca
            }
        }
    }

    public static String getJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + dbName
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta&characterEncoding=UTF-8";
    }

    /**
     * Membuka koneksi baru ke basis data db_mina_cikal.
     */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new SQLException("Driver JDBC MySQL tidak ditemukan pada classpath aplikasi.", ex);
        }
        return DriverManager.getConnection(getJdbcUrl(), user, password);
    }

    /**
     * Menguji apakah server basis data dapat dihubungi.
     */
    public static boolean isConnected() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException ex) {
            return false;
        }
    }

    /**
     * Mengubah pengecualian basis data menjadi pesan yang mudah dipahami pengguna (KNF-05).
     */
    public static String formatError(SQLException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (msg.contains("Communications link failure") || msg.contains("Connection refused")) {
            return "Tidak dapat terhubung ke server MySQL/MariaDB (" + host + ":" + port + "). "
                    + "Pastikan layanan database (XAMPP/MySQL) sudah dijalankan.";
        }
        if (msg.contains("Unknown database")) {
            return "Basis data '" + dbName + "' belum ditemukan. Jalankan skrip DDL sql/db_mina_cikal.sql terlebih dahulu.";
        }
        if (msg.contains("Access denied")) {
            return "Akses ke basis data ditolak. Periksa username/password basis data.";
        }
        return "Kesalahan basis data: " + msg;
    }
}
