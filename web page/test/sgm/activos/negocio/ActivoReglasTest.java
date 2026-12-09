package sgm.activos.negocio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;

@DisplayName("Estado del activo en el formulario")
class ActivoReglasTest {

    @Test
    @DisplayName("Se puede cambiar entre Operativo, En reparación y Fuera de servicio")
    void estadosNormales() {
        assertDoesNotThrow(() -> ActivoReglas.validarEstadoManual(null, EstadoActivo.OPERATIVO));
        assertDoesNotThrow(() -> ActivoReglas.validarEstadoManual(EstadoActivo.OPERATIVO, EstadoActivo.FUERA_SERVICIO));
        assertDoesNotThrow(() -> ActivoReglas.validarEstadoManual(EstadoActivo.EN_REPARACION, EstadoActivo.OPERATIVO));
        assertDoesNotThrow(() -> ActivoReglas.validarEstadoManual(EstadoActivo.BLOQUEADO, EstadoActivo.BLOQUEADO));
    }

    @Test
    @DisplayName("El bloqueo por calidad no se pone ni se quita a mano")
    void bloqueoSoloDelSistema() {
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarEstadoManual(EstadoActivo.BLOQUEADO, EstadoActivo.OPERATIVO));
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarEstadoManual(EstadoActivo.OPERATIVO, EstadoActivo.BLOQUEADO));
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarEstadoManual(null, EstadoActivo.BLOQUEADO));
    }
}
