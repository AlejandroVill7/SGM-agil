package sgm.calendario.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.YearMonth;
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
    @DisplayName("La advertencia de saturación dice cuántos quedan y sugiere meses con menos carga")
    void advertenciaConSugerencia() {
        long[] carga = {0, 2, 1, 0, 4, 0, 0, 0, 5, 3, 3, 3};
        String adv = CalendarioReglas.advertenciaSaturacion(4, 5, TipoPrograma.PREVENTIVO, Ejecutor.INTERNO, carga);
        assertTrue(adv.contains("Mayo"));
        assertTrue(adv.contains("ahora son 5"));
        assertTrue(adv.contains("Enero (0), Abril (0) o Junio (0)"));
    }

    @Test
    @DisplayName("Meses con menos carga: excluye el mes elegido y los saturados")
    void mesesConMenosCarga() {
        long[] carga = {4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 2, 1};
        assertEquals("Diciembre (1) o Noviembre (2)", CalendarioReglas.mesesConMenosCarga(carga, 1, 3));
        assertEquals("Noviembre (2)", CalendarioReglas.mesesConMenosCarga(carga, 12, 3));
        assertEquals("", CalendarioReglas.mesesConMenosCarga(carga, 12, 0));
    }

    @Test
    @DisplayName("No se marca como realizado en un mes que todavía no llega")
    void mesRealNoFuturo() {
        YearMonth hoy = YearMonth.of(2026, 12);
        assertDoesNotThrow(() -> CalendarioReglas.validarMesRealNoFuturo(2026, 12, hoy));
        assertDoesNotThrow(() -> CalendarioReglas.validarMesRealNoFuturo(2026, 1, hoy));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarMesRealNoFuturo(2027, 1, hoy));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarMesRealNoFuturo(2026, 13, hoy));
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

    @Test
    @DisplayName("La fecha programada debe caer en el año de la marca")
    void fechaEnAnio() {
        assertDoesNotThrow(() -> CalendarioReglas.validarFechaEnAnio(LocalDate.of(2026, 3, 12), 2026));
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> CalendarioReglas.validarFechaEnAnio(LocalDate.of(2027, 1, 5), 2026));
        assertTrue(e.getMessage().contains("2026"));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.validarFechaEnAnio(null, 2026));
    }

    @Test
    @DisplayName("Al mover de mes la fecha conserva el día (o el último día del mes)")
    void moverAlMes() {
        assertEquals(LocalDate.of(2026, 7, 12), CalendarioReglas.moverAlMes(LocalDate.of(2026, 3, 12), 2026, 7));
        assertEquals(LocalDate.of(2026, 4, 30), CalendarioReglas.moverAlMes(LocalDate.of(2026, 3, 31), 2026, 4));
        assertEquals(LocalDate.of(2026, 2, 28), CalendarioReglas.moverAlMes(LocalDate.of(2026, 1, 30), 2026, 2));
        assertThrows(ReglaNegocioException.class, () -> CalendarioReglas.moverAlMes(LocalDate.of(2026, 1, 1), 2026, 13));
    }
}
