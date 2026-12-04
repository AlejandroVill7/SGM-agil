package sgm.comun.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.negocio.PanelReglas.Situacion;
import sgm.solicitudes.modelo.EstadoSolicitud;

@DisplayName("Panel de Gerencia")
class PanelReglasTest {

    @Test
    @DisplayName("Situación del activo: gana fuera de servicio, luego calidad, mantenimiento, espera y operativo")
    void situacionDelActivo() {
        assertEquals(Situacion.FUERA_SERVICIO,
                PanelReglas.situacion(EstadoActivo.FUERA_SERVICIO, List.of(EstadoSolicitud.EN_PROCESO)));
        assertEquals(Situacion.EN_CALIDAD,
                PanelReglas.situacion(EstadoActivo.BLOQUEADO, List.of(EstadoSolicitud.EN_PROCESO)));
        assertEquals(Situacion.EN_MANTENIMIENTO, PanelReglas.situacion(EstadoActivo.EN_REPARACION, List.of()));
        assertEquals(Situacion.EN_MANTENIMIENTO,
                PanelReglas.situacion(EstadoActivo.OPERATIVO, List.of(EstadoSolicitud.ESPERA_PROVEEDOR)));
        assertEquals(Situacion.EN_ESPERA,
                PanelReglas.situacion(EstadoActivo.OPERATIVO, List.of(EstadoSolicitud.PENDIENTE)));
        assertEquals(Situacion.DISPONIBLE, PanelReglas.situacion(EstadoActivo.OPERATIVO, List.of()));
    }

    @Test
    @DisplayName("Porcentaje redondeado y 0 cuando no hay total")
    void porcentaje() {
        assertEquals(78, PanelReglas.porcentaje(7, 9));
        assertEquals(100, PanelReglas.porcentaje(4, 4));
        assertEquals(0, PanelReglas.porcentaje(3, 0));
    }

    @Test
    @DisplayName("La dona arma un conic-gradient acumulado; sin datos es un círculo gris")
    void dona() {
        assertEquals("conic-gradient(#0a0 0.00% 75.00%, #a00 75.00% 100.00%)",
                PanelReglas.dona(List.of(3L, 1L), List.of("#0a0", "#a00")));
        assertEquals("conic-gradient(#e4e4e9 0% 100%)", PanelReglas.dona(List.of(0L, 0L), List.of("#0a0", "#a00")));
    }
}
