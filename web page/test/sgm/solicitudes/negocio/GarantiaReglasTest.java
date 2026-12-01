package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;

@DisplayName("Garantía / póliza")
class GarantiaReglasTest {

    @Test
    @DisplayName("Sin garantía ni póliza, INTERNO se acepta sin excepción")
    void sinCobertura() {
        assertFalse(GarantiaReglas.validar(false, false, Ejecutor.INTERNO, false, null, Rol.JEFE_DEPTO));
    }

    @Test
    @DisplayName("Con garantía, EXTERNO siempre se acepta")
    void externoConGarantia() {
        assertFalse(GarantiaReglas.validar(true, false, Ejecutor.EXTERNO, false, null, Rol.TECNICO));
    }

    @Test
    @DisplayName("Con garantía o póliza, INTERNO sin excepción se rechaza")
    void internoSinExcepcion() {
        assertThrows(ReglaNegocioException.class,
                () -> GarantiaReglas.validar(true, false, Ejecutor.INTERNO, false, null, Rol.GERENCIA));
        assertThrows(ReglaNegocioException.class,
                () -> GarantiaReglas.validar(false, true, Ejecutor.INTERNO, false, null, Rol.ENCARGADO_MANT));
    }

    @Test
    @DisplayName("Solo Gerencia o Encargado autorizan la excepción, y con motivo")
    void excepcion() {
        assertTrue(GarantiaReglas.validar(true, false, Ejecutor.INTERNO, true, "Proveedor sin respuesta", Rol.GERENCIA));
        assertTrue(GarantiaReglas.validar(false, true, Ejecutor.INTERNO, true, "Urgente", Rol.ENCARGADO_MANT));
        assertThrows(ReglaNegocioException.class,
                () -> GarantiaReglas.validar(true, false, Ejecutor.INTERNO, true, "motivo", Rol.JEFE_DEPTO));
        assertThrows(ReglaNegocioException.class,
                () -> GarantiaReglas.validar(true, false, Ejecutor.INTERNO, true, " ", Rol.GERENCIA));
    }

    @Test
    @DisplayName("La garantía vence después de su fecha de fin")
    void vigencia() {
        LocalDate hoy = LocalDate.of(2026, 11, 30);
        assertTrue(GarantiaReglas.garantiaVigente(true, LocalDate.of(2027, 6, 30), hoy));
        assertTrue(GarantiaReglas.garantiaVigente(true, hoy, hoy));
        assertFalse(GarantiaReglas.garantiaVigente(true, LocalDate.of(2026, 11, 29), hoy));
        assertFalse(GarantiaReglas.garantiaVigente(false, null, hoy));
    }
}
