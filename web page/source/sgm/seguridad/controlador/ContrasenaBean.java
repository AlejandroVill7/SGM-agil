package sgm.seguridad.controlador;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import sgm.comun.negocio.UsuarioService;
import sgm.comun.util.FacesUtil;

/** "Mi contraseña" (vistas/cuenta/contrasena.xhtml): el usuario cambia su propia contraseña. */
@Named
@RequestScoped
public class ContrasenaBean {

    @EJB
    private UsuarioService usuarioService;

    @Inject
    private SesionBean sesion;

    private String actual;
    private String nueva;
    private String confirmacion;

    public String cambiar() {
        try {
            usuarioService.cambiarPropiaContrasena(sesion.getUsuarioId(), actual, nueva, confirmacion);
            FacesUtil.info("Tu contraseña se cambió. Úsala la próxima vez que inicies sesión.");
            FacesUtil.conservarMensajes();
            return "/index?faces-redirect=true";
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String getActual() { return actual; }
    public void setActual(String actual) { this.actual = actual; }
    public String getNueva() { return nueva; }
    public void setNueva(String nueva) { this.nueva = nueva; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
