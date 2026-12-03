package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import sgm.activos.modelo.Activo;
import sgm.activos.negocio.ActivoService;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoSolicitud;
import sgm.solicitudes.negocio.SolicitudReglas;
import sgm.solicitudes.negocio.SolicitudService;

/**
 * CRUD de solicitudes — CREAR y EDITAR, en el panel deslizable (componentes/panelSolicitud.xhtml).
 * El panel se incluye en la lista y en el detalle y se abre con parámetros de la URL:
 * <ul>
 *   <li>{@code ?nueva=true} (y opcional {@code &activoId=N}) → nueva solicitud.</li>
 *   <li>{@code ?editar=ID} → editar la solicitud ID (solo Pendiente; solicitante, Gerencia o Encargado).</li>
 * </ul>
 */
@Named
@ViewScoped
public class SolicitudFormBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private SolicitudService solicitudService;

    @EJB
    private ActivoService activoService;

    @Inject
    private SesionBean sesion;

    // Parámetros de la URL
    private boolean nueva;
    private Long editar;

    // Campos del formulario
    private Long activoId;
    private TipoSolicitud tipo = TipoSolicitud.CORRECTIVO;
    private Prioridad prioridad = Prioridad.MEDIA;
    private Ejecutor ejecutor = Ejecutor.INTERNO;
    private String descripcion;
    private boolean excepcion;
    private String motivoExcepcion;

    // Solo para mostrar en el título al editar
    private String folioCorto;

    /** viewAction: si se pidió editar, carga los datos de la solicitud en el formulario. */
    public void preparar() {
        if (editar == null) {
            return;
        }
        SolicitudMantenimiento s = solicitudService.obtener(editar);
        if (s == null) {
            FacesUtil.error("La solicitud no existe o ya fue eliminada.");
            editar = null;
            return;
        }
        boolean esSolicitante = s.getSolicitante().getId().equals(sesion.getUsuarioId());
        if (!SolicitudReglas.puedeEditar(sesion.getRol(), esSolicitante, s.getEstado())) {
            FacesUtil.error("La solicitud " + s.getFolioCorto() + " ya no se puede editar: solo mientras está "
                    + "Pendiente, y solo el solicitante, Gerencia o el Encargado de mantenimiento.");
            editar = null;
            return;
        }
        folioCorto = s.getFolioCorto();
        activoId = s.getActivo().getId();
        tipo = s.getTipo();
        prioridad = s.getPrioridad();
        ejecutor = s.getEjecutor();
        descripcion = s.getDescripcion();
        excepcion = s.isExcepcionGarantia();
        motivoExcepcion = s.getMotivoExcepcion();
    }

    /** Registrar (nueva) o Guardar cambios (edición). */
    public String guardar() {
        try {
            if (isEdicion()) {
                SolicitudMantenimiento s = solicitudService.editar(editar, activoId, tipo, ejecutor, descripcion,
                        excepcion, motivoExcepcion, sesion.getUsuarioId());
                FacesUtil.info("Solicitud " + s.getFolioCorto() + " actualizada.");
                FacesUtil.conservarMensajes();
                return volver();
            }
            SolicitudMantenimiento s = solicitudService.crear(activoId, tipo, prioridad, ejecutor, descripcion,
                    excepcion, motivoExcepcion, sesion.getUsuarioId());
            Integer pos = solicitudService.posicionesEnFila().get(s.getFolio());
            FacesUtil.info("Solicitud " + s.getFolioCorto() + " registrada. Posición en la fila: " + pos + ".");
            FacesUtil.conservarMensajes();
            return "/vistas/solicitudes/lista?faces-redirect=true";
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    /** Después de editar se vuelve a la página donde se abrió el panel (detalle o lista). */
    private String volver() {
        String vista = FacesContext.getCurrentInstance().getViewRoot().getViewId();
        return vista.endsWith("/detalle.xhtml")
                ? "/vistas/solicitudes/detalle?faces-redirect=true&id=" + editar
                : "/vistas/solicitudes/lista?faces-redirect=true";
    }

    // ---------- Estado del panel ----------

    public boolean isAbierto() {
        return isEdicion() || (nueva && sesion.isPuedeCrearSolicitud());
    }

    public boolean isEdicion() {
        return editar != null;
    }

    // ---------- Combos ----------

    /** Activos para el paso 1; indica si tienen garantía o póliza (obligan a ejecutor Externo). */
    public List<SelectItem> getActivosSeleccionables() {
        List<SelectItem> items = new ArrayList<>();
        for (Activo a : activoService.listar()) {
            String nota = a.isGarantiaVigente() ? " [garantía vigente]" : a.isPolizaActiva() ? " [póliza activa]" : "";
            items.add(new SelectItem(a.getId(), a.getEtiqueta() + " (" + a.getDepartamento().getClave() + ")" + nota));
        }
        return items;
    }

    public TipoSolicitud[] getTipos() { return TipoSolicitud.values(); }
    public Prioridad[] getPrioridades() { return Prioridad.values(); }
    public Ejecutor[] getEjecutores() { return Ejecutor.values(); }

    // ---------- Getters y setters ----------

    public boolean isNueva() { return nueva; }
    public void setNueva(boolean nueva) { this.nueva = nueva; }
    public Long getEditar() { return editar; }
    public void setEditar(Long editar) { this.editar = editar; }
    public String getFolioCorto() { return folioCorto; }
    public Long getActivoId() { return activoId; }
    public void setActivoId(Long activoId) { this.activoId = activoId; }
    public TipoSolicitud getTipo() { return tipo; }
    public void setTipo(TipoSolicitud tipo) { this.tipo = tipo; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public Ejecutor getEjecutor() { return ejecutor; }
    public void setEjecutor(Ejecutor ejecutor) { this.ejecutor = ejecutor; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public boolean isExcepcion() { return excepcion; }
    public void setExcepcion(boolean excepcion) { this.excepcion = excepcion; }
    public String getMotivoExcepcion() { return motivoExcepcion; }
    public void setMotivoExcepcion(String motivoExcepcion) { this.motivoExcepcion = motivoExcepcion; }
}
