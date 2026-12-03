package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import sgm.comun.modelo.Departamento;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.SolicitudReglas;
import sgm.solicitudes.negocio.SolicitudService;

/**
 * CRUD de solicitudes — LISTA (vistas/solicitudes/lista.xhtml):
 * buscador por folio, filtros (estado, prioridad, departamento), etiquetas de filtros activos,
 * orden de la tabla por fecha y acciones por renglón (Ver, Editar, Eliminar).
 * Crear y editar se hacen en el panel deslizable ({@link SolicitudFormBean}); eliminar, en el modal
 * de confirmación ({@link SolicitudEliminarBean}).
 */
@Named
@ViewScoped
public class SolicitudListaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private SolicitudService solicitudService;

    @EJB
    private DepartamentoService departamentoService;

    @Inject
    private SesionBean sesion;

    /** Combo Estado: además de cada estado tiene "Todas" (por defecto) y "Abiertas". */
    public static final String ABIERTAS = "ABIERTAS";
    public static final String TODAS = "TODAS";

    /** Orden de la tabla por fecha de solicitud: RECIENTES (por defecto) o ANTIGUAS. */
    public static final String RECIENTES = "RECIENTES";
    public static final String ANTIGUAS = "ANTIGUAS";

    // Filtros
    private String filtroFolio;
    private String filtroEstado = TODAS;
    private Prioridad filtroPrioridad;
    private Long filtroDepartamento;
    private String orden = RECIENTES;

    // Resultados
    private List<SolicitudMantenimiento> resultados;
    private Map<EstadoSolicitud, Long> conteo;      // cuántas hay de cada estado (para el combo y el total)

    // ---------- Buscar ----------

    public void buscar() {
        try {
            conteo = contarPorEstado();
            List<SolicitudMantenimiento> r = new ArrayList<>(solicitudService.buscar(filtroFolio, estadoElegido(),
                    filtroPrioridad, filtroDepartamento, ABIERTAS.equals(filtroEstado)));
            r.removeIf(s -> !visible(s));          // el Técnico solo ve las que tiene asignadas
            r.sort(comparador());
            resultados = r;
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            resultados = List.of();
        }
    }

    /** El estado elegido en el combo, o null si es "Abiertas" o "Todas". */
    private EstadoSolicitud estadoElegido() {
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            if (e.name().equals(filtroEstado)) {
                return e;
            }
        }
        return null;
    }

    /** Orden de la tabla según los botones "Ordenar". */
    private Comparator<SolicitudMantenimiento> comparador() {
        Comparator<SolicitudMantenimiento> porFecha = Comparator.comparing(SolicitudMantenimiento::getFechaSolicitud)
                .thenComparing(SolicitudMantenimiento::getId);
        if (ANTIGUAS.equals(orden)) {
            return porFecha;                       // la más antigua primero
        }
        return porFecha.reversed();                // RECIENTES: la más reciente primero
    }

    public void limpiar() {
        filtroFolio = null;
        filtroEstado = TODAS;
        filtroPrioridad = null;
        filtroDepartamento = null;
        orden = RECIENTES;
        buscar();
    }

    // ---------- Orden (botones junto a la tabla) ----------

    public void ordenar(String nuevoOrden) {
        orden = nuevoOrden;
        buscar();
    }

    public boolean esOrden(String o) {
        return o.equals(orden);
    }

    // ---------- Filtros activos (etiquetas con ✕ debajo del panel) ----------

    /** Una etiqueta de filtro activo: qué filtro es (para quitarlo) y el texto que se muestra. */
    public record FiltroActivo(String clave, String texto) implements Serializable {
    }

    public List<FiltroActivo> getFiltrosActivos() {
        List<FiltroActivo> activos = new ArrayList<>();
        if (filtroFolio != null && !filtroFolio.isBlank()) {
            activos.add(new FiltroActivo("folio", "Folio: " + filtroFolio.trim().toUpperCase()));
        }
        if (!TODAS.equals(filtroEstado)) {
            EstadoSolicitud e = estadoElegido();
            activos.add(new FiltroActivo("estado", "Estado: " + (e == null ? "Abiertas" : e.getEtiqueta())));
        }
        if (filtroPrioridad != null) {
            activos.add(new FiltroActivo("prioridad", "Prioridad: " + filtroPrioridad.getEtiqueta()));
        }
        if (filtroDepartamento != null) {
            Departamento d = departamentoService.obtener(filtroDepartamento);
            activos.add(new FiltroActivo("departamento", "Depto.: " + (d == null ? "?" : d.getNombre())));
        }
        return activos;
    }

    /** ✕ de una etiqueta: quita solo ese filtro y vuelve a buscar. */
    public void quitarFiltro(String clave) {
        switch (clave) {
            case "folio" -> filtroFolio = null;
            case "estado" -> filtroEstado = TODAS;
            case "prioridad" -> filtroPrioridad = null;
            case "departamento" -> filtroDepartamento = null;
            default -> { }
        }
        buscar();
    }

    // ---------- Conteos ----------

    /** Total de solicitudes registradas (para "2 de 12 solicitudes"). */
    public long getTotal() {
        return getConteo().values().stream().mapToLong(Long::longValue).sum();
    }

    private long abiertas() {
        Map<EstadoSolicitud, Long> c = getConteo();
        return c.getOrDefault(EstadoSolicitud.PENDIENTE, 0L) + c.getOrDefault(EstadoSolicitud.EN_PROCESO, 0L)
                + c.getOrDefault(EstadoSolicitud.ESPERA_PROVEEDOR, 0L);
    }

    private Map<EstadoSolicitud, Long> getConteo() {
        if (conteo == null) {
            conteo = contarPorEstado();
        }
        return conteo;
    }

    /** Cuántas hay de cada estado. Para el Técnico solo cuentan las que tiene asignadas. */
    private Map<EstadoSolicitud, Long> contarPorEstado() {
        if (!sesion.isTecnico()) {
            return solicitudService.conteoPorEstado();
        }
        Map<EstadoSolicitud, Long> c = new EnumMap<>(EstadoSolicitud.class);
        for (SolicitudMantenimiento s : solicitudService.buscar(null, null, null, null, false)) {
            if (visible(s)) {
                c.merge(s.getEstado(), 1L, Long::sum);
            }
        }
        return c;
    }

    /** true si el usuario puede ver esta solicitud (regla en SolicitudReglas.puedeVer). */
    private boolean visible(SolicitudMantenimiento s) {
        Long tecnicoId = s.getTecnico() == null ? null : s.getTecnico().getId();
        return SolicitudReglas.puedeVer(sesion.getRol(), sesion.getUsuarioId(), tecnicoId);
    }

    public List<SolicitudMantenimiento> getResultados() {
        if (resultados == null) {
            buscar();
        }
        return resultados;
    }

    // ---------- Permisos por renglón ----------

    public boolean puedeEditar(SolicitudMantenimiento s) {
        return SolicitudReglas.puedeEditar(sesion.getRol(),
                s.getSolicitante().getId().equals(sesion.getUsuarioId()), s.getEstado());
    }

    public boolean isPuedeEliminar() {
        return SolicitudReglas.puedeEliminar(sesion.getRol());
    }

    // ---------- Combos y getters/setters ----------

    public List<Departamento> getDepartamentos() { return departamentoService.listar(); }

    /** Opciones del combo Estado, con cuántas hay de cada una: Todas (12), Abiertas (5), Pendiente (3)… */
    public List<SelectItem> getOpcionesEstado() {
        List<SelectItem> opciones = new ArrayList<>();
        opciones.add(new SelectItem(TODAS, "Todas (" + getTotal() + ")"));
        opciones.add(new SelectItem(ABIERTAS, "Abiertas (" + abiertas() + ")"));
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            opciones.add(new SelectItem(e.name(), e.getEtiqueta() + " (" + getConteo().getOrDefault(e, 0L) + ")"));
        }
        return opciones;
    }
    public Prioridad[] getPrioridades() { return Prioridad.values(); }

    public String getFiltroFolio() { return filtroFolio; }
    public void setFiltroFolio(String filtroFolio) { this.filtroFolio = filtroFolio; }
    public String getFiltroEstado() { return filtroEstado; }
    public void setFiltroEstado(String filtroEstado) { this.filtroEstado = filtroEstado == null ? TODAS : filtroEstado; }
    public Prioridad getFiltroPrioridad() { return filtroPrioridad; }
    public void setFiltroPrioridad(Prioridad filtroPrioridad) { this.filtroPrioridad = filtroPrioridad; }
    public Long getFiltroDepartamento() { return filtroDepartamento; }
    public void setFiltroDepartamento(Long filtroDepartamento) { this.filtroDepartamento = filtroDepartamento; }
}
