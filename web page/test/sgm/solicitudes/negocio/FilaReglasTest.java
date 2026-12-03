package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.solicitudes.modelo.Prioridad;

@DisplayName("Fila visible de mantenimiento")
class FilaReglasTest {

    record S(String folio, Prioridad prioridad, LocalDateTime fecha) {
    }

    private static LocalDateTime dia(int d) {
        return LocalDateTime.of(2026, 11, d, 9, 0);
    }

    // El folio (UUID) es aleatorio: no influye en el orden salvo para desempatar.
    private final List<S> abiertas = List.of(
            new S("ffff-media-18", Prioridad.MEDIA, dia(18)),
            new S("aaaa-media-25", Prioridad.MEDIA, dia(25)),
            new S("cccc-alta-20", Prioridad.ALTA, dia(20)),
            new S("0000-baja-21", Prioridad.BAJA, dia(21)),
            new S("eeee-alta-10", Prioridad.ALTA, dia(10)));

    @Test
    @DisplayName("Ordena por prioridad ALTA > MEDIA > BAJA y luego la más antigua primero")
    void orden() {
        List<S> fila = FilaReglas.ordenar(abiertas, S::prioridad, S::fecha, S::folio);
        assertEquals(List.of("eeee-alta-10", "cccc-alta-20", "ffff-media-18", "aaaa-media-25", "0000-baja-21"),
                fila.stream().map(S::folio).toList());
    }

    @Test
    @DisplayName("Asigna posiciones 1..n")
    void posiciones() {
        Map<String, Integer> pos = FilaReglas.posiciones(abiertas, S::prioridad, S::fecha, S::folio);
        assertEquals(1, pos.get("eeee-alta-10"));
        assertEquals(3, pos.get("ffff-media-18"));
        assertEquals(5, pos.get("0000-baja-21"));
        assertEquals(5, pos.size());
    }

    @Test
    @DisplayName("A igual prioridad y fecha desempata el folio; la lista original no se modifica")
    void desempate() {
        List<S> fila = FilaReglas.ordenar(List.of(new S("b", Prioridad.MEDIA, dia(1)),
                new S("a", Prioridad.MEDIA, dia(1))), S::prioridad, S::fecha, S::folio);
        assertEquals("a", fila.get(0).folio());
        assertEquals("ffff-media-18", abiertas.get(0).folio());
    }
}
