package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;

@DisplayName("Transiciones, bloqueo de calidad y prioridad")
class SolicitudReglasTest {

    @ParameterizedTest(name = "{0} → {1} es válida")
    @CsvSource({"PENDIENTE,EN_PROCESO", "PENDIENTE,CANCELADO", "EN_PROCESO,ESPERA_PROVEEDOR",
        "EN_PROCESO,CONCLUIDO", "EN_PROCESO,CANCELADO", "ESPERA_PROVEEDOR,EN_PROCESO", "ESPERA_PROVEEDOR,CANCELADO"})
    void transicionesValidas(EstadoSolicitud de, EstadoSolicitud a) {
        assertTrue(SolicitudReglas.esTransicionValida(de, a));
    }

    @ParameterizedTest(name = "{0} → {1} se rechaza")
    @CsvSource({"PENDIENTE,CONCLUIDO", "PENDIENTE,ESPERA_PROVEEDOR", "ESPERA_PROVEEDOR,CONCLUIDO",
        "CONCLUIDO,EN_PROCESO", "CANCELADO,PENDIENTE", "EN_PROCESO,PENDIENTE"})
    void transicionesInvalidas(EstadoSolicitud de, EstadoSolicitud a) {
        assertFalse(SolicitudReglas.esTransicionValida(de, a));
        assertThrows(ReglaNegocioException.class, () -> SolicitudReglas.validarTransicion(de, a, "trabajo"));
    }

    @Test
    @DisplayName("Los estados finales no tienen salida")
    void estadosFinales() {
        assertTrue(SolicitudReglas.siguientes(EstadoSolicitud.CONCLUIDO).isEmpty());
        assertTrue(SolicitudReglas.siguientes(EstadoSolicitud.CANCELADO).isEmpty());
        assertEquals(EnumSet.of(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CANCELADO),
                SolicitudReglas.siguientes(EstadoSolicitud.PENDIENTE));
    }

    @Test
    @DisplayName("Concluir exige trabajo realizado")
    void concluirExigeTrabajo() {
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> SolicitudReglas.validarTransicion(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CONCLUIDO, "  "));
        assertTrue(e.getMessage().contains("trabajo realizado"));
        assertDoesNotThrow(() -> SolicitudReglas.validarTransicion(EstadoSolicitud.EN_PROCESO,
                EstadoSolicitud.CONCLUIDO, "Se cambió la resistencia"));
    }

    @Test
    @DisplayName("Activo que impacta calidad: EN_PROCESO bloquea, CONCLUIDO/CANCELADO libera")
    void bloqueoCalidad() {
        assertEquals(EstadoActivo.BLOQUEADO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.EN_PROCESO, true, EstadoActivo.OPERATIVO, false));
        assertEquals(EstadoActivo.OPERATIVO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.CONCLUIDO, true, EstadoActivo.BLOQUEADO, false));
        assertEquals(EstadoActivo.OPERATIVO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.CANCELADO, true, EstadoActivo.BLOQUEADO, false));
        assertEquals(EstadoActivo.BLOQUEADO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.ESPERA_PROVEEDOR, true, EstadoActivo.BLOQUEADO, false));
    }

    @Test
    @DisplayName("No se libera el activo si otra solicitud suya sigue en curso")
    void otraSolicitudEnCurso() {
        assertEquals(EstadoActivo.BLOQUEADO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.CONCLUIDO, true, EstadoActivo.BLOQUEADO, true));
        assertEquals(EstadoActivo.BLOQUEADO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.CANCELADO, true, EstadoActivo.BLOQUEADO, true));
    }

    @Test
    @DisplayName("Activo que no impacta calidad no cambia de estado")
    void sinImpactoCalidad() {
        assertEquals(EstadoActivo.OPERATIVO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.EN_PROCESO, false, EstadoActivo.OPERATIVO, false));
        assertEquals(EstadoActivo.FUERA_SERVICIO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.CONCLUIDO, true, EstadoActivo.FUERA_SERVICIO, false));
    }

    @Test
    @DisplayName("Se libera aunque le hayan quitado la marca de calidad mientras estaba bloqueado")
    void liberaSinMarcaDeCalidad() {
        assertEquals(EstadoActivo.OPERATIVO,
                SolicitudReglas.estadoActivoTras(EstadoSolicitud.CONCLUIDO, false, EstadoActivo.BLOQUEADO, false));
    }

    @Test
    @DisplayName("Solo Gerencia cambia prioridad, con motivo y a un valor distinto")
    void cambioPrioridad() {
        assertDoesNotThrow(() -> SolicitudReglas.validarCambioPrioridad(Rol.GERENCIA, Prioridad.BAJA, Prioridad.ALTA,
                "Afecta entrega a cliente"));
        assertThrows(ReglaNegocioException.class, () -> SolicitudReglas.validarCambioPrioridad(Rol.ENCARGADO_MANT,
                Prioridad.BAJA, Prioridad.ALTA, "motivo"));
        assertThrows(ReglaNegocioException.class, () -> SolicitudReglas.validarCambioPrioridad(Rol.GERENCIA,
                Prioridad.BAJA, Prioridad.ALTA, ""));
        assertThrows(ReglaNegocioException.class, () -> SolicitudReglas.validarCambioPrioridad(Rol.GERENCIA,
                Prioridad.ALTA, Prioridad.ALTA, "motivo"));
    }
}
