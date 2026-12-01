package sgm.activos.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.TipoActivo;
import sgm.comun.datos.AbstractFacade;

@Stateless
public class ActivoFacade extends AbstractFacade<Activo> {

    @PersistenceContext(unitName = "sigmaPU")
    private EntityManager em;

    public ActivoFacade() {
        super(Activo.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    /** Búsqueda por código interno, inventario, serie o nombre; filtros opcionales por tipo y departamento. */
    public List<Activo> buscar(String texto, TipoActivo tipo, Long departamentoId) {
        StringBuilder jpql = new StringBuilder("SELECT a FROM Activo a WHERE 1 = 1");
        boolean porTexto = texto != null && !texto.isBlank();
        if (porTexto) {
            jpql.append(" AND (LOWER(a.codigoInterno) LIKE :t OR LOWER(a.numeroInventario) LIKE :t"
                    + " OR LOWER(a.numeroSerie) LIKE :t OR LOWER(a.nombre) LIKE :t)");
        }
        if (tipo != null) {
            jpql.append(" AND a.tipo = :tipo");
        }
        if (departamentoId != null) {
            jpql.append(" AND a.departamento.id = :dep");
        }
        jpql.append(" ORDER BY a.codigoInterno");
        TypedQuery<Activo> q = em.createQuery(jpql.toString(), Activo.class);
        if (porTexto) {
            q.setParameter("t", "%" + texto.trim().toLowerCase() + "%");
        }
        if (tipo != null) {
            q.setParameter("tipo", tipo);
        }
        if (departamentoId != null) {
            q.setParameter("dep", departamentoId);
        }
        return q.getResultList();
    }

    public boolean existeCodigo(String codigo, Long excluirId) {
        // Se usa -1 como "sin exclusión" para no enviar parámetros nulos sin tipo a PostgreSQL.
        return em.createQuery("SELECT COUNT(a) FROM Activo a WHERE UPPER(a.codigoInterno) = :c AND a.id <> :id",
                Long.class).setParameter("c", codigo.toUpperCase())
                .setParameter("id", excluirId == null ? -1L : excluirId).getSingleResult() > 0;
    }
}
