package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Folio UUID")
class FolioReglasTest {

    @Test
    @DisplayName("Genera UUID válidos y distintos")
    void generaUuidValidos() {
        Set<String> folios = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String f = FolioReglas.nuevo();
            assertTrue(FolioReglas.esValido(f), f);
            folios.add(f);
        }
        assertEquals(1000, folios.size());
    }

    @Test
    @DisplayName("Valida el formato")
    void valida() {
        assertTrue(FolioReglas.esValido("3f2a9c1e-7b4d-4e21-9a0c-5d8e6f1b2a37"));
        assertFalse(FolioReglas.esValido("SM-2026-0001"));
        assertFalse(FolioReglas.esValido("3F2A9C1E-7B4D-4E21-9A0C-5D8E6F1B2A37"));   // se guarda en minúsculas
        assertFalse(FolioReglas.esValido(null));
    }

    @Test
    @DisplayName("La forma corta son los primeros 8 caracteres en mayúsculas")
    void corto() {
        assertEquals("3F2A9C1E", FolioReglas.corto("3f2a9c1e-7b4d-4e21-9a0c-5d8e6f1b2a37"));
        assertEquals("", FolioReglas.corto(null));
    }
}
