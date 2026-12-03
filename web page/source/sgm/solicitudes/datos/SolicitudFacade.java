package sgm.solicitudes.datos;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import sgm.comun.datos.AbstractFacade;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;

@Stateless
public class SolicitudFacade extends AbstractFacade<SolicitudMantenimiento> {

    private static final List<EstadoSolicitud> ABIERTAS = List.of(EstadoSolicitud.PENDIENTE,
            EstadoSolicitud.EN_PROCESO, EstadoSolicitud.ESPERA_PROVEEDOR);

    @PersistenceContext(unitName = "sigmaPU")
    private EntityManager em;

    public SolicitudFacade() {
        super(SolicitudMantenimiento.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    /** Cuántas evidencias (archivos) tiene la solicitud. */
    public long contarEvidencias(Long solicitudId) {
        return em.createQuery("SELECT COUNT(e) FROM EvidenciaMantenimiento e WHERE e.solicitud.id = :id", Long.class)
                .setParameter("id", solicitudId).getSingleResult();
    }

    /** Borra las evidencias de una solicitud (se usa antes de eliminarla). */
    public int eliminarEvidencias(Long solicitudId) {
        return em.createQuery("DELETE FROM EvidenciaMantenimiento e WHERE e.solicitud.id = :id")
                .setParameter("id", solicitudId).executeUpdate();
    }

    /** true si el activo tiene otra solicitud (distinta de excluirId) en proceso o en espera de proveedor. */
    public boolean hayOtraEnCurso(Long activoId, Long excluirId) {
        return em.createQuery("SELECT COUNT(s) FROM SolicitudMantenimiento s WHERE s.activo.id = :a "
                + "AND s.id <> :id AND s.estado IN :e", Long.class)
                .setParameter("a", activoId).setParameter("id", excluirId)
                .setParameter("e", List.of(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.ESPERA_PROVEEDOR))
                .getSingleResult() > 0;
    }

    public List<SolicitudMantenimiento> abiertas() {
        return em.createQuery("SELECT s FROM SolicitudMantenimiento s WHERE s.estado IN :e",
                SolicitudMantenimiento.class).setParameter("e", ABIERTAS).getResultList();
    }

    /**
     * Búsqueda de la lista de solicitudes.
     *
     * @param folio parte del folio (sin distinguir mayúsculas); si se indica, no se aplica "solo abiertas"
     *              para que también aparezcan las cerradas
     */
    public List<SolicitudMantenimiento> buscar(String folio, EstadoSolicitud estado, Prioridad prioridad,
            Long departamentoId, boolean soloAbiertas) {
        boolean porFolio = folio != null && !folio.isBlank();
        boolean filtrarAbiertas = soloAbiertas && !porFolio;
        StringBuilder jpql = new StringBuilder("SELECT s FROM SolicitudMantenimiento s WHERE 1 = 1");
        if (porFolio) {
            jpql.append(" AND LOWER(s.folio) LIKE :folio");
        }
        if (estado != null) {
            jpql.append(" AND s.estado = :estado");
        } else if (filtrarAbiertas) {
            jpql.append(" AND s.estado IN :abiertas");
        }
        if (prioridad != null) {
            jpql.append(" AND s.prioridad = :prioridad");
        }
        if (departamentoId != null) {
            jpql.append(" AND s.departamento.id = :dep");
        }
        jpql.append(" ORDER BY s.fechaSolicitud DESC, s.id DESC");
        TypedQuery<SolicitudMantenimiento> q = em.createQuery(jpql.toString(), SolicitudMantenimiento.class);
        if (porFolio) {
            q.setParameter("folio", "%" + folio.trim().toLowerCase() + "%");
        }
        if (estado != null) {
            q.setParameter("estado", estado);
        } else if (filtrarAbiertas) {
            q.setParameter("abiertas", ABIERTAS);
        }
        if (prioridad != null) {
            q.setParameter("prioridad", prioridad);
        }
        if (departamentoId != null) {
            q.setParameter("dep", departamentoId);
        }
        return q.getResultList();
    }

    public Map<EstadoSolicitud, Long> conteoPorEstado() {
        Map<EstadoSolicitud, Long> conteo = new EnumMap<>(EstadoSolicitud.class);
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            conteo.put(e, 0L);
        }
        for (Object[] fila : em.createQuery("SELECT s.estado, COUNT(s) FROM SolicitudMantenimiento s GROUP BY s.estado",
                Object[].class).getResultList()) {
            conteo.put((EstadoSolicitud) fila[0], (Long) fila[1]);
        }
        return conteo;
    }

    /** Solicitudes en las que participa el usuario (solicitante o técnico asignado). */
    public List<SolicitudMantenimiento> deUsuario(Long usuarioId) {
        return em.createQuery("SELECT s FROM SolicitudMantenimiento s LEFT JOIN s.tecnico t "
                + "WHERE s.solicitante.id = :u OR t.id = :u ORDER BY s.fechaSolicitud DESC", SolicitudMantenimiento.class)
                .setParameter("u", usuarioId).getResultList();
    }
}
