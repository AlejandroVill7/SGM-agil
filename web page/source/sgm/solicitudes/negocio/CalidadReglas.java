package sgm.solicitudes.negocio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;
import sgm.solicitudes.modelo.EstadoSolicitud;

/** Validación de calidad: permisos, firma dibujada (PNG) y sello de integridad para comprobar que nadie alteró los datos. */
public final class CalidadReglas {
    private static final String PREFIJO_PNG = "data:image/png;base64,";
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final int MAX_BYTES_FIRMA = 300 * 1024;

    private CalidadReglas() { }

    /** Solo Calidad, en un activo que impacta calidad, mientras la solicitud sigue en proceso y sin validar. */
    public static boolean puedeValidar(Rol rol, boolean impactaCalidad, EstadoSolicitud estado, boolean yaValidada) {
        return rol == Rol.CALIDAD && requiereValidacion(impactaCalidad, yaValidada)
                && (estado == EstadoSolicitud.EN_PROCESO || estado == EstadoSolicitud.ESPERA_PROVEEDOR);
    }

    /** Un activo que impacta calidad no se concluye hasta que Calidad lo valide. */
    public static boolean requiereValidacion(boolean impactaCalidad, boolean yaValidada) {
        return impactaCalidad && !yaValidada;
    }

    /** Convierte el PNG dibujado en el recuadro (data URL) en bytes; si no es un PNG razonable, lo rechaza. */
    public static byte[] decodificarFirma(String dataUrl) {
        if (dataUrl == null || dataUrl.isBlank()) {
            throw new ReglaNegocioException("Dibuja tu firma antes de confirmar.");
        }
        if (!dataUrl.startsWith(PREFIJO_PNG)) {
            throw new ReglaNegocioException("La firma no es una imagen válida.");
        }
        byte[] png;
        try {
            png = Base64.getDecoder().decode(dataUrl.substring(PREFIJO_PNG.length()));
        } catch (IllegalArgumentException e) {
            throw new ReglaNegocioException("La firma no es una imagen válida.");
        }
        boolean cabeceraPng = png.length >= FIRMA_PNG.length
                && Arrays.equals(png, 0, FIRMA_PNG.length, FIRMA_PNG, 0, FIRMA_PNG.length);
        if (!cabeceraPng || png.length > MAX_BYTES_FIRMA) {
            throw new ReglaNegocioException("La firma no es una imagen válida.");
        }
        return png;
    }

    /** Sello SHA-256 (64 hex) de folio, empleado, fecha, observaciones y el hash de la imagen de la firma. */
    public static String firmar(String folio, String numEmpleado, LocalDateTime fecha, String observaciones,
            byte[] imagen) {
        String datos = folio + "|" + numEmpleado + "|"
                + fecha.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")) + "|"
                + (observaciones == null ? "" : observaciones) + "|"
                + sha256(imagen == null ? new byte[0] : imagen);
        return sha256(datos.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] datos) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(datos));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible.", e);
        }
    }

    /** Primeros 16 caracteres en grupos de 4, para mostrar (p. ej. «a1b2 c3d4 e5f6 0718»). */
    public static String firmaCorta(String firma) {
        if (firma == null || firma.isEmpty()) {
            return "";
        }
        String corta = firma.substring(0, Math.min(16, firma.length()));
        return String.join(" ", corta.split("(?<=\\G.{4})"));
    }
}
