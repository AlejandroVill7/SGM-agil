package sgm.comun.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;
import sgm.comun.modelo.Departamento;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;

/** Catálogo simple de departamentos: alta, edición del nombre y activar/desactivar. */
@Named
@ViewScoped
public class DepartamentoBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String LISTA = "/vistas/departamentos/lista?faces-redirect=true";

    @EJB
    private DepartamentoService departamentoService;

    @Inject
    private SesionBean sesion;

    private List<Departamento> departamentos;

    // Formulario: si editandoId es null se da de alta; si no, se edita ese departamento.
    private Long editandoId;
    private String clave;
    private String nombre;

    public List<Departamento> getDepartamentos() {
        if (departamentos == null) {
            departamentos = departamentoService.listar();
        }
        return departamentos;
    }

    /** "Editar" en la tabla: pasa los datos del departamento al formulario. */
    public void seleccionar(Departamento d) {
        editandoId = d.getId();
        clave = d.getClave();
        nombre = d.getNombre();
    }

    public String guardar() {
        try {
            Departamento d = editandoId == null
                    ? departamentoService.crear(clave, nombre, sesion.getUsuarioId())
                    : departamentoService.editar(editandoId, nombre, sesion.getUsuarioId());
            FacesUtil.info("Departamento " + d.getClave() + (editandoId == null ? " registrado." : " actualizado."));
            FacesUtil.conservarMensajes();
            return LISTA;
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String cambiarActivo(Departamento d) {
        try {
            departamentoService.cambiarActivo(d.getId(), !d.isActivo(), sesion.getUsuarioId());
            FacesUtil.info("Departamento " + d.getClave() + (d.isActivo() ? " desactivado." : " activado."));
            FacesUtil.conservarMensajes();
            return LISTA;
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public boolean isEditando() { return editandoId != null; }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
