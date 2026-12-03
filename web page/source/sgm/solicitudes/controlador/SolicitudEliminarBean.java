package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.SolicitudReglas;
import sgm.solicitudes.negocio.SolicitudService;

/**
 * CRUD de solicitudes — ELIMINAR, con modal de confirmación (componentes/modalEliminarSolicitud.xhtml).
 * El modal se abre con {@code ?eliminar=ID} en la lista o en el detalle y muestra qué se va a borrar
 * antes de confirmar. Solo Gerencia y el Encargado de mantenimiento pueden eliminar.
 */
@Named
@ViewScoped
public class SolicitudEliminarBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private SolicitudService solicitudService;

    @Inject
    private SesionBean sesion;

    /** Parámetro de la URL: id de la solicitud a eliminar. */
    private Long eliminar;

    // Lo que muestra el modal
    private SolicitudMantenimiento solicitud;
    private long evidencias;
    private boolean liberaActivo;

    /** viewAction: carga la solicitud y comprueba el permiso antes de mostrar el modal. */
    public void preparar() {
        if (eliminar == null) {
            return;
        }
        if (!SolicitudReglas.puedeEliminar(sesion.getRol())) {
            FacesUtil.error("Solo Gerencia o el Encargado de mantenimiento pueden eliminar solicitudes.");
            eliminar = null;
            return;
        }
        solicitud = solicitudService.obtener(eliminar);
        if (solicitud == null) {
            FacesUtil.error("La solicitud no existe o ya fue eliminada.");
            eliminar = null;
            return;
        }
        evidencias = solicitudService.contarEvidencias(eliminar);
        liberaActivo = solicitudService.liberaActivoAlEliminar(solicitud);
    }

    /** Botón "Sí, eliminar": borra y vuelve a la lista con el mensaje. */
    public String confirmar() {
        try {
            String folio = solicitudService.eliminar(eliminar, sesion.getUsuarioId());
            FacesUtil.info("Solicitud " + folio + " eliminada.");
            FacesUtil.conservarMensajes();
            return "/vistas/solicitudes/lista?faces-redirect=true";
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public boolean isAbierto() {
        return eliminar != null && solicitud != null;
    }

    public Long getEliminar() { return eliminar; }
    public void setEliminar(Long eliminar) { this.eliminar = eliminar; }
    public SolicitudMantenimiento getSolicitud() { return solicitud; }
    public long getEvidencias() { return evidencias; }
    public boolean isLiberaActivo() { return liberaActivo; }
}
