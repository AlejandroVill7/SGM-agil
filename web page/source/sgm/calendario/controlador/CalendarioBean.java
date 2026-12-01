package sgm.calendario.controlador;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import sgm.activos.modelo.Activo;
import sgm.activos.negocio.ActivoService;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.modelo.TipoPrograma;
import sgm.calendario.negocio.CalendarioReglas;
import sgm.calendario.negocio.ProgramaAnualService;
import sgm.calendario.negocio.ResultadoProgramacion;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;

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

    // Marcar realizado
    private ProgramaAnual seleccionado;
    private Integer mesReal;
    private String justificacion;

    @PostConstruct
    void init() {
        cargar();
    }

    public void cargar() {
        try {
            Map<Long, FilaCalendario> porActivo = new LinkedHashMap<>();
            for (ProgramaAnual p : programaService.listar(anio, departamentoId, tipoFiltro)) {
                porActivo.computeIfAbsent(p.getActivo().getId(), k -> new FilaCalendario(p.getActivo())).agregar(p);
            }
            filas = new ArrayList<>(porActivo.values());
            long[] c = programaService.cargaPorMes(anio);
            carga = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                carga.add(new CargaMes(i + 1, c[i]));
            }
            if (seleccionado != null) {
                seleccionado = programaService.obtener(seleccionado.getId());
            }
        } catch (RuntimeException e) {
            FacesUtil.error(e);
        }
    }

    public void programar() {
        try {
            ResultadoProgramacion r = programaService.programar(activoId, anio, tipo, ejecutor,
                    mes == null ? 0 : mes, sesion.getUsuarioId());
            ProgramaAnual p = r.getPrograma();
            FacesUtil.info((r.isMovido() ? "Se movió " : "Se programó ") + p.getTipo().getEtiqueta().toLowerCase()
                    + " de " + p.getActivo().getEtiqueta() + " a " + CalendarioReglas.nombreMes(p.getMes()) + " "
                    + p.getAnio() + ".");
            if (r.isConAdvertencia()) {
                FacesUtil.advertencia(r.getAdvertencia());
            }
            cargar();
        } catch (RuntimeException e) {
            FacesUtil.error(e);
        }
    }

    /** Selecciona un registro de la cuadrícula: abre "marcar realizado" y precarga el formulario de mover. */
    public void seleccionar(ProgramaAnual p) {
        seleccionado = p;
        mesReal = p.getMes();
        justificacion = null;
        activoId = p.getActivo().getId();
        tipo = p.getTipo();
        ejecutor = p.getEjecutor();
        mes = p.getMes();
    }

    public void cancelarSeleccion() {
        seleccionado = null;
    }

    public void marcarRealizado() {
        if (seleccionado == null) {
            return;
        }
        try {
            ProgramaAnual p = programaService.marcarRealizado(seleccionado.getId(), mesReal == null ? 0 : mesReal,
                    justificacion, sesion.getUsuarioId());
            FacesUtil.info(p.getTipo().getEtiqueta() + " de " + p.getActivo().getEtiqueta() + " marcado como realizado"
                    + (p.isConDesfase() ? " con desfase justificado." : "."));
            seleccionado = null;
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

    /** Carga de preventivos internos de un mes. */
    public static class CargaMes implements Serializable {

        private static final long serialVersionUID = 1L;
        private final int mes;
        private final long carga;

        CargaMes(int mes, long carga) {
            this.mes = mes;
            this.carga = carga;
        }

        public int getMes() { return mes; }
        public long getCarga() { return carga; }
        public boolean isSaturado() { return CalendarioReglas.saturado(carga); }
    }
}
