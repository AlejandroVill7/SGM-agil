package sgm.solicitudes.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import sgm.comun.datos.AbstractFacade;
import sgm.solicitudes.modelo.EvidenciaMantenimiento;

/** Acceso a datos de las evidencias (fotos y documentos) de las solicitudes. */
@Stateless
public class EvidenciaFacade extends AbstractFacade<EvidenciaMantenimiento> {

    @PersistenceContext(unitName = "sigmaPU")
    private EntityManager em;

    public EvidenciaFacade() {
        super(EvidenciaMantenimiento.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    /** Evidencias de una solicitud, la más reciente primero. */
    public List<EvidenciaMantenimiento> deSolicitud(Long solicitudId) {
        return em.createQuery("SELECT e FROM EvidenciaMantenimiento e WHERE e.solicitud.id = :id "
                + "ORDER BY e.fecha DESC, e.id DESC", EvidenciaMantenimiento.class)
                .setParameter("id", solicitudId).getResultList();
    }

    /** Rutas de los archivos de una solicitud (para borrarlos del disco al eliminarla). */
    public List<String> rutasDeSolicitud(Long solicitudId) {
        return em.createQuery("SELECT e.rutaArchivo FROM EvidenciaMantenimiento e WHERE e.solicitud.id = :id",
                String.class).setParameter("id", solicitudId).getResultList();
    }
}
