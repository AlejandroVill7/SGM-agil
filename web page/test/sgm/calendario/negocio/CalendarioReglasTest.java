package sgm.calendario.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.calendario.modelo.TipoPrograma;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;

@DisplayName("Calendario anual")
class CalendarioReglasTest {

    record P(int mes, TipoPrograma tipo, Ejecutor ejecutor) {
    }

    @Test
    @DisplayName("Carga por mes cuenta solo preventivos internos")
    void cargaPorMes() {
        List<P> programas = List.of(new P(9, TipoPrograma.PREVENTIVO, Ejecutor.INTERNO),
                new P(9, TipoPrograma.PREVENTIVO, Ejecutor.INTERNO),
                new P(9, TipoPrograma.PREVENTIVO, Ejecutor.EXTERNO),
                new P(9, TipoPrograma.CALIBRACION, Ejecutor.INTERNO),
                new P(3, TipoPrograma.PREVENTIVO, Ejecutor.INTERNO));
        long[] carga = CalendarioReglas.cargaPorMes(programas, P::mes, P::tipo, P::ejecutor);
        assertEquals(2, carga[8]);
        assertEquals(1, carga[2]);
        assertEquals(0, carga[0]);
    }

    @Test
    @DisplayName("Saturado a partir del umbral (4)")
    void saturacion() {
        assertEquals(4, CalendarioReglas.UMBRAL_SATURACION);
        assertFalse(CalendarioReglas.saturado(3));
        assertTrue(CalendarioReglas.saturado(4));
        assertTrue(CalendarioReglas.saturado(5));
    }

    @Test
    @DisplayName("Advierte (no bloquea) al programar un preventivo interno en mes saturado")
    void advertencia() {
        String adv = CalendarioReglas.advertenciaSaturacion(5, 9, TipoPrograma.PREVENTIVO, Ejecutor.INTERNO);
        assertNotNull(adv);
        assertTrue(adv.contains("Septiembre"));
        assertNull(CalendarioReglas.advertenciaSaturacion(3, 9, TipoPrograma.PREVENTIVO, Ejecutor.INTERNO));
        assertNull(CalendarioReglas.advertenciaSaturacion(5, 9, TipoPrograma.PREVENTIVO, Ejecutor.EXTERNO));
        assertNull(CalendarioReglas.advertenciaSaturacion(5, 9, TipoPrograma.CALIBRACION, Ejecutor.INTERNO));
    }

    @Test
    @DisplayName("La calibración no puede ir antes del mantenimiento preventivo")
    void mantenimientoAntesDeCalibracion() {
        assertDoesNotThrow(() -> CalendarioReglas.validarMantenimientoAntesDeCalibracion(3, 4));
        assertDoesNotThrow(() -> CalendarioReglas.validarMantenimientoAntesDeCalibracion(5, 5));
        assertDoesNotThrow(() -> CalendarioReglas.validarMantenimientoAntesDeCalibracion(null, 2));
        assertDoesNotThrow(() -> CalendarioReglas.validarMantenimientoAntesDeCalibracion(10, null));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarMantenimientoAntesDeCalibracion(6, 4));
    }

    @Test
    @DisplayName("Desfase: mes real distinto exige justificación")
    void desfase() {
        assertDoesNotThrow(() -> CalendarioReglas.validarDesfase(6, 6, null));
        assertDoesNotThrow(() -> CalendarioReglas.validarDesfase(6, 7, "El proveedor reprogramó"));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarDesfase(6, 7, null));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarDesfase(6, 7, "   "));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarDesfase(6, 13, "x"));
    }

    @Test
    @DisplayName("Permisos de edición: Jefe solo su departamento, Encargado cualquiera, resto consulta")
    void permisos() {
        assertTrue(CalendarioReglas.puedeEditar(Rol.ENCARGADO_MANT, 4L, 2L));
        assertTrue(CalendarioReglas.puedeEditar(Rol.JEFE_DEPTO, 2L, 2L));
        assertFalse(CalendarioReglas.puedeEditar(Rol.JEFE_DEPTO, 2L, 1L));
        assertFalse(CalendarioReglas.puedeEditar(Rol.GERENCIA, 5L, 5L));
        assertFalse(CalendarioReglas.puedeEditar(Rol.CALIDAD, 6L, 6L));
    }

    @Test
    @DisplayName("Nombres de mes y validación de rango")
    void meses() {
        assertEquals("Enero", CalendarioReglas.nombreMes(1));
        assertEquals("Diciembre", CalendarioReglas.nombreMes(12));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarMes(0));
    }
}
