package sgm.comun.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash de contraseñas con PBKDF2WithHmacSHA256 (65 536 iteraciones, 256 bits, sal de 16 bytes).
 * Hash y sal se guardan en Base64 en las columnas password_hash y salt.
 */
public final class Seguridad {

    public static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    public static final int ITERACIONES = 65536;
    public static final int LONGITUD_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Seguridad() {
    }

    public static String nuevaSal() {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    public static String hash(String password, String salBase64) {
        if (password == null || salBase64 == null) {
            throw new IllegalArgumentException("Contraseña y sal son obligatorias");
        }
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salBase64),
                    ITERACIONES, LONGITUD_BITS);
            byte[] h = SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(h);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña", e);
        }
    }

    /** Comparación en tiempo constante. */
    public static boolean verificar(String password, String salBase64, String hashEsperado) {
        if (password == null || salBase64 == null || hashEsperado == null) {
            return false;
        }
        return MessageDigest.isEqual(hash(password, salBase64).getBytes(), hashEsperado.getBytes());
    }

    /** Genera sal y hash para la semilla SQL: java Seguridad Sigma2026! */
    public static void main(String[] args) {
        String password = args.length > 0 ? args[0] : "Sigma2026!";
        int n = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        for (int i = 0; i < n; i++) {
            String sal = nuevaSal();
            System.out.println(sal + " " + hash(password, sal));
        }
    }
}
