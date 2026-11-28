package mina.cikal.util;

import mina.cikal.model.User;

/**
 * Penyimpan sesi pengguna aktif selama aplikasi berjalan.
 * Menyediakan pengecekan otorisasi di lapisan logika (KNF-02).
 */
public final class UserSession {

    private static User currentUser;

    private UserSession() {
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void clear() {
        currentUser = null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean isPemilik() {
        return currentUser != null && currentUser.isPemilik();
    }

    public static int getCurrentUserId() {
        return currentUser != null ? currentUser.getIdUser() : 0;
    }

    /**
     * Memastikan pengguna yang sedang masuk adalah Pemilik.
     * Menolak permintaan pada lapisan logika bila diakses oleh Petugas (KNF-02).
     */
    public static void requirePemilik() {
        if (!isPemilik()) {
            throw new SecurityException("Akses ditolak: fitur ini hanya dapat dijalankan oleh Pemilik.");
        }
    }
}
