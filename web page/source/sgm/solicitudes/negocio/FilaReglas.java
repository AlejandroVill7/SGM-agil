package sgm.solicitudes.negocio;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import sgm.solicitudes.modelo.Prioridad;

/**
 * Fila visible de mantenimiento: primero por prioridad (ALTA &gt; MEDIA &gt; BAJA) y, a igual
 * prioridad, la más antigua primero (fecha de solicitud). La clave (folio) solo desempata.
 */
public final class FilaReglas {

    private FilaReglas() {
    }

    public static <T> Comparator<T> comparador(Function<T, Prioridad> prioridad, Function<T, LocalDateTime> fecha,
            Function<T, String> clave) {
        return Comparator.<T, Integer>comparing(x -> rango(prioridad.apply(x)))
                .thenComparing(fecha, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(clave, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    /** ALTA=0, MEDIA=1, BAJA=2; sin prioridad va al final. */
    public static int rango(Prioridad p) {
        return p == null ? Integer.MAX_VALUE : p.ordinal();
    }

    public static <T> List<T> ordenar(Collection<T> elementos, Function<T, Prioridad> prioridad,
            Function<T, LocalDateTime> fecha, Function<T, String> clave) {
        List<T> copia = new ArrayList<>(elementos);
        copia.sort(comparador(prioridad, fecha, clave));
        return copia;
    }

    /** Posición (1..n) de cada clave (folio) en la fila. */
    public static <T> Map<String, Integer> posiciones(Collection<T> elementos, Function<T, Prioridad> prioridad,
            Function<T, LocalDateTime> fecha, Function<T, String> clave) {
        Map<String, Integer> pos = new LinkedHashMap<>();
        int i = 1;
        for (T t : ordenar(elementos, prioridad, fecha, clave)) {
            pos.put(clave.apply(t), i++);
        }
        return pos;
    }
}
