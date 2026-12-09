package sgm.solicitudes.datos;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import jakarta.ejb.Stateless;
import sgm.comun.datos.AbstractFacade;
import sgm.comun.datos.ConsultaConFiltros;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;

@Stateless
public class SolicitudFacade extends AbstractFacade<SolicitudMantenimiento> {

    private static final List<EstadoSolicitud> ABIERTAS = List.of(EstadoSolicitud.PENDIENTE,
            EstadoSolicitud.EN_PROCESO, EstadoSolicitud.ESPERA_PROVEEDOR);

    private static final List<EstadoSolicitud> EN_CURSO = List.of(EstadoSolicitud.EN_PROCESO,
            EstadoSolicitud.ESPERA_PROVEEDOR);

    public SolicitudFacade() {
        super(SolicitudMantenimiento.class);
    }

    /** Cuántas evidencias (archivos) tiene la solicitud. */
    public long contarEvidencias(Long solicitudId) {
        return em.createQuery("SELECT COUNT(e) FROM EvidenciaMantenimiento e WHERE e.solicitud.id = :id", Long.class)
                .setParameter("id", solicitudId)
                .getSingleResult();
    }

    /** Borra las evidencias de una solicitud (se usa antes de eliminarla). */
    public int eliminarEvidencias(Long solicitudId) {
        return em.createQuery("DELETE FROM EvidenciaMantenimiento e WHERE e.solicitud.id = :id")
                .setParameter("id", solicitudId)
                .executeUpdate();
    }

    /** true si el activo tiene otra solicitud (distinta de excluirId) en proceso o en espera de proveedor. */
    public boolean hayOtraEnCurso(Long activoId, Long excluirId) {
        return em.createQuery("SELECT COUNT(s) FROM SolicitudMantenimiento s WHERE s.activo.id = :a "
                        + "AND s.id <> :id AND s.estado IN :e", Long.class)
                .setParameter("a", activoId)
                .setParameter("id", excluirId)
                .setParameter("e", EN_CURSO)
                .getSingleResult() > 0;
    }

    public List<SolicitudMantenimiento> abiertas() {
        return em.createQuery("SELECT s FROM SolicitudMantenimiento s WHERE s.estado IN :e",
                        SolicitudMantenimiento.class)
                .setParameter("e", ABIERTAS)
                .getResultList();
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
        boolean filtrarAbiertas = soloAbiertas && !porFolio && estado == null;
        return new ConsultaConFiltros("SELECT s FROM SolicitudMantenimiento s")
                .texto("LOWER(s.folio) LIKE :folio", "folio", folio)
                .si("s.estado = :estado", "estado", estado)
                .si("s.estado IN :abiertas", "abiertas", filtrarAbiertas ? ABIERTAS : null)
                .si("s.prioridad = :prioridad", "prioridad", prioridad)
                .si("s.departamento.id = :dep", "dep", departamentoId)
                .crear(em, "ORDER BY s.fechaSolicitud DESC, s.id DESC", SolicitudMantenimiento.class)
                .getResultList();
    }

    /** Cuántas solicitudes hay de cada estado (los estados sin solicitudes quedan en 0). */
    public Map<EstadoSolicitud, Long> conteoPorEstado() {
        Map<EstadoSolicitud, Long> conteo = new EnumMap<>(EstadoSolicitud.class);
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            conteo.put(e, 0L);
        }
        List<Object[]> filas = em.createQuery("SELECT s.estado, COUNT(s) FROM SolicitudMantenimiento s "
                + "GROUP BY s.estado", Object[].class).getResultList();
        for (Object[] fila : filas) {
            conteo.put((EstadoSolicitud) fila[0], (Long) fila[1]);
        }
        return conteo;
    }

    /** Solicitudes en las que participa el usuario (solicitante o técnico asignado). */
    public List<SolicitudMantenimiento> deUsuario(Long usuarioId) {
        return em.createQuery("SELECT s FROM SolicitudMantenimiento s LEFT JOIN s.tecnico t "
                        + "WHERE s.solicitante.id = :u OR t.id = :u ORDER BY s.fechaSolicitud DESC",
                        SolicitudMantenimiento.class)
                .setParameter("u", usuarioId)
                .getResultList();
    }
}
