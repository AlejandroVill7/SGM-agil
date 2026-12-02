package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import sgm.activos.modelo.Activo;
import sgm.activos.negocio.ActivoService;
import sgm.comun.modelo.Bitacora;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoSolicitud;
import sgm.solicitudes.negocio.SolicitudReglas;
import sgm.solicitudes.negocio.SolicitudService;

/** Cola (lista.xhtml), alta (nueva.xhtml) y detalle/acciones (detalle.xhtml) de solicitudes. */
@Named
@ViewScoped
public class SolicitudBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private SolicitudService solicitudService;

    @EJB
    private ActivoService activoService;

    @EJB
    private DepartamentoService departamentoService;

    @EJB
    private BitacoraService bitacoraService;

    @Inject
    private SesionBean sesion;

    // Lista / cola
    private EstadoSolicitud filtroEstado;
    private Prioridad filtroPrioridad;
    private Long filtroDepartamento;
    private boolean soloAbiertas = true;
    private List<SolicitudMantenimiento> resultados;
    private Map<String, Integer> posiciones;

    // Nueva
    private boolean nueva;          // true: el panel "Nueva solicitud" está abierto (?nueva=true)
    private Long activoId;
    private TipoSolicitud tipo = TipoSolicitud.CORRECTIVO;
    private Prioridad prioridad = Prioridad.MEDIA;
    private Ejecutor ejecutor = Ejecutor.INTERNO;
    private String descripcion;
    private boolean excepcion;
    private String motivoExcepcion;

    // Detalle
    private Long id;
    private SolicitudMantenimiento solicitud;
    private List<Bitacora> historial;
    private EstadoSolicitud nuevoEstado;
    private String trabajoRealizado;
    private Long tecnicoId;
    private Prioridad nuevaPrioridad;
    private String motivoPrioridad;
    private Ejecutor nuevoEjecutor;

    // ---------- Lista ----------
    public void buscar() {
        try {
            posiciones = solicitudService.posicionesEnFila();
            List<SolicitudMantenimiento> r = new ArrayList<>(
                    solicitudService.buscar(filtroEstado, filtroPrioridad, filtroDepartamento, soloAbiertas));
            // Abiertas en orden de fila; después las cerradas por folio descendente.
            r.sort(Comparator.<SolicitudMantenimiento, Integer>comparing(
                    s -> posiciones.getOrDefault(s.getFolio(), Integer.MAX_VALUE))
                    .thenComparing(SolicitudMantenimiento::getFolio, Comparator.reverseOrder()));
            resultados = r;
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            resultados = List.of();
        }
    }

    public void limpiar() {
        filtroEstado = null;
        filtroPrioridad = null;
        filtroDepartamento = null;
        soloAbiertas = true;
        buscar();
    }

    public List<SolicitudMantenimiento> getResultados() {
        if (resultados == null) {
            buscar();
        }
        return resultados;
    }

    public Integer posicion(SolicitudMantenimiento s) {
        if (posiciones == null) {
            posiciones = solicitudService.posicionesEnFila();
        }
        return posiciones.get(s.getFolio());
    }

    public int getTotalEnFila() {
        if (posiciones == null) {
            posiciones = solicitudService.posicionesEnFila();
        }
        return posiciones.size();
    }

    // ---------- Nueva ----------
    public List<SelectItem> getActivosSeleccionables() {
        List<SelectItem> items = new ArrayList<>();
        for (Activo a : activoService.listar()) {
            String nota = a.isGarantiaVigente() ? " [garantía vigente]" : a.isPolizaActiva() ? " [póliza activa]" : "";
            items.add(new SelectItem(a.getId(), a.getEtiqueta() + " (" + a.getDepartamento().getClave() + ")" + nota));
        }
        return items;
    }

    public String registrar() {
        try {
            SolicitudMantenimiento s = solicitudService.crear(activoId, tipo, prioridad, ejecutor, descripcion,
                    excepcion, motivoExcepcion, sesion.getUsuarioId());
            Integer pos = solicitudService.posicionesEnFila().get(s.getFolio());
            FacesUtil.info("Solicitud " + s.getFolio() + " registrada. Posición en la fila: " + pos + ".");
            FacesUtil.conservarMensajes();
            return "/vistas/solicitudes/lista?faces-redirect=true";   // cierra el panel y muestra la cola
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    // ---------- Detalle ----------
    public String cargar() {
        if (id == null) {
            return "/vistas/solicitudes/lista?faces-redirect=true";
        }
        solicitud = solicitudService.obtener(id);
        if (solicitud == null) {
            FacesUtil.error("La solicitud no existe.");
            FacesUtil.conservarMensajes();
            return "/vistas/solicitudes/lista?faces-redirect=true";
        }
        historial = bitacoraService.listarPorEntidad(BitacoraService.ENT_SOLICITUD, id);
        nuevaPrioridad = solicitud.getPrioridad();
        nuevoEjecutor = solicitud.getEjecutor();
        tecnicoId = solicitud.getTecnico() == null ? null : solicitud.getTecnico().getId();
        trabajoRealizado = solicitud.getTrabajoRealizado();
        return null;
    }

    private String recargarDetalle(String mensaje) {
        FacesUtil.info(mensaje);
        FacesUtil.conservarMensajes();
        return "/vistas/solicitudes/detalle?faces-redirect=true&id=" + id;
    }

    public String cambiarEstado() {
        try {
            SolicitudMantenimiento s = solicitudService.cambiarEstado(id, nuevoEstado, trabajoRealizado,
                    sesion.getUsuarioId());
            String extra = s.getActivo().isImpactaCalidad()
                    ? " Estado del activo: " + s.getActivo().getEstado().getEtiqueta() + "." : "";
            return recargarDetalle("Solicitud " + s.getFolio() + " ahora está en «" + s.getEstado().getEtiqueta()
                    + "»." + extra);
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String asignarTecnico() {
        try {
            SolicitudMantenimiento s = solicitudService.asignarTecnico(id, tecnicoId, sesion.getUsuarioId());
            return recargarDetalle("Técnico asignado: " + s.getTecnico().getNombre() + ".");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String cambiarPrioridad() {
        try {
            SolicitudMantenimiento s = solicitudService.cambiarPrioridad(id, nuevaPrioridad, motivoPrioridad,
                    sesion.getUsuarioId());
            return recargarDetalle("Prioridad cambiada a " + s.getPrioridad().getEtiqueta()
                    + ". Nueva posición en fila: " + solicitudService.posicionesEnFila().get(s.getFolio()) + ".");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String cambiarEjecutor() {
        try {
            SolicitudMantenimiento s = solicitudService.cambiarEjecutor(id, nuevoEjecutor, excepcion, motivoExcepcion,
                    sesion.getUsuarioId());
            return recargarDetalle("Ejecutor: " + s.getEjecutor().getEtiqueta()
                    + (s.isExcepcionGarantia() ? " (con excepción de garantía/póliza registrada)." : "."));
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    /** Estados a los que el usuario puede llevar la solicitud (el solicitante solo puede cancelarla). */
    public List<EstadoSolicitud> getSiguientesEstados() {
        if (solicitud == null) {
            return List.of();
        }
        if (!sesion.isPuedeGestionarSolicitudes() && !isTecnicoAsignado()) {
            return List.of(EstadoSolicitud.CANCELADO);
        }
        return new ArrayList<>(SolicitudReglas.siguientes(solicitud.getEstado()));
    }

    public boolean isPuedeCambiarEstado() {
        if (solicitud == null || !solicitud.isAbierta()) {
            return false;
        }
        return sesion.isPuedeGestionarSolicitudes() || isTecnicoAsignado() || isSolicitantePuedeCancelar();
    }

    private boolean isTecnicoAsignado() {
        return sesion.isTecnico() && solicitud.getTecnico() != null
                && solicitud.getTecnico().getId().equals(sesion.getUsuarioId());
    }

    private boolean isSolicitantePuedeCancelar() {
        return solicitud.getEstado() == EstadoSolicitud.PENDIENTE
                && solicitud.getSolicitante().getId().equals(sesion.getUsuarioId());
    }

    public boolean isPuedeGestionar() {
        return solicitud != null && solicitud.isAbierta() && sesion.isPuedeGestionarSolicitudes();
    }

    public boolean isPuedeCambiarPrioridad() {
        return solicitud != null && solicitud.isAbierta() && sesion.isGerencia();
    }

    public boolean isActivoConCobertura() {
        return solicitud != null && (solicitud.getActivo().isGarantiaVigente() || solicitud.getActivo().isPolizaActiva());
    }

    public List<Usuario> getTecnicos() { return solicitudService.tecnicos(); }
    public List<Departamento> getDepartamentos() { return departamentoService.listar(); }
    public EstadoSolicitud[] getEstados() { return EstadoSolicitud.values(); }
    public Prioridad[] getPrioridades() { return Prioridad.values(); }
    public TipoSolicitud[] getTipos() { return TipoSolicitud.values(); }
    public Ejecutor[] getEjecutores() { return Ejecutor.values(); }

    public EstadoSolicitud getFiltroEstado() { return filtroEstado; }
    public void setFiltroEstado(EstadoSolicitud filtroEstado) { this.filtroEstado = filtroEstado; }
    public Prioridad getFiltroPrioridad() { return filtroPrioridad; }
    public void setFiltroPrioridad(Prioridad filtroPrioridad) { this.filtroPrioridad = filtroPrioridad; }
    public Long getFiltroDepartamento() { return filtroDepartamento; }
    public void setFiltroDepartamento(Long filtroDepartamento) { this.filtroDepartamento = filtroDepartamento; }
    public boolean isSoloAbiertas() { return soloAbiertas; }
    public void setSoloAbiertas(boolean soloAbiertas) { this.soloAbiertas = soloAbiertas; }
    public boolean isNueva() { return nueva; }
    public void setNueva(boolean nueva) { this.nueva = nueva; }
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
}
