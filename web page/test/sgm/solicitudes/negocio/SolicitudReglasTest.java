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

    @Test
    @DisplayName("Editar: solo Pendiente, y solo el solicitante o un gestor")
    void editar() {
        assertTrue(SolicitudReglas.puedeEditar(Rol.JEFE_DEPTO, true, EstadoSolicitud.PENDIENTE));
        assertTrue(SolicitudReglas.puedeEditar(Rol.ENCARGADO_MANT, false, EstadoSolicitud.PENDIENTE));
        assertTrue(SolicitudReglas.puedeEditar(Rol.GERENCIA, false, EstadoSolicitud.PENDIENTE));
        assertFalse(SolicitudReglas.puedeEditar(Rol.JEFE_DEPTO, false, EstadoSolicitud.PENDIENTE));
        assertFalse(SolicitudReglas.puedeEditar(Rol.TECNICO, false, EstadoSolicitud.PENDIENTE));
        assertFalse(SolicitudReglas.puedeEditar(Rol.GERENCIA, true, EstadoSolicitud.EN_PROCESO));
        assertFalse(SolicitudReglas.puedeEditar(Rol.JEFE_DEPTO, true, EstadoSolicitud.CANCELADO));
    }

    @Test
    @DisplayName("Eliminar: solo Gerencia y el Encargado de mantenimiento")
    void eliminar() {
        assertTrue(SolicitudReglas.puedeEliminar(Rol.GERENCIA));
        assertTrue(SolicitudReglas.puedeEliminar(Rol.ENCARGADO_MANT));
        assertFalse(SolicitudReglas.puedeEliminar(Rol.JEFE_DEPTO));
        assertFalse(SolicitudReglas.puedeEliminar(Rol.TECNICO));
        assertFalse(SolicitudReglas.puedeEliminar(Rol.CALIDAD));
    }

    @Test
    @DisplayName("El Técnico solo ve las solicitudes que tiene asignadas; los demás roles ven todas")
    void tecnicoSoloVeLasAsignadas() {
        assertTrue(SolicitudReglas.puedeVer(Rol.TECNICO, 5L, 5L));
        assertFalse(SolicitudReglas.puedeVer(Rol.TECNICO, 5L, 7L), "asignada a otro técnico");
        assertFalse(SolicitudReglas.puedeVer(Rol.TECNICO, 5L, null), "sin técnico asignado");
        assertTrue(SolicitudReglas.puedeVer(Rol.ENCARGADO_MANT, 3L, null));
        assertTrue(SolicitudReglas.puedeVer(Rol.CALIDAD, 4L, 7L));
    }

    @Test
    @DisplayName("El Técnico no ve el historial de la solicitud")
    void tecnicoNoVeHistorial() {
        assertFalse(SolicitudReglas.puedeVerHistorial(Rol.TECNICO));
        assertTrue(SolicitudReglas.puedeVerHistorial(Rol.GERENCIA));
        assertTrue(SolicitudReglas.puedeVerHistorial(Rol.CALIDAD));
    }

    @Test
    @DisplayName("Cambian el estado: gestores y técnico asignado; el solicitante solo cancela mientras está Pendiente")
    void quienCambiaElEstado() {
        assertTrue(SolicitudReglas.puedeCambiarEstado(Rol.ENCARGADO_MANT, false, false,
                EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_PROCESO));
        assertTrue(SolicitudReglas.puedeCambiarEstado(Rol.TECNICO, true, false,
                EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CONCLUIDO));
        assertTrue(SolicitudReglas.puedeCambiarEstado(Rol.JEFE_DEPTO, false, true,
                EstadoSolicitud.PENDIENTE, EstadoSolicitud.CANCELADO));
        assertFalse(SolicitudReglas.puedeCambiarEstado(Rol.JEFE_DEPTO, false, true,
                EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_PROCESO));
        assertFalse(SolicitudReglas.puedeCambiarEstado(Rol.JEFE_DEPTO, false, true,
                EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CANCELADO));
        assertFalse(SolicitudReglas.puedeCambiarEstado(Rol.CALIDAD, false, false,
                EstadoSolicitud.PENDIENTE, EstadoSolicitud.CANCELADO));
    }
}
