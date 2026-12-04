package sgm.calendario.controlador;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.Year;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import sgm.activos.modelo.Activo;
import sgm.activos.negocio.ActivoService;
import sgm.calendario.modelo.EstadoPrograma;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.modelo.TipoPrograma;
import sgm.calendario.negocio.CalendarioReglas;
import sgm.calendario.negocio.ProgramaAnualService;
import sgm.calendario.negocio.ResultadoProgramacion;
import sgm.calendario.negocio.SolicitudDePrograma;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.SolicitudReglas;

/** Cuadrícula anual del programa de mantenimiento/calibración, carga por mes y formularios. */
@Named
@ViewScoped
public class CalendarioBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private ProgramaAnualService programaService;

    @EJB
    private ActivoService activoService;

    @EJB
    private DepartamentoService departamentoService;

    @Inject
    private SesionBean sesion;

    // Filtros
    private int anio = Year.now().getValue();
    private Long departamentoId;
    private TipoPrograma tipoFiltro;

    // Datos de la cuadrícula
    private List<FilaCalendario> filas = new ArrayList<>();
    private List<CargaMes> carga = new ArrayList<>();

    // Formulario programar/mover
    private Long activoId;
    private TipoPrograma tipo = TipoPrograma.PREVENTIVO;
    private Ejecutor ejecutor = Ejecutor.INTERNO;
    private Integer mes;

    // Panel deslizable: null (cerrado), PANEL_PROGRAMAR o PANEL_DETALLE
    static final String PANEL_PROGRAMAR = "programar";
    static final String PANEL_DETALLE = "detalle";
    private String panel;

    // Detalle de un registro: marcar realizado o moverlo de mes (se abre con ?programa=ID)
    private Long programaParam;
    private ProgramaAnual seleccionado;
    private Integer mesReal;
    private String justificacion;

    @PostConstruct
    void init() {
        cargar();
    }

    /** Restablece el año actual y muestra todos los departamentos y tipos. */
    public void limpiar() {
        anio = Year.now().getValue();
        departamentoId = null;
        tipoFiltro = null;
        ver();
    }

    /** Al cambiar filtros, cierra el panel: el registro abierto puede ser de otro año. */
    public void ver() {
        cerrarPanel();
        cargar();
    }

    public void cargar() {
        try {
            Map<Long, FilaCalendario> porActivo = new LinkedHashMap<>();
            for (ProgramaAnual p : programaService.listar(anio, departamentoId, tipoFiltro)) {
                if (!visible(p)) {
                    continue;                     // el Técnico solo ve los trabajos que tiene asignados
                }
                porActivo.computeIfAbsent(p.getActivo().getId(), k -> new FilaCalendario(p.getActivo())).agregar(p);
            }
            filas = new ArrayList<>(porActivo.values());
            // La carga siempre es de todo el año y todos los departamentos (no depende de los filtros)
            carga = new ArrayList<>();
            for (int m = 1; m <= 12; m++) {
                carga.add(new CargaMes(m));
            }
            for (ProgramaAnual p : programaService.listar(anio, null, null)) {
                if (CalendarioReglas.cuentaParaCarga(p.getTipo(), p.getEjecutor())) {
                    carga.get(p.getMes() - 1).getActivos().add(p.getActivo().getCodigoInterno());
                }
            }
            if (seleccionado != null) {
                seleccionado = programaService.obtener(seleccionado.getId());
            }
        } catch (RuntimeException e) {
            FacesUtil.error(e);
        }
    }

    /** Botón "+ Programar": abre el panel con el formulario vacío. */
    public void abrirProgramar() {
        seleccionado = null;
        activoId = null;
        tipo = TipoPrograma.PREVENTIVO;
        ejecutor = Ejecutor.INTERNO;
        mes = null;
        panel = PANEL_PROGRAMAR;
    }

    public void cerrarPanel() {
        panel = null;
        seleccionado = null;
    }

    public void programar() {
        try {
            ResultadoProgramacion r = programaService.programar(activoId, anio, tipo, ejecutor,
                    mes == null ? 0 : mes, sesion.getUsuarioId());
            ProgramaAnual p = r.getPrograma();
            FacesUtil.info((r.isMovido() ? "Listo: se movió " : "Listo: se programó ") + p.getTipo().getEtiqueta().toLowerCase()
                    + " de " + p.getActivo().getEtiqueta() + " a " + CalendarioReglas.nombreMes(p.getMes()) + " "
                    + p.getAnio() + ".");
            if (r.isConAdvertencia()) {
                FacesUtil.advertencia(r.getAdvertencia());
            }
            cerrarPanel();
            cargar();
        } catch (RuntimeException e) {
            FacesUtil.error(e);
        }
    }

    /**
     * Clic en una marca de la cuadrícula: lleva a la vista de su solicitud. La primera vez que la abre
     * alguien que puede editar la marca, la solicitud se crea y queda ligada.
     */
    public String verSolicitud(ProgramaAnual p) {
        try {
            SolicitudDePrograma r = programaService.solicitudDe(p.getId(), sesion.getUsuarioId());
            SolicitudMantenimiento s = r.getSolicitud();
            if (r.isCreada()) {
                FacesUtil.info("Se creó la solicitud " + s.getFolioCorto() + " para "
                        + p.getTipo().getEtiqueta().toLowerCase() + " de " + p.getActivo().getEtiqueta() + " ("
                        + CalendarioReglas.nombreMes(p.getMes()) + " " + p.getAnio() + ").");
                FacesUtil.conservarMensajes();
            }
            return "/vistas/solicitudes/detalle?faces-redirect=true&id=" + s.getId();
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    /**
     * El Técnico solo ve las marcas cuya solicitud tiene asignada (misma regla que en Solicitudes);
     * los demás roles ven todas.
     */
    private boolean visible(ProgramaAnual p) {
        if (!sesion.isTecnico()) {
            return true;
        }
        SolicitudMantenimiento s = p.getSolicitud();
        Long tecnicoId = s == null || s.getTecnico() == null ? null : s.getTecnico().getId();
        return SolicitudReglas.puedeVer(sesion.getRol(), sesion.getUsuarioId(), tecnicoId);
    }

    /** La marca es un enlace si ya tiene solicitud (cualquiera la consulta) o si el usuario puede crearla. */
    public boolean puedeAbrir(ProgramaAnual p) {
        return p.getSolicitud() != null || puedeEditar(p);
    }

    /** viewAction de ?programa=ID (enlace desde la solicitud): abre el panel para marcar realizado o mover. */
    public void abrirPrograma() {
        if (programaParam == null) {
            return;
        }
        ProgramaAnual p = programaService.obtener(programaParam);
        if (p == null) {
            FacesUtil.error("El registro del calendario no existe.");
            return;
        }
        anio = p.getAnio();
        cargar();
        if (puedeEditar(p)) {
            seleccionar(p);
        }
    }

    /** Abre el panel con el detalle de la marca y precarga "mover". */
    public void seleccionar(ProgramaAnual p) {
        seleccionado = p;
        int max = mesMaximoRealizado(p.getAnio());
        mesReal = max == 0 ? null : Math.min(p.getMes(), max);
        justificacion = null;
        activoId = p.getActivo().getId();
        tipo = p.getTipo();
        ejecutor = p.getEjecutor();
        mes = p.getMes();
        panel = PANEL_DETALLE;
    }

    /** Último mes que se puede elegir como "mes real" en ese año: 0 si el año aún no empieza. */
    private int mesMaximoRealizado(int anioPrograma) {
        YearMonth hoy = YearMonth.now();
        if (anioPrograma > hoy.getYear()) {
            return 0;
        }
        return anioPrograma < hoy.getYear() ? 12 : hoy.getMonthValue();
    }

    /** Texto corto de la marca en la cuadrícula: P/C, "e" si es externo, ✓ realizado, ↻ movido, →Mes real. */
    public String marca(ProgramaAnual p) {
        StringBuilder sb = new StringBuilder(p.getTipo() == TipoPrograma.PREVENTIVO ? "P" : "C");
        if (p.getEjecutor() == Ejecutor.EXTERNO) {
            sb.append('e');
        }
        if (p.getEstado() == EstadoPrograma.REALIZADO) {
            sb.append(" ✓");
        } else if (p.getEstado() == EstadoPrograma.REPROGRAMADO) {
            sb.append(" ↻");
        }
        if (p.isConDesfase()) {
            sb.append(" →").append(CalendarioReglas.MESES_CORTOS[p.getMesReal() - 1]);
        }
        return sb.toString();
    }

    /** Su mes ya pasó y no se ha marcado como realizado. */
    public boolean atrasado(ProgramaAnual p) {
        return p.getEstado() != EstadoPrograma.REALIZADO && YearMonth.of(p.getAnio(), p.getMes()).isBefore(YearMonth.now());
    }

    public void marcarRealizado() {
        if (seleccionado == null) {
            return;
        }
        try {
            ProgramaAnual p = programaService.marcarRealizado(seleccionado.getId(), mesReal == null ? 0 : mesReal,
                    justificacion, sesion.getUsuarioId());
            FacesUtil.info("Listo: " + p.getTipo().getEtiqueta().toLowerCase() + " de " + p.getActivo().getEtiqueta()
                    + " realizado en " + CalendarioReglas.nombreMes(p.getMesReal())
                    + (p.isConDesfase() ? " (con desfase justificado)." : "."));
            cerrarPanel();
            cargar();
        } catch (RuntimeException e) {
            FacesUtil.error(e);
        }
    }

    public boolean puedeEditar(ProgramaAnual p) {
        return sesion.isAutenticado() && CalendarioReglas.puedeEditar(sesion.getRol(), sesion.getDepartamentoId(),
                p.getActivo().getDepartamento().getId());
    }

    /** Activos que el usuario puede programar (Jefe: su departamento; Encargado: todos). */
    public List<SelectItem> getActivosEditables() {
        List<SelectItem> items = new ArrayList<>();
        for (Activo a : activoService.listar()) {
            if (CalendarioReglas.puedeEditar(sesion.getRol(), sesion.getDepartamentoId(), a.getDepartamento().getId())) {
                items.add(new SelectItem(a.getId(), a.getEtiqueta() + " (" + a.getDepartamento().getClave() + ")"));
            }
        }
        return items;
    }

    public List<Integer> getAnios() {
        TreeSet<Integer> anios = new TreeSet<>(programaService.anios());
        int actual = Year.now().getValue();
        anios.add(actual);
        anios.add(actual + 1);
        anios.add(anio);
        return new ArrayList<>(anios);
    }

    public List<SelectItem> getMeses() {
        List<SelectItem> items = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            items.add(new SelectItem(m, CalendarioReglas.MESES[m - 1]));
        }
        return items;
    }

    /** Meses para "¿En qué mes?": cada opción dice cuántos preventivos internos tiene ya. */
    public List<SelectItem> getMesesConCarga() {
        List<SelectItem> items = new ArrayList<>();
        for (CargaMes c : carga) {
            String etiqueta = CalendarioReglas.MESES[c.getMes() - 1] + " · " + c.getCarga()
                    + (c.getCarga() == 1 ? " preventivo interno" : " preventivos internos")
                    + (c.isSaturado() ? " ⚠ saturado" : "");
            items.add(new SelectItem(c.getMes(), etiqueta));
        }
        return items;
    }

    /** Meses que se pueden elegir como "mes real" del registro abierto (hasta el mes actual). */
    public List<SelectItem> getMesesRealizables() {
        int max = seleccionado == null ? 12 : mesMaximoRealizado(seleccionado.getAnio());
        return getMeses().subList(0, max);
    }

    /** Ejemplo: "Septiembre (5) y Mayo (4)". */
    public String getMesesSaturadosTexto() {
        List<String> textos = new ArrayList<>();
        for (CargaMes c : carga) {
            if (c.isSaturado()) {
                textos.add(CalendarioReglas.MESES[c.getMes() - 1] + " (" + c.getCarga() + ")");
            }
        }
        return textos.size() <= 1 ? String.join("", textos)
                : String.join(", ", textos.subList(0, textos.size() - 1)) + " y " + textos.get(textos.size() - 1);
    }

    /** Columna del mes en curso (solo si se está viendo el año actual). */
    public boolean esMesActual(int m) {
        YearMonth hoy = YearMonth.now();
        return anio == hoy.getYear() && m == hoy.getMonthValue();
    }

    public List<String> getMesesCortos() { return List.of(CalendarioReglas.MESES_CORTOS); }
    public String nombreMes(Integer m) { return m == null ? "" : CalendarioReglas.nombreMes(m); }
    public String mesCorto(Integer m) { return m == null ? "" : CalendarioReglas.MESES_CORTOS[m - 1]; }
    public int getUmbral() { return CalendarioReglas.UMBRAL_SATURACION; }
    public List<Departamento> getDepartamentos() { return departamentoService.listar(); }
    public TipoPrograma[] getTipos() { return TipoPrograma.values(); }
    public Ejecutor[] getEjecutores() { return Ejecutor.values(); }

    public boolean isHaySaturacion() {
        return carga.stream().anyMatch(CargaMes::isSaturado);
    }

    public List<FilaCalendario> getFilas() { return filas; }
    public List<CargaMes> getCarga() { return carga; }
    public int getAnio() { return anio; }
    public void setAnio(int anio) { this.anio = anio; }
    public Long getDepartamentoId() { return departamentoId; }
    public void setDepartamentoId(Long departamentoId) { this.departamentoId = departamentoId; }
    public TipoPrograma getTipoFiltro() { return tipoFiltro; }
    public void setTipoFiltro(TipoPrograma tipoFiltro) { this.tipoFiltro = tipoFiltro; }
    public Long getActivoId() { return activoId; }
    public void setActivoId(Long activoId) { this.activoId = activoId; }
    public TipoPrograma getTipo() { return tipo; }
    public void setTipo(TipoPrograma tipo) { this.tipo = tipo; }
    public Ejecutor getEjecutor() { return ejecutor; }
    public void setEjecutor(Ejecutor ejecutor) { this.ejecutor = ejecutor; }
    public Integer getMes() { return mes; }
    public void setMes(Integer mes) { this.mes = mes; }
    public ProgramaAnual getSeleccionado() { return seleccionado; }
    public Long getProgramaParam() { return programaParam; }
    public void setProgramaParam(Long programaParam) { this.programaParam = programaParam; }
    public boolean isPanelProgramar() { return PANEL_PROGRAMAR.equals(panel); }
    public boolean isPanelDetalle() { return PANEL_DETALLE.equals(panel) && seleccionado != null; }
    public Integer getMesReal() { return mesReal; }
    public void setMesReal(Integer mesReal) { this.mesReal = mesReal; }
    public String getJustificacion() { return justificacion; }
    public void setJustificacion(String justificacion) { this.justificacion = justificacion; }

    /** Fila de la cuadrícula: un activo con sus registros distribuidos en 12 celdas. */
    public static class FilaCalendario implements Serializable {

        private static final long serialVersionUID = 1L;
        private final Activo activo;
        private final List<Celda> celdas = new ArrayList<>();

        FilaCalendario(Activo activo) {
            this.activo = activo;
            for (int m = 1; m <= 12; m++) {
                celdas.add(new Celda(m));
            }
        }

        void agregar(ProgramaAnual p) {
            celdas.get(p.getMes() - 1).getProgramas().add(p);
        }

        public Activo getActivo() { return activo; }
        public List<Celda> getCeldas() { return celdas; }

        /** Clase CSS de color por departamento (paleta de 6 tonos). */
        public String getClaseDepartamento() {
            return "dep-" + (activo.getDepartamento().getId() % 6);
        }
    }

    /** Celda mes × activo. */
    public static class Celda implements Serializable {

        private static final long serialVersionUID = 1L;
        private final int mes;
        private final List<ProgramaAnual> programas = new ArrayList<>();

        Celda(int mes) {
            this.mes = mes;
        }

        public int getMes() { return mes; }
        public List<ProgramaAnual> getProgramas() { return programas; }
    }

    /** Carga de preventivos internos de un mes y los activos (códigos) que la forman. */
    public static class CargaMes implements Serializable {

        private static final long serialVersionUID = 1L;
        private final int mes;
        private final List<String> activos = new ArrayList<>();

        CargaMes(int mes) {
            this.mes = mes;
        }

        public int getMes() { return mes; }
        public List<String> getActivos() { return activos; }
        public String getActivosTexto() { return String.join(", ", activos); }
        public long getCarga() { return activos.size(); }
        public boolean isSaturado() { return CalendarioReglas.saturado(getCarga()); }
    }
}
