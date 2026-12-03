package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import sgm.comun.modelo.Bitacora;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.CalidadReglas;
import sgm.solicitudes.negocio.SolicitudReglas;
import sgm.solicitudes.negocio.SolicitudService;

/**
 * CRUD de solicitudes — VER (vistas/solicitudes/detalle.xhtml?id=N):
 * datos, historial y las acciones del ciclo de vida (estado, técnico, prioridad, ejecutor),
 * Editar abre el panel deslizable ({@link SolicitudFormBean}) y Eliminar el modal ({@link SolicitudEliminarBean}).
 */
@Named
@ViewScoped
public class SolicitudDetalleBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private SolicitudService solicitudService;

    @EJB
    private BitacoraService bitacoraService;

    @Inject
    private SesionBean sesion;

    private Long id;
    private SolicitudMantenimiento solicitud;
    private List<Bitacora> historial;
    private Map<String, Integer> posiciones;

    // Formularios de acciones
    private boolean firmar;               // parámetro ?firmar=true: abre el pop-up de firma de calidad
    private String firmaPng;               // firma dibujada (data URL PNG), la llena firma.js
    private String observacionesCalidad;
    private EstadoSolicitud nuevoEstado;
    private String trabajoRealizado;
    private Long tecnicoId;
    private Prioridad nuevaPrioridad;
    private String motivoPrioridad;
    private Ejecutor nuevoEjecutor;
    private boolean excepcion;
    private String motivoExcepcion;

    /** viewAction: carga la solicitud; si no existe vuelve a la lista. */
    public String cargar() {
        solicitud = id == null ? null : solicitudService.obtener(id);
        if (solicitud == null) {
            FacesUtil.error("La solicitud no existe o ya fue eliminada.");
            FacesUtil.conservarMensajes();
            return "/vistas/solicitudes/lista?faces-redirect=true";
        }
        historial = bitacoraService.listarPorEntidad(BitacoraService.ENT_SOLICITUD, id);
        posiciones = solicitudService.posicionesEnFila();
        nuevaPrioridad = solicitud.getPrioridad();
        nuevoEjecutor = solicitud.getEjecutor();
        tecnicoId = solicitud.getTecnico() == null ? null : solicitud.getTecnico().getId();
        trabajoRealizado = solicitud.getTrabajoRealizado();
        return null;
    }

    // ---------- Acciones del ciclo de vida ----------

    /** Calidad confirma el pop-up: guarda la firma dibujada y vuelve al detalle (sin el pop-up). */
    public String validarCalidad() {
        try {
            solicitudService.validarCalidad(id, firmaPng, observacionesCalidad, sesion.getUsuarioId());
            return recargar("Validación de calidad firmada.");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            firmaPng = null;   // el recuadro vuelve en blanco: hay que dibujar otra vez
            return null;
        }
    }

    /** El pop-up solo se abre con ?firmar=true y si el usuario puede validar. */
    public boolean isFirmando() {
        return firmar && isPuedeValidarCalidad();
    }

    public boolean isPuedeValidarCalidad() {
        return solicitud != null && CalidadReglas.puedeValidar(sesion.getRol(), solicitud.getActivo().isImpactaCalidad(),
                solicitud.getEstado(), solicitud.isValidadaCalidad());
    }

    /** Badge «Pendiente de calidad»: solo en solicitudes abiertas (las ya cerradas no esperan nada). */
    public boolean isPendienteCalidad() {
        return solicitud != null && solicitud.isAbierta() && CalidadReglas.requiereValidacion(solicitud.getActivo().isImpactaCalidad(),
                solicitud.isValidadaCalidad());
    }

    public boolean isAvisoCalidad() {
        return isPendienteCalidad() && esGestor() && (solicitud.getEstado() == EstadoSolicitud.EN_PROCESO
                || solicitud.getEstado() == EstadoSolicitud.ESPERA_PROVEEDOR);
    }

    public String getFirmaCalidadCorta() {
        return solicitud == null ? "" : CalidadReglas.firmaCorta(solicitud.getCalidadFirma());
    }

    /** Firma dibujada lista para un {@code <img src>}; null si la validación no tiene imagen. */
    public String getFirmaCalidadImagen() {
        byte[] png = solicitud == null ? null : solicitud.getCalidadFirmaImagen();
        return png == null ? null : "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
    }

    public boolean isFirmar() { return firmar; }
    public void setFirmar(boolean firmar) { this.firmar = firmar; }
    public String getFirmaPng() { return firmaPng; }
    public void setFirmaPng(String firmaPng) { this.firmaPng = firmaPng; }
    public String getObservacionesCalidad() { return observacionesCalidad; }
    public void setObservacionesCalidad(String observaciones) { this.observacionesCalidad = observaciones; }

    public String cambiarEstado() {
        try {
            SolicitudMantenimiento s = solicitudService.cambiarEstado(id, nuevoEstado, trabajoRealizado,
                    sesion.getUsuarioId());
            String extra = s.getActivo().isImpactaCalidad()
                    ? " Estado del activo: " + s.getActivo().getEstado().getEtiqueta() + "." : "";
            return recargar("Solicitud " + s.getFolioCorto() + " ahora está en «" + s.getEstado().getEtiqueta()
                    + "»." + extra);
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String asignarTecnico() {
        try {
            SolicitudMantenimiento s = solicitudService.asignarTecnico(id, tecnicoId, sesion.getUsuarioId());
            return recargar("Técnico asignado: " + s.getTecnico().getNombre() + ".");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String cambiarPrioridad() {
        try {
            SolicitudMantenimiento s = solicitudService.cambiarPrioridad(id, nuevaPrioridad, motivoPrioridad,
                    sesion.getUsuarioId());
            return recargar("Prioridad cambiada a " + s.getPrioridad().getEtiqueta()
                    + ". Nueva posición en la fila: " + solicitudService.posicionesEnFila().get(s.getFolio()) + ".");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String cambiarEjecutor() {
        try {
            SolicitudMantenimiento s = solicitudService.cambiarEjecutor(id, nuevoEjecutor, excepcion, motivoExcepcion,
                    sesion.getUsuarioId());
            return recargar("Ejecutor: " + s.getEjecutor().getEtiqueta()
                    + (s.isExcepcionGarantia() ? " (con excepción de garantía/póliza registrada)." : "."));
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    private String recargar(String mensaje) {
        FacesUtil.info(mensaje);
        FacesUtil.conservarMensajes();
        return "/vistas/solicitudes/detalle?faces-redirect=true&id=" + id;
    }

    // ---------- Permisos (qué botones y paneles se muestran) ----------

    private boolean esSolicitante() {
        return solicitud.getSolicitante().getId().equals(sesion.getUsuarioId());
    }

    private boolean esTecnicoAsignado() {
        return sesion.isTecnico() && solicitud.getTecnico() != null
                && solicitud.getTecnico().getId().equals(sesion.getUsuarioId());
    }

    private boolean esGestor() {
        return SolicitudReglas.esGestor(sesion.getRol());
    }

    public boolean isPuedeEditar() {
        return solicitud != null && SolicitudReglas.puedeEditar(sesion.getRol(), esSolicitante(), solicitud.getEstado());
    }

    public boolean isPuedeEliminar() {
        return solicitud != null && SolicitudReglas.puedeEliminar(sesion.getRol());
    }

    public boolean isPuedeCambiarEstado() {
        if (solicitud == null || !solicitud.isAbierta()) {
            return false;
        }
        return esGestor() || esTecnicoAsignado()
                || (solicitud.getEstado() == EstadoSolicitud.PENDIENTE && esSolicitante());
    }

    /** Estados a los que el usuario puede llevar la solicitud (el solicitante solo puede cancelarla). */
    public List<EstadoSolicitud> getSiguientesEstados() {
        if (solicitud == null) {
            return List.of();
        }
        if (!esGestor() && !esTecnicoAsignado()) {
            return List.of(EstadoSolicitud.CANCELADO);
        }
        return List.copyOf(SolicitudReglas.siguientes(solicitud.getEstado()));
    }

    public boolean isPuedeAsignarTecnico() {
        return solicitud != null && solicitud.isAbierta() && esGestor();
    }

    public boolean isPuedeCambiarPrioridad() {
        return solicitud != null && solicitud.isAbierta() && sesion.isGerencia();
    }

    /** Mientras está Pendiente el ejecutor se cambia con Editar; después, desde este panel. */
    public boolean isPuedeCambiarEjecutor() {
        return solicitud != null && solicitud.isAbierta() && solicitud.getEstado() != EstadoSolicitud.PENDIENTE
                && esGestor();
    }

    /** true si hay al menos un panel de acciones que mostrar (si no, los datos ocupan todo el ancho). */
    public boolean isHayAcciones() {
        return isPuedeCambiarEstado() || isPuedeAsignarTecnico() || isPuedeCambiarPrioridad() || isPuedeCambiarEjecutor()
                || isPuedeValidarCalidad();
    }

    public boolean isActivoConCobertura() {
        return solicitud != null && (solicitud.getActivo().isGarantiaVigente() || solicitud.getActivo().isPolizaActiva());
    }

    // ---------- Fila ----------

    public Integer getPosicion() {
        return solicitud == null ? null : posiciones.get(solicitud.getFolio());
    }

    public int getTotalEnFila() {
        return posiciones == null ? 0 : posiciones.size();
    }

    // ---------- Combos y getters/setters ----------

    public List<Usuario> getTecnicos() { return solicitudService.tecnicos(); }
    public Prioridad[] getPrioridades() { return Prioridad.values(); }
    public Ejecutor[] getEjecutores() { return Ejecutor.values(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public SolicitudMantenimiento getSolicitud() { return solicitud; }
    public List<Bitacora> getHistorial() { return historial; }
    public EstadoSolicitud getNuevoEstado() { return nuevoEstado; }
    public void setNuevoEstado(EstadoSolicitud nuevoEstado) { this.nuevoEstado = nuevoEstado; }
    public String getTrabajoRealizado() { return trabajoRealizado; }
    public void setTrabajoRealizado(String trabajoRealizado) { this.trabajoRealizado = trabajoRealizado; }
    public Long getTecnicoId() { return tecnicoId; }
    public void setTecnicoId(Long tecnicoId) { this.tecnicoId = tecnicoId; }
    public Prioridad getNuevaPrioridad() { return nuevaPrioridad; }
    public void setNuevaPrioridad(Prioridad nuevaPrioridad) { this.nuevaPrioridad = nuevaPrioridad; }
    public String getMotivoPrioridad() { return motivoPrioridad; }
    public void setMotivoPrioridad(String motivoPrioridad) { this.motivoPrioridad = motivoPrioridad; }
    public Ejecutor getNuevoEjecutor() { return nuevoEjecutor; }
    public void setNuevoEjecutor(Ejecutor nuevoEjecutor) { this.nuevoEjecutor = nuevoEjecutor; }
    public boolean isExcepcion() { return excepcion; }
    public void setExcepcion(boolean excepcion) { this.excepcion = excepcion; }
    public String getMotivoExcepcion() { return motivoExcepcion; }
    public void setMotivoExcepcion(String motivoExcepcion) { this.motivoExcepcion = motivoExcepcion; }
}
