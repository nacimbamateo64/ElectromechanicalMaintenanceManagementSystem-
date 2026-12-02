package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Protege las contraseñas con PBKDF2 (hash con salt). Solo usa la librería estándar de Java. */
public final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65_000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    private PasswordHasher() {
    }

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(char[] password, String saltBase64) {
        PBEKeySpec spec = new PBEKeySpec(password, Base64.getDecoder().decode(saltBase64), ITERATIONS, KEY_BITS);
        try {
            byte[] hash = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña", exception);
        } finally {
            spec.clearPassword();
        }
    }

    /** Compara en tiempo constante para no filtrar información por el tiempo de respuesta. */
    public static boolean verify(char[] password, String saltBase64, String expectedHash) {
        byte[] calculated = hash(password, saltBase64).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] expected = expectedHash.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return MessageDigest.isEqual(calculated, expected);
    }
}
