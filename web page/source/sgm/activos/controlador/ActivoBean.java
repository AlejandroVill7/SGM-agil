package sgm.activos.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.EstadoActivo;
import sgm.activos.modelo.TipoActivo;
import sgm.activos.negocio.ActivoReglas;
import sgm.activos.negocio.ActivoService;
import sgm.comun.modelo.Departamento;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;

/** Búsqueda (lista.xhtml) y alta/edición (form.xhtml) de activos. */
@Named
@ViewScoped
public class ActivoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private ActivoService activoService;

    @EJB
    private DepartamentoService departamentoService;

    @Inject
    private SesionBean sesion;

    // Búsqueda
    private String texto;
    private TipoActivo tipo;
    private Long departamentoFiltro;
    private List<Activo> resultados;

    // Formulario
    private Long id;
    private Activo activo;
    private Long departamentoId;

    public void buscar() {
        try {
            resultados = activoService.buscar(texto, tipo, departamentoFiltro);
        } catch (RuntimeException e) {
            FacesUtil.error(e);
        }
    }

    public void limpiar() {
        texto = null;
        tipo = null;
        departamentoFiltro = null;
        buscar();
    }

    public List<Activo> getResultados() {
        if (resultados == null) {
            buscar();
        }
        return resultados;
    }

    /** viewAction de form.xhtml: carga el activo a editar o prepara uno nuevo. */
    public String cargar() {
        if (activo != null) {
            return null;
        }
        if (id == null) {
            activo = new Activo();
            departamentoId = sesion.isJefeDepto() ? sesion.getDepartamentoId() : null;
            return null;
        }
        activo = activoService.obtener(id);
        if (activo == null) {
            FacesUtil.error("El activo solicitado no existe.");
            FacesUtil.conservarMensajes();
            return "/vistas/activos/lista?faces-redirect=true";
        }
        if (!isPuedeEditar(activo)) {
            FacesUtil.error("No puedes editar activos de otro departamento.");
            FacesUtil.conservarMensajes();
            return "/vistas/activos/lista?faces-redirect=true";
        }
        departamentoId = activo.getDepartamento().getId();
        return null;
    }

    public String guardar() {
        try {
            boolean nuevo = activo.getId() == null;
            Activo a = activoService.guardar(activo, departamentoId, sesion.getUsuarioId());
            FacesUtil.info((nuevo ? "Activo registrado: " : "Activo actualizado: ") + a.getEtiqueta());
            FacesUtil.conservarMensajes();
            return "/vistas/activos/lista?faces-redirect=true";
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public boolean isPuedeEditar(Activo a) {
        return sesion.isAutenticado() && ActivoReglas.puedeEditar(sesion.getRol(), sesion.getDepartamentoId(),
                a.getDepartamentoId());
    }

    /** Departamentos que el usuario puede asignar en el formulario. */
    public List<Departamento> getDepartamentosFormulario() {
        List<Departamento> todos = departamentoService.listarActivos();
        if (sesion.isJefeDepto()) {
            todos.removeIf(d -> !d.getId().equals(sesion.getDepartamentoId()));
        }
        return todos;
    }

    public List<Departamento> getDepartamentos() { return departamentoService.listar(); }
    public TipoActivo[] getTipos() { return TipoActivo.values(); }
    /** Estados que se pueden elegir a mano: todos menos el bloqueo por calidad, que lo maneja el sistema. */
    public List<EstadoActivo> getEstados() {
        return List.of(EstadoActivo.OPERATIVO, EstadoActivo.EN_REPARACION, EstadoActivo.FUERA_SERVICIO);
    }

    /** true si el activo del formulario está bloqueado por calidad (el combo de estado se deshabilita). */
    public boolean isBloqueado() {
        return activo != null && activo.getEstado() == EstadoActivo.BLOQUEADO;
    }

    /** Hoy en formato ISO, para los límites del campo de fecha de garantía. */
    public String getHoy() { return LocalDate.now().toString(); }
    /** Fecha más lejana aceptada para el fin de garantía (ver ActivoReglas.validarGarantia). */
    public String getMaxFinGarantia() {
        return LocalDate.now().plusYears(ActivoReglas.MAX_ANIOS_GARANTIA).toString();
    }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public TipoActivo getTipo() { return tipo; }
    public void setTipo(TipoActivo tipo) { this.tipo = tipo; }
    public Long getDepartamentoFiltro() { return departamentoFiltro; }
    public void setDepartamentoFiltro(Long departamentoFiltro) { this.departamentoFiltro = departamentoFiltro; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Activo getActivo() { return activo; }
    public Long getDepartamentoId() { return departamentoId; }
    public void setDepartamentoId(Long departamentoId) { this.departamentoId = departamentoId; }
}
