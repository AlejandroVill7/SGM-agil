package sgm.seguridad.controlador;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.seguridad.filtro.AuthFilter;
import sgm.seguridad.negocio.AuthService;

/** Usuario autenticado y permisos de la sesión (se usan en el menú y en las vistas). */
@Named
@SessionScoped
public class SesionBean implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Atributos de HttpSession que lee AuthFilter. */
    public static final String ATTR_USUARIO_ID = "sgm.usuarioId";
    public static final String ATTR_ROL = "sgm.rol";

    @EJB
    private AuthService authService;

    private Usuario usuario;

    public void iniciar(Usuario u) {
        this.usuario = u;
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        ec.getSessionMap().put(ATTR_USUARIO_ID, u.getId());
        ec.getSessionMap().put(ATTR_ROL, u.getRol().name());
    }

    public String cerrarSesion() {
        if (usuario != null) {
            try {
                authService.registrarSalida(usuario.getId());
            } catch (RuntimeException e) {
                // La salida no debe fallar por la bitácora.
            }
        }
        usuario = null;
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/login?faces-redirect=true";
    }

    public boolean isAutenticado() { return usuario != null; }
    public Usuario getUsuario() { return usuario; }
    public Long getUsuarioId() { return usuario == null ? null : usuario.getId(); }
    public String getNombre() { return usuario == null ? "" : usuario.getNombre(); }
    public Rol getRol() { return usuario == null ? null : usuario.getRol(); }
    public String getRolEtiqueta() { return usuario == null ? "" : usuario.getRol().getEtiqueta(); }

    public Long getDepartamentoId() {
        return usuario == null || usuario.getDepartamento() == null ? null : usuario.getDepartamento().getId();
    }

    public String getDepartamentoNombre() {
        return usuario == null || usuario.getDepartamento() == null ? "" : usuario.getDepartamento().getNombre();
    }

    private boolean es(Rol... roles) {
        if (usuario == null) {
            return false;
        }
        for (Rol r : roles) {
            if (usuario.getRol() == r) {
                return true;
            }
        }
        return false;
    }

    public boolean isGerencia() { return es(Rol.GERENCIA); }
    public boolean isJefeDepto() { return es(Rol.JEFE_DEPTO); }
    public boolean isEncargado() { return es(Rol.ENCARGADO_MANT); }
    public boolean isCalidad() { return es(Rol.CALIDAD); }
    public boolean isTecnico() { return es(Rol.TECNICO); }

    public boolean isPuedeEditarActivos() { return es(Rol.GERENCIA, Rol.JEFE_DEPTO, Rol.ENCARGADO_MANT); }
    public boolean isPuedeCrearSolicitud() { return es(Rol.GERENCIA, Rol.JEFE_DEPTO, Rol.ENCARGADO_MANT, Rol.TECNICO); }
    public boolean isPuedeGestionarSolicitudes() { return es(Rol.GERENCIA, Rol.ENCARGADO_MANT); }
    public boolean isPuedeEditarCalendario() { return es(Rol.JEFE_DEPTO, Rol.ENCARGADO_MANT); }
    public boolean isPuedeVerBitacora() { return es(Rol.GERENCIA, Rol.CALIDAD); }
    public boolean isPuedeAdministrarCatalogo() { return es(Rol.GERENCIA, Rol.ENCARGADO_MANT); }
    public boolean isPuedeAdministrarUsuarios() { return es(Rol.GERENCIA); }
}
