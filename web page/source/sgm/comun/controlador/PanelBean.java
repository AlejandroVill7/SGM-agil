package sgm.comun.controlador;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import sgm.activos.modelo.Activo;
import sgm.activos.negocio.ActivoService;
import sgm.calendario.modelo.EstadoPrograma;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.negocio.ProgramaAnualService;
import sgm.comun.negocio.PanelReglas;
import sgm.comun.negocio.PanelReglas.Situacion;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.CalidadReglas;
import sgm.solicitudes.negocio.SolicitudService;

/**
 * Panel de Gerencia en el inicio: indicadores y gráficas hechas solo con CSS
 * (dona con conic-gradient y barras con width; los cálculos puros están en PanelReglas).
 * Solo se calcula si el usuario es de Gerencia.
 */
@Named
@RequestScoped
public class PanelBean {

    /** Color de la barra de cada estado de solicitud (los mismos tonos que sus badges). */
    private static final Map<EstadoSolicitud, String> COLOR_ESTADO = Map.of(
            EstadoSolicitud.PENDIENTE, "#c08a1e",
            EstadoSolicitud.EN_PROCESO, "#1f4e79",
            EstadoSolicitud.ESPERA_PROVEEDOR, "#5b2a73",
            EstadoSolicitud.CONCLUIDO, "#2e6b3f",
            EstadoSolicitud.CANCELADO, "#8b8b94");

    @EJB
    private ActivoService activoService;

    @EJB
    private SolicitudService solicitudService;

    @EJB
    private ProgramaAnualService programaService;

    @Inject
    private SesionBean sesion;

    // Indicadores (tarjetas de arriba)
    private int totalActivos;
    private int activosDisponibles;
    private int abiertas;
    private int abiertasAlta;
    private int pendientesCalidad;
    private int programados;      // del calendario de este año, hasta el mes actual
    private int realizados;
    private int atrasados;

    // Gráficas
    private final List<Dato> situaciones = new ArrayList<>();
    private final List<Dato> porEstado = new ArrayList<>();
    private final List<Dato> porDepartamento = new ArrayList<>();
    private String donaActivos = "";

    private boolean cargado;

    /** Se llama desde la vista (rendered de Gerencia); carga una sola vez por petición. */
    public boolean isListo() {
        if (!cargado && sesion.isGerencia()) {
            cargado = true;
            try {
                cargarSolicitudesYActivos();
                cargarCalendario();
            } catch (RuntimeException e) {
                FacesUtil.error(e);
            }
        }
        return cargado;
    }

    private void cargarSolicitudesYActivos() {
        // Solicitudes abiertas: estados por activo, por departamento y las que esperan a Calidad
        Map<Long, Set<EstadoSolicitud>> abiertasPorActivo = new HashMap<>();
        Map<String, Integer> abiertasPorDepto = new TreeMap<>();
        for (SolicitudMantenimiento s : solicitudService.buscar(null, null, null, null, true)) {
            abiertas++;
            if (s.getPrioridad() == Prioridad.ALTA) {
                abiertasAlta++;
            }
            if (s.getEstado() != EstadoSolicitud.PENDIENTE
                    && CalidadReglas.requiereValidacion(s.getActivo().isImpactaCalidad(), s.isValidadaCalidad())) {
                pendientesCalidad++;
            }
            abiertasPorActivo.computeIfAbsent(s.getActivo().getId(), k -> EnumSet.noneOf(EstadoSolicitud.class))
                    .add(s.getEstado());
            abiertasPorDepto.merge(s.getDepartamento().getNombre(), 1, Integer::sum);
        }

        // Dona: situación de cada activo
        Map<Situacion, Integer> cuenta = new EnumMap<>(Situacion.class);
        for (Activo a : activoService.listar()) {
            Situacion sit = PanelReglas.situacion(a.getEstado(), abiertasPorActivo.getOrDefault(a.getId(), Set.of()));
            cuenta.merge(sit, 1, Integer::sum);
            totalActivos++;
        }
        activosDisponibles = cuenta.getOrDefault(Situacion.DISPONIBLE, 0);
        List<Long> cantidades = new ArrayList<>();
        List<String> colores = new ArrayList<>();
        for (Situacion sit : Situacion.values()) {
            int n = cuenta.getOrDefault(sit, 0);
            situaciones.add(new Dato(sit.getEtiqueta(), n, PanelReglas.porcentaje(n, totalActivos), sit.getColor()));
            cantidades.add((long) n);
            colores.add(sit.getColor());
        }
        donaActivos = PanelReglas.dona(cantidades, colores);

        // Barras: solicitudes por estado (largo = % del total)
        Map<EstadoSolicitud, Long> conteo = solicitudService.conteoPorEstado();
        long total = conteo.values().stream().mapToLong(Long::longValue).sum();
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            long n = conteo.getOrDefault(e, 0L);
            porEstado.add(new Dato(e.getEtiqueta(), n, PanelReglas.porcentaje(n, total), COLOR_ESTADO.get(e)));
        }

        // Barras: abiertas por departamento (largo relativo al departamento con más)
        int max = abiertasPorDepto.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        abiertasPorDepto.forEach((depto, n) ->
                porDepartamento.add(new Dato(depto, n, PanelReglas.porcentaje(n, max), "#a22044")));
    }

    /** Avance del programa anual: lo que ya debió hacerse este año (hasta el mes actual). */
    private void cargarCalendario() {
        LocalDate hoy = LocalDate.now();
        for (ProgramaAnual p : programaService.listar(hoy.getYear(), null, null)) {
            if (p.getMes() > hoy.getMonthValue()) {
                continue;                         // todavía no le toca
            }
            programados++;
            if (p.getEstado() == EstadoPrograma.REALIZADO) {
                realizados++;
            } else if (YearMonth.of(p.getAnio(), p.getMes()).isBefore(YearMonth.from(hoy))) {
                atrasados++;
            }
        }
    }

    // ---------- Para la vista ----------

    public int getTotalActivos() { return totalActivos; }
    public int getPorcentajeDisponibles() { return PanelReglas.porcentaje(activosDisponibles, totalActivos); }
    public int getActivosDisponibles() { return activosDisponibles; }
    public int getAbiertas() { return abiertas; }
    public int getAbiertasAlta() { return abiertasAlta; }
    public int getPendientesCalidad() { return pendientesCalidad; }
    public int getProgramados() { return programados; }
    public int getRealizados() { return realizados; }
    public int getAtrasados() { return atrasados; }
    public int getEnCurso() { return programados - realizados - atrasados; }
    public int getPorcentajeCumplimiento() { return PanelReglas.porcentaje(realizados, programados); }
    public List<Dato> getSituaciones() { return situaciones; }
    public List<Dato> getPorEstado() { return porEstado; }
    public List<Dato> getPorDepartamento() { return porDepartamento; }
    public String getDonaActivos() { return donaActivos; }
    public int getAnio() { return LocalDate.now().getYear(); }

    /** Un renglón de gráfica: etiqueta, cantidad, porcentaje (largo de la barra o % de la dona) y color. */
    public static class Dato {
        private final String etiqueta;
        private final long cantidad;
        private final int porcentaje;
        private final String color;

        Dato(String etiqueta, long cantidad, int porcentaje, String color) {
            this.etiqueta = etiqueta;
            this.cantidad = cantidad;
            this.porcentaje = porcentaje;
            this.color = color;
        }

        public String getEtiqueta() { return etiqueta; }
        public long getCantidad() { return cantidad; }
        public int getPorcentaje() { return porcentaje; }
        public String getColor() { return color; }
    }
}
