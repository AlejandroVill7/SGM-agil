package sgm.comun.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import sgm.comun.modelo.Bitacora;

/** Acceso a la bitácora. No ofrece modificación: la tabla es inmutable (trigger en BD). */
@Stateless
public class BitacoraFacade extends AbstractFacade<Bitacora> {

    @PersistenceContext(unitName = "sigmaPU")
    private EntityManager em;

    public BitacoraFacade() {
        super(Bitacora.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    @Override
    public Bitacora edit(Bitacora entity) {
        throw new UnsupportedOperationException("La bitácora es inmutable");
    }

    @Override
    public void remove(Bitacora entity) {
        throw new UnsupportedOperationException("La bitácora es inmutable");
    }

    /** Una página de registros que coinciden con el filtro, del más reciente al más antiguo. */
    public List<Bitacora> buscar(String entidad, String texto, int inicio, int cantidad) {
        return consulta("SELECT b", entidad, texto, " ORDER BY b.fecha DESC, b.id DESC", Bitacora.class)
                .setFirstResult(inicio)
                .setMaxResults(cantidad)
                .getResultList();
    }

    /** Cuántos registros coinciden con el filtro (para saber cuántas páginas hay). */
    public long contar(String entidad, String texto) {
        return consulta("SELECT COUNT(b)", entidad, texto, "", Long.class).getSingleResult();
    }

    /** Arma la consulta con los filtros opcionales; la usan buscar y contar para filtrar igual. */
    private <T> TypedQuery<T> consulta(String select, String entidad, String texto, String orden, Class<T> tipo) {
        StringBuilder jpql = new StringBuilder(select).append(" FROM Bitacora b LEFT JOIN b.usuario u WHERE 1 = 1");
        boolean porEntidad = entidad != null && !entidad.isBlank();
        boolean porTexto = texto != null && !texto.isBlank();
        if (porEntidad) {
            jpql.append(" AND b.entidad = :entidad");
        }
        if (porTexto) {
            jpql.append(" AND (LOWER(b.accion) LIKE :t OR LOWER(b.detalle) LIKE :t OR LOWER(u.nombre) LIKE :t)");
        }
        jpql.append(orden);
        TypedQuery<T> q = em.createQuery(jpql.toString(), tipo);
        if (porEntidad) {
            q.setParameter("entidad", entidad);
        }
        if (porTexto) {
            q.setParameter("t", "%" + texto.trim().toLowerCase() + "%");
        }
        return q;
    }

    public List<Bitacora> porEntidad(String entidad, Long entidadId) {
        return em.createQuery("SELECT b FROM Bitacora b WHERE b.entidad = :e AND b.entidadId = :id "
                + "ORDER BY b.fecha DESC, b.id DESC", Bitacora.class)
                .setParameter("e", entidad).setParameter("id", entidadId).getResultList();
    }

    public List<String> entidades() {
        return em.createQuery("SELECT DISTINCT b.entidad FROM Bitacora b ORDER BY b.entidad", String.class)
                .getResultList();
    }
}
