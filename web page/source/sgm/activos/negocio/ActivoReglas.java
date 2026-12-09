package sgm.activos.negocio;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;

/**
 * Reglas puras de activos (sin base de datos, se prueban con JUnit): quién edita, qué estados se eligen a mano
 * y la coherencia de la fecha de fin de garantía.
 */
public final class ActivoReglas {

    /** Una garantía no puede terminar más de estos años después de hoy (evita fechas como 9999-12-31). */
    public static final int MAX_ANIOS_GARANTIA = 20;

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ActivoReglas() {
    }

    /** GERENCIA y ENCARGADO_MANT editan cualquier activo; JEFE_DEPTO solo los de su departamento. */
    public static boolean puedeEditar(Rol rol, Long departamentoUsuario, Long departamentoActivo) {
        if (rol == Rol.GERENCIA || rol == Rol.ENCARGADO_MANT) {
            return true;
        }
        return rol == Rol.JEFE_DEPTO && departamentoUsuario != null
                && (departamentoActivo == null || departamentoUsuario.equals(departamentoActivo));
    }

    /**
     * El bloqueo por calidad solo lo pone y lo quita el sistema al cambiar el estado de una solicitud;
     * no se puede elegir ni quitar a mano en el formulario.
     *
     * @param actual estado guardado (null si el activo es nuevo)
     */
    public static void validarEstadoManual(EstadoActivo actual, EstadoActivo nuevo) {
        if (actual == EstadoActivo.BLOQUEADO && nuevo != EstadoActivo.BLOQUEADO) {
            throw new ReglaNegocioException("El activo está bloqueado por calidad: se libera solo al concluir o "
                    + "cancelar su solicitud de mantenimiento.");
        }
        if (actual != EstadoActivo.BLOQUEADO && nuevo == EstadoActivo.BLOQUEADO) {
            throw new ReglaNegocioException("El bloqueo por calidad lo aplica el sistema cuando una solicitud "
                    + "pasa a «En proceso»; no se puede elegir a mano.");
        }
    }

    /**
     * Coherencia entre la casilla «Garantía vigente» y la fecha de fin:
     * <ul>
     * <li>Vigente exige fecha, y esa fecha no puede haber pasado (hoy cuenta como vigente, igual que en
     * {@code GarantiaReglas.garantiaVigente}).</li>
     * <li>Sin marcar, la fecha es opcional (registro de una garantía ya vencida), pero no puede ser futura:
     * si todavía no termina, la garantía está vigente.</li>
     * <li>La fecha no puede ser anterior al año de adquisición ni estar a más de {@value #MAX_ANIOS_GARANTIA}
     * años de hoy.</li>
     * </ul>
     */
    public static void validarGarantia(boolean vigente, LocalDate fin, Integer anioAdquisicion, LocalDate hoy) {
        if (fin == null) {
            if (vigente) {
                throw new ReglaNegocioException("Indica la fecha de fin de la garantía vigente.");
            }
            return;
        }
        if (anioAdquisicion != null && fin.getYear() < anioAdquisicion) {
            throw new ReglaNegocioException("La garantía no puede terminar antes del año de adquisición ("
                    + anioAdquisicion + ").");
        }
        if (fin.isAfter(hoy.plusYears(MAX_ANIOS_GARANTIA))) {
            throw new ReglaNegocioException("La fecha de fin de garantía no puede estar a más de "
                    + MAX_ANIOS_GARANTIA + " años de hoy. Revisa la fecha.");
        }
        if (vigente && fin.isBefore(hoy)) {
            throw new ReglaNegocioException("La garantía venció el " + fin.format(FECHA)
                    + ": una garantía vigente debe terminar hoy o después. Si ya venció, desmarca «Garantía vigente».");
        }
        if (!vigente && fin.isAfter(hoy)) {
            throw new ReglaNegocioException("La garantía termina el " + fin.format(FECHA)
                    + ", así que sigue vigente: marca «Garantía vigente» o deja la fecha vacía.");
        }
    }
}
