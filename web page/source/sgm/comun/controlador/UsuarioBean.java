package sgm.comun.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.DepartamentoService;
import sgm.comun.negocio.UsuarioService;
import sgm.comun.negocio.UsuarioReglas;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;

/**
 * Administración de usuarios (solo Gerencia):
 * lista y alta en vistas/usuarios/lista.xhtml; edición y restablecer contraseña en vistas/usuarios/form.xhtml.
 */
@Named
@ViewScoped
public class UsuarioBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String LISTA = "/vistas/usuarios/lista?faces-redirect=true";

    @EJB
    private UsuarioService usuarioService;

    @EJB
    private DepartamentoService departamentoService;

    @Inject
    private SesionBean sesion;

    private List<Usuario> usuarios;
    private String filtroTexto;
    private Long filtroDepartamento;
    private Rol filtroRol;
    private Boolean filtroActivo;

    // Campos del formulario (alta y edición)
    private Long id;
    private String numEmpleado;
    private String nombre;
    private String correo;
    private Rol rol;
    private Long departamentoId;
    private boolean activo;
    private String contrasena;
    private String confirmacion;

    // ---------- Lista ----------

    public List<Usuario> getUsuarios() {
        if (usuarios == null) {
            usuarios = usuarioService.listar();
        }
        return usuarios;
    }

    public List<Usuario> getResultados() {
        return getUsuarios().stream().filter(u -> UsuarioReglas.coincide(u, filtroTexto,
                filtroDepartamento, filtroRol, filtroActivo)).toList();
    }

    public void filtrar() {
        // Faces actualiza los filtros antes de volver a dibujar los resultados.
    }

    public void limpiarFiltros() {
        filtroTexto = null;
        filtroDepartamento = null;
        filtroRol = null;
        filtroActivo = null;
    }

    public String getFiltroTexto() { return filtroTexto; }
    public void setFiltroTexto(String valor) { filtroTexto = valor; }
    public Long getFiltroDepartamento() { return filtroDepartamento; }
    public void setFiltroDepartamento(Long valor) { filtroDepartamento = valor; }
    public Rol getFiltroRol() { return filtroRol; }
    public void setFiltroRol(Rol valor) { filtroRol = valor; }
    public Boolean getFiltroActivo() { return filtroActivo; }
    public void setFiltroActivo(Boolean valor) { filtroActivo = valor; }

    public String crear() {
        try {
            Usuario u = usuarioService.crear(numEmpleado, nombre, correo, contrasena, confirmacion, rol,
                    departamentoId, sesion.getUsuarioId());
            return volverALista("Usuario " + u.getNumEmpleado() + " registrado. Ya puede iniciar sesión.");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String cambiarActivo(Usuario u) {
        try {
            Usuario r = usuarioService.cambiarActivo(u.getId(), !u.isActivo(), sesion.getUsuarioId());
            return volverALista("Usuario " + r.getNumEmpleado() + (r.isActivo() ? " activado." : " desactivado."));
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    // ---------- Edición (form.xhtml) ----------

    /** viewAction de form.xhtml: carga los datos del usuario a editar. */
    public String cargar() {
        if (numEmpleado != null) {
            return null; // ya cargado (postback)
        }
        Usuario u = id == null ? null : usuarioService.obtener(id);
        if (u == null) {
            FacesUtil.error("El usuario solicitado no existe.");
            FacesUtil.conservarMensajes();
            return LISTA;
        }
        numEmpleado = u.getNumEmpleado();
        nombre = u.getNombre();
        correo = u.getCorreo();
        rol = u.getRol();
        departamentoId = u.getDepartamento().getId();
        activo = u.isActivo();
        return null;
    }

    public String guardar() {
        try {
            Usuario u = usuarioService.editar(id, nombre, correo, rol, departamentoId, sesion.getUsuarioId());
            if (u.getId().equals(sesion.getUsuarioId())) {
                sesion.iniciar(u); // refresca nombre y departamento en el encabezado
            }
            return volverALista("Usuario " + u.getNumEmpleado() + " actualizado.");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    public String restablecerContrasena() {
        try {
            Usuario u = usuarioService.restablecerContrasena(id, contrasena, confirmacion, sesion.getUsuarioId());
            return volverALista("Contraseña de " + u.getNumEmpleado() + " restablecida.");
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    private String volverALista(String mensaje) {
        FacesUtil.info(mensaje);
        FacesUtil.conservarMensajes();
        return LISTA;
    }

    // ---------- Combos ----------

    public Rol[] getRoles() { return Rol.values(); }
    public List<Departamento> getDepartamentos() { return departamentoService.listarActivos(); }

    /** true cuando Gerencia está viendo su propio usuario (no puede desactivarse ni quitarse el rol). */
    public boolean esUnoMismo(Usuario u) {
        return u.getId().equals(sesion.getUsuarioId());
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumEmpleado() { return numEmpleado; }
    public void setNumEmpleado(String numEmpleado) { this.numEmpleado = numEmpleado; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public Long getDepartamentoId() { return departamentoId; }
    public void setDepartamentoId(Long departamentoId) { this.departamentoId = departamentoId; }
    public boolean isActivo() { return activo; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
