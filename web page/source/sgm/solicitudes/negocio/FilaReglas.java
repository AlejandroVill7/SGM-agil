package sgm.solicitudes.negocio;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import sgm.solicitudes.modelo.Prioridad;

/** Fila visible de mantenimiento: prioridad (ALTA &gt; MEDIA &gt; BAJA) y luego folio. */
public final class FilaReglas {

    private FilaReglas() {
    }

    public static <T> Comparator<T> comparador(Function<T, Prioridad> prioridad, Function<T, String> folio) {
        return Comparator.<T, Integer>comparing(x -> rango(prioridad.apply(x)))
                .thenComparing(x -> folio.apply(x) == null ? "" : folio.apply(x));
    }

    /** ALTA=0, MEDIA=1, BAJA=2; sin prioridad va al final. */
    public static int rango(Prioridad p) {
        return p == null ? Integer.MAX_VALUE : p.ordinal();
    }

    public static <T> List<T> ordenar(Collection<T> elementos, Function<T, Prioridad> prioridad,
            Function<T, String> folio) {
        List<T> copia = new ArrayList<>(elementos);
        copia.sort(comparador(prioridad, folio));
        return copia;
    }

    /** Posición (1..n) de cada folio en la fila. */
    public static <T> Map<String, Integer> posiciones(Collection<T> elementos, Function<T, Prioridad> prioridad,
            Function<T, String> folio) {
        Map<String, Integer> pos = new LinkedHashMap<>();
        int i = 1;
        for (T t : ordenar(elementos, prioridad, folio)) {
            pos.put(folio.apply(t), i++);
        }
        return pos;
    }
}
