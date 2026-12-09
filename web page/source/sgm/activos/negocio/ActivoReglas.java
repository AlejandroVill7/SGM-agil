package sgm.activos.negocio;

import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;

/** Reglas puras de activos (sin base de datos, se prueban con JUnit): quién edita y qué estados se eligen a mano. */
public final class ActivoReglas {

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
}
