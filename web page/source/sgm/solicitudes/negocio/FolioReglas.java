package sgm.solicitudes.negocio;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Folio de las solicitudes: un UUID aleatorio (p. ej. 3f2a9c1e-7b4d-4e21-9a0c-5d8e6f1b2a37).
 * No depende del año ni de un consecutivo, así que no hay que bloquear la tabla al registrar.
 * En pantalla se muestra su forma corta: los primeros 8 caracteres en mayúsculas (3F2A9C1E).
 */
public final class FolioReglas {

    private static final Pattern PATRON =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

    private FolioReglas() {
    }

    /** Genera un folio nuevo. */
    public static String nuevo() {
        return UUID.randomUUID().toString();
    }

    /** true si el texto es un UUID en minúsculas, que es como se guarda. */
    public static boolean esValido(String folio) {
        return folio != null && PATRON.matcher(folio).matches();
    }

    /** Forma corta para pantallas y mensajes. */
    public static String corto(String folio) {
        return folio == null ? "" : folio.substring(0, Math.min(8, folio.length())).toUpperCase();
    }
}
