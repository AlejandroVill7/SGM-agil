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

/** Catálogo simple de departamentos. */
@Named
@ViewScoped
public class DepartamentoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private DepartamentoService departamentoService;

    @Inject
    private SesionBean sesion;

    private List<Departamento> departamentos;
    private String clave;
    private String nombre;

    public List<Departamento> getDepartamentos() {
        if (departamentos == null) {
            departamentos = departamentoService.listar();
        }
        return departamentos;
    }

    public String crear() {
        try {
            Departamento d = departamentoService.crear(clave, nombre, sesion.getUsuarioId());
            FacesUtil.info("Departamento " + d.getClave() + " registrado.");
            FacesUtil.conservarMensajes();
            return "/vistas/departamentos/lista?faces-redirect=true";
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
            return "/vistas/departamentos/lista?faces-redirect=true";
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
