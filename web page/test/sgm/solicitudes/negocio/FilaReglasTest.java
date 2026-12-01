package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.solicitudes.modelo.Prioridad;

@DisplayName("Fila visible de mantenimiento")
class FilaReglasTest {

    record S(String folio, Prioridad prioridad) {
    }

    private final List<S> abiertas = List.of(
            new S("SM-2026-0003", Prioridad.MEDIA),
            new S("SM-2026-0007", Prioridad.MEDIA),
            new S("SM-2026-0004", Prioridad.ALTA),
            new S("SM-2026-0005", Prioridad.BAJA),
            new S("SM-2026-0002", Prioridad.ALTA));

    @Test
    @DisplayName("Ordena por prioridad ALTA > MEDIA > BAJA y luego por folio")
    void orden() {
        List<S> fila = FilaReglas.ordenar(abiertas, S::prioridad, S::folio);
        assertEquals(List.of("SM-2026-0002", "SM-2026-0004", "SM-2026-0003", "SM-2026-0007", "SM-2026-0005"),
                fila.stream().map(S::folio).toList());
    }

    @Test
    @DisplayName("Asigna posiciones 1..n")
    void posiciones() {
        Map<String, Integer> pos = FilaReglas.posiciones(abiertas, S::prioridad, S::folio);
        assertEquals(1, pos.get("SM-2026-0002"));
        assertEquals(3, pos.get("SM-2026-0003"));
        assertEquals(5, pos.get("SM-2026-0005"));
        assertEquals(5, pos.size());
    }

    @Test
    @DisplayName("Un folio de año anterior va antes a igual prioridad; la lista original no se modifica")
    void folioAnioAnterior() {
        List<S> fila = FilaReglas.ordenar(List.of(new S("SM-2026-0001", Prioridad.MEDIA),
                new S("SM-2025-0120", Prioridad.MEDIA)), S::prioridad, S::folio);
        assertEquals("SM-2025-0120", fila.get(0).folio());
        assertEquals("SM-2026-0003", abiertas.get(0).folio());
    }
}
