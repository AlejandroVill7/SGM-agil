package sgm.comun.datos;

import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * Arma una consulta JPQL con filtros opcionales: cada filtro se agrega solo si trae valor.
 * Evita repetir en cada Facade el "if (filtro) agrega condición … if (filtro) agrega parámetro".
 *
 * <pre>
 * new ConsultaConFiltros("SELECT a FROM Activo a")
 *         .si("a.tipo = :tipo", "tipo", tipo)
 *         .texto("LOWER(a.nombre) LIKE :t", "t", texto)
 *         .crear(em, "ORDER BY a.nombre", Activo.class)
 * </pre>
 */
public class ConsultaConFiltros {

    private final StringBuilder jpql;
    private final Map<String, Object> parametros = new LinkedHashMap<>();

    /** @param base el SELECT … FROM … (sin WHERE) */
    public ConsultaConFiltros(String base) {
        this.jpql = new StringBuilder(base).append(" WHERE 1 = 1");
    }

    /** Agrega la condición si el valor no es null. */
    public ConsultaConFiltros si(String condicion, String parametro, Object valor) {
        if (valor != null) {
            jpql.append(" AND ").append(condicion);
            parametros.put(parametro, valor);
        }
        return this;
    }

    /** Búsqueda por texto parcial sin distinguir mayúsculas: se ignora si el texto viene vacío. */
    public ConsultaConFiltros texto(String condicion, String parametro, String texto) {
        boolean conTexto = texto != null && !texto.isBlank();
        return si(condicion, parametro, conTexto ? "%" + texto.trim().toLowerCase() + "%" : null);
    }

    /** Crea la consulta con su orden (puede ser "") y le pone los parámetros usados. */
    public <T> TypedQuery<T> crear(EntityManager em, String orden, Class<T> tipo) {
        TypedQuery<T> q = em.createQuery(jpql + " " + orden, tipo);
        parametros.forEach(q::setParameter);
        return q;
    }
}
