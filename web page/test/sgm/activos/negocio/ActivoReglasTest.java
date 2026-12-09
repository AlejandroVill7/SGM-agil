package sgm.activos.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;

@DisplayName("Reglas del formulario de activos")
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

    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);

    @Test
    @DisplayName("Garantía vigente: exige fecha de hoy en adelante")
    void garantiaVigenteFechaNoPasada() {
        assertThrows(ReglaNegocioException.class, () -> ActivoReglas.validarGarantia(true, null, 2026, HOY));
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarGarantia(true, HOY.minusDays(1), 2020, HOY));
        assertDoesNotThrow(() -> ActivoReglas.validarGarantia(true, HOY, 2020, HOY));
        assertDoesNotThrow(() -> ActivoReglas.validarGarantia(true, LocalDate.of(2027, 6, 30), 2026, HOY));
    }

    @Test
    @DisplayName("Sin garantía vigente: la fecha es opcional, pero no futura")
    void sinGarantiaVigente() {
        assertDoesNotThrow(() -> ActivoReglas.validarGarantia(false, null, null, HOY));
        assertDoesNotThrow(() -> ActivoReglas.validarGarantia(false, LocalDate.of(2024, 3, 1), 2021, HOY));
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarGarantia(false, HOY.plusDays(1), 2026, HOY));
    }

    @Test
    @DisplayName("La fecha de garantía no es anterior a la adquisición ni absurda en el futuro")
    void fechaGarantiaCoherente() {
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarGarantia(false, LocalDate.of(2019, 12, 31), 2020, HOY));
        assertDoesNotThrow(() -> ActivoReglas.validarGarantia(true, HOY.plusYears(20), 2026, HOY));
        assertThrows(ReglaNegocioException.class,
                () -> ActivoReglas.validarGarantia(true, HOY.plusYears(20).plusDays(1), 2026, HOY));
    }
}
