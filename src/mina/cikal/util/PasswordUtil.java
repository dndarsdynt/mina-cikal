package mina.cikal.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utilitas hashing dan verifikasi kata sandi menggunakan BCrypt (KNF-01).
 */
public final class PasswordUtil {

    private static final int BCRYPT_ROUNDS = 10;

    private PasswordUtil() {
    }

    /**
     * Menghasilkan hash BCrypt dari kata sandi teks asli.
     */
    public static String hash(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Kata sandi tidak boleh kosong.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_ROUNDS));
    }

    /**
     * Memverifikasi kata sandi teks asli terhadap hash BCrypt tersimpan.
     */
    public static boolean verify(String plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.isEmpty() || storedHash == null || !storedHash.startsWith("$2")) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, storedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
