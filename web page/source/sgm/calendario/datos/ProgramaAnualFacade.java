package sgm.calendario.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.modelo.TipoPrograma;
import sgm.comun.datos.AbstractFacade;
import sgm.comun.modelo.Ejecutor;

@Stateless
public class ProgramaAnualFacade extends AbstractFacade<ProgramaAnual> {

    @PersistenceContext(unitName = "sigmaPU")
    private EntityManager em;

    public ProgramaAnualFacade() {
        super(ProgramaAnual.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public List<ProgramaAnual> delAnio(int anio, Long departamentoId, TipoPrograma tipo) {
        StringBuilder jpql = new StringBuilder("SELECT p FROM ProgramaAnual p WHERE p.anio = :anio");
        if (departamentoId != null) {
            jpql.append(" AND p.activo.departamento.id = :dep");
        }
        if (tipo != null) {
            jpql.append(" AND p.tipo = :tipo");
        }
        jpql.append(" ORDER BY p.activo.departamento.nombre, p.activo.codigoInterno, p.mes");
        TypedQuery<ProgramaAnual> q = em.createQuery(jpql.toString(), ProgramaAnual.class).setParameter("anio", anio);
        if (departamentoId != null) {
            q.setParameter("dep", departamentoId);
        }
        if (tipo != null) {
            q.setParameter("tipo", tipo);
        }
        return q.getResultList();
    }

    public ProgramaAnual buscar(Long activoId, int anio, TipoPrograma tipo) {
        List<ProgramaAnual> r = em.createQuery("SELECT p FROM ProgramaAnual p WHERE p.activo.id = :a "
                + "AND p.anio = :anio AND p.tipo = :t", ProgramaAnual.class)
                .setParameter("a", activoId).setParameter("anio", anio).setParameter("t", tipo).getResultList();
        return r.isEmpty() ? null : r.get(0);
    }

    /** Preventivos internos ya programados en el mes, sin contar el registro excluido. */
    public long cargaPreventivaInterna(int anio, int mes, Long excluirId) {
        return em.createQuery("SELECT COUNT(p) FROM ProgramaAnual p WHERE p.anio = :anio AND p.mes = :mes "
                + "AND p.tipo = :t AND p.ejecutor = :e AND p.id <> :id", Long.class)
                .setParameter("anio", anio).setParameter("mes", mes).setParameter("t", TipoPrograma.PREVENTIVO)
                .setParameter("e", Ejecutor.INTERNO).setParameter("id", excluirId == null ? -1L : excluirId).getSingleResult();
    }

    public List<Integer> anios() {
        return em.createQuery("SELECT DISTINCT p.anio FROM ProgramaAnual p ORDER BY p.anio", Integer.class)
                .getResultList();
    }

    /** Marca ligada a la solicitud, o null. */
    public ProgramaAnual porSolicitud(Long solicitudId) {
        List<ProgramaAnual> r = em.createQuery("SELECT p FROM ProgramaAnual p WHERE p.solicitud.id = :id",
                ProgramaAnual.class).setParameter("id", solicitudId).getResultList();
        return r.isEmpty() ? null : r.get(0);
    }

    /** Quita el enlace de la marca con la solicitud (antes de eliminar la solicitud) y lo escribe ya en la BD. */
    public void desligar(Long solicitudId) {
        ProgramaAnual p = porSolicitud(solicitudId);
        if (p != null) {
            p.setSolicitud(null);
            em.flush();
        }
    }
}
