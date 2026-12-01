package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.comun.ReglaNegocioException;

@DisplayName("Folio SM-AAAA-NNNN")
class FolioReglasTest {

    @Test
    @DisplayName("Formatea año y consecutivo con ceros a la izquierda")
    void formatea() {
        assertEquals("SM-2026-0001", FolioReglas.formatear(2026, 1));
        assertEquals("SM-2026-0042", FolioReglas.formatear(2026, 42));
        assertEquals("SM-2027-9999", FolioReglas.formatear(2027, 9999));
    }

    @Test
    @DisplayName("El primer folio del año es 1 y luego máximo + 1")
    void siguienteConsecutivo() {
        assertEquals(1, FolioReglas.siguienteConsecutivo(null));
        assertEquals(8, FolioReglas.siguienteConsecutivo(7));
    }

    @Test
    @DisplayName("Rechaza consecutivos fuera de rango y agotamiento de folios")
    void fueraDeRango() {
        assertThrows(ReglaNegocioException.class, () -> FolioReglas.formatear(2026, 0));
        assertThrows(ReglaNegocioException.class, () -> FolioReglas.formatear(2026, 10000));
        assertThrows(ReglaNegocioException.class, () -> FolioReglas.siguienteConsecutivo(9999));
    }

    @Test
    @DisplayName("Valida y descompone folios")
    void validaYDescompone() {
        assertTrue(FolioReglas.esValido("SM-2026-0007"));
        assertFalse(FolioReglas.esValido("SM-26-7"));
        assertFalse(FolioReglas.esValido(null));
        assertArrayEquals(new int[]{2026, 7}, FolioReglas.descomponer("SM-2026-0007"));
        assertThrows(ReglaNegocioException.class, () -> FolioReglas.descomponer("XX-2026-0007"));
    }
}
