package sgm.activos.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.TipoActivo;
import sgm.comun.datos.AbstractFacade;
import sgm.comun.datos.ConsultaConFiltros;

@Stateless
public class ActivoFacade extends AbstractFacade<Activo> {

    public ActivoFacade() {
        super(Activo.class);
    }

    /** Búsqueda por código interno, inventario, serie o nombre; filtros opcionales por tipo y departamento. */
    public List<Activo> buscar(String texto, TipoActivo tipo, Long departamentoId) {
        return new ConsultaConFiltros("SELECT a FROM Activo a")
                .texto("(LOWER(a.codigoInterno) LIKE :t OR LOWER(a.numeroInventario) LIKE :t"
                        + " OR LOWER(a.numeroSerie) LIKE :t OR LOWER(a.nombre) LIKE :t)", "t", texto)
                .si("a.tipo = :tipo", "tipo", tipo)
                .si("a.departamento.id = :dep", "dep", departamentoId)
                .crear(em, "ORDER BY a.codigoInterno", Activo.class)
                .getResultList();
    }

    /** true si otro activo (distinto de excluirId) ya usa ese código interno. */
    public boolean existeCodigo(String codigo, Long excluirId) {
        return em.createQuery("SELECT COUNT(a) FROM Activo a WHERE UPPER(a.codigoInterno) = :c AND a.id <> :id",
                        Long.class)
                .setParameter("c", codigo.toUpperCase())
                .setParameter("id", idExcluido(excluirId))
                .getSingleResult() > 0;
    }
}
