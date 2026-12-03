package sgm.solicitudes.negocio;

import java.util.Locale;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;
import sgm.solicitudes.modelo.EstadoSolicitud;

/**
 * Reglas de las evidencias fotográficas (sin contenedor, se prueban con JUnit).
 * <ul>
 *   <li>Formatos: JPG, PNG o WEBP, reconocidos por su contenido (los primeros bytes), no por el nombre.</li>
 *   <li>Hasta 10 MB por foto y 10 fotos por envío.</li>
 *   <li>Suben fotos: el solicitante, el técnico asignado, Gerencia y el Encargado; no en solicitudes canceladas.</li>
 *   <li>Quitan una foto: quien la subió, Gerencia o el Encargado.</li>
 * </ul>
 */
public final class EvidenciaReglas {

    public static final long MAX_BYTES = 10L * 1024 * 1024;
    public static final int MAX_POR_ENVIO = 10;

    private EvidenciaReglas() {
    }

    // ---------- Permisos ----------

    public static boolean puedeSubir(Rol rol, boolean esSolicitante, boolean esTecnicoAsignado, EstadoSolicitud estado) {
        if (estado == EstadoSolicitud.CANCELADO || rol == Rol.CALIDAD) {
            return false;
        }
        return esSolicitante || esTecnicoAsignado || SolicitudReglas.esGestor(rol);
    }

    public static boolean puedeQuitar(Rol rol, boolean esQuienLaSubio) {
        return esQuienLaSubio || SolicitudReglas.esGestor(rol);
    }

    // ---------- Archivos ----------

    /**
     * Reconoce el formato de imagen por su "firma" (primeros bytes del archivo).
     *
     * @return "jpg", "png" o "webp"; null si no es ninguno de esos
     */
    public static String formatoImagen(byte[] d) {
        if (d == null) {
            return null;
        }
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "png";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "webp";
        }
        return null;
    }

    /** Rechaza la foto si pesa más de lo permitido (se usa antes de leerla, con el tamaño real). */
    public static void validarTamano(String nombre, long tamano) {
        if (tamano > MAX_BYTES) {
            throw new ReglaNegocioException(quien(nombre) + " pesa " + tamanoLegible(tamano)
                    + "; el máximo es " + tamanoLegible(MAX_BYTES) + ".");
        }
    }

    /** Valida una foto y devuelve su formato (jpg, png o webp). */
    public static String validarFoto(String nombre, byte[] datos) {
        if (datos == null || datos.length == 0) {
            throw new ReglaNegocioException(quien(nombre) + " está vacía.");
        }
        validarTamano(nombre, datos.length);
        String formato = formatoImagen(datos);
        if (formato == null) {
            throw new ReglaNegocioException(quien(nombre) + " no es una foto JPG, PNG o WEBP.");
        }
        return formato;
    }

    private static String quien(String nombre) {
        return nombre == null || nombre.isBlank() ? "La foto" : "«" + nombre + "»";
    }

    public static String tipoContenido(String formato) {
        return switch (formato) {
            case "jpg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "application/octet-stream";
        };
    }

    /** 2048 → "2 KB"; 3 500 000 → "3.3 MB". */
    public static String tamanoLegible(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return Math.round(bytes / 1024.0) + " KB";
        }
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
