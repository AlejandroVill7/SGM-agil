package sgm.seguridad.controlador;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import sgm.comun.modelo.Usuario;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.negocio.AuthService;

/** Formulario de inicio de sesión. */
@Named
@RequestScoped
public class LoginBean {

    @EJB
    private AuthService authService;

    @Inject
    private SesionBean sesion;

    private String identificador;
    private String password;

    public String entrar() {
        Usuario u;
        try {
            u = authService.autenticar(identificador, password);
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
        if (u == null) {
            FacesUtil.error("Número de empleado/correo o contraseña incorrectos.");
            return null;
        }
        // Evita fijación de sesión: nuevo identificador de sesión tras autenticar.
        ((HttpServletRequest) FacesContext.getCurrentInstance().getExternalContext().getRequest()).changeSessionId();
        sesion.iniciar(u);
        FacesUtil.info("Bienvenido(a), " + u.getNombre() + ".");
        FacesUtil.conservarMensajes();
        return "/index?faces-redirect=true";
    }

    /** Si ya hay sesión, el login manda directo al índice. */
    public String redirigirSiAutenticado() {
        return sesion.isAutenticado() ? "/index?faces-redirect=true" : null;
    }

    public String getIdentificador() { return identificador; }
    public void setIdentificador(String identificador) { this.identificador = identificador; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
