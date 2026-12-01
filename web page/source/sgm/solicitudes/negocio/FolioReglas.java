package sgm.solicitudes.negocio;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import sgm.comun.ReglaNegocioException;

/** Formato y cálculo del folio de solicitudes: SM-AAAA-NNNN, consecutivo por año. */
public final class FolioReglas {

    public static final String PREFIJO = "SM";
    public static final int MAX_CONSECUTIVO = 9999;
    private static final Pattern PATRON = Pattern.compile("^SM-(\\d{4})-(\\d{4})$");

    private FolioReglas() {
    }

    /** Devuelve el folio formateado, p. ej. (2026, 1) → SM-2026-0001. */
    public static String formatear(int anio, int consecutivo) {
        if (anio < 2000 || anio > 9999) {
            throw new ReglaNegocioException("Año de folio inválido: " + anio);
        }
        if (consecutivo < 1 || consecutivo > MAX_CONSECUTIVO) {
            throw new ReglaNegocioException("Consecutivo de folio fuera de rango (1-" + MAX_CONSECUTIVO + "): " + consecutivo);
        }
        return String.format("%s-%04d-%04d", PREFIJO, anio, consecutivo);
    }

    /** Siguiente consecutivo a partir del máximo registrado en el año (null si no hay ninguno). */
    public static int siguienteConsecutivo(Integer maximoActual) {
        int siguiente = maximoActual == null ? 1 : maximoActual + 1;
        if (siguiente > MAX_CONSECUTIVO) {
            throw new ReglaNegocioException("Se agotaron los folios del año (máximo " + MAX_CONSECUTIVO + ").");
        }
        return siguiente;
    }

    public static boolean esValido(String folio) {
        return folio != null && PATRON.matcher(folio).matches();
    }

    /** Extrae {anio, consecutivo} de un folio válido. */
    public static int[] descomponer(String folio) {
        Matcher m = folio == null ? null : PATRON.matcher(folio);
        if (m == null || !m.matches()) {
            throw new ReglaNegocioException("Folio con formato inválido: " + folio);
        }
        return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
    }
}
