package sgm.comun.negocio;

import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.DepartamentoFacade;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.util.Seguridad;
import sgm.comun.util.Texto;

/**
 * Administración de usuarios. Gerencia da de alta, edita, activa/desactiva y restablece contraseñas;
 * cualquier usuario puede cambiar su propia contraseña.
 */
@Stateless
public class UsuarioService {

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private DepartamentoFacade departamentoFacade;

    @EJB
    private BitacoraService bitacora;

    public List<Usuario> listar() {
        return usuarioFacade.listarOrdenados();
    }

    public Usuario obtener(Long id) {
        return usuarioFacade.find(id);
    }

    // ---------- Alta ----------

    /**
     * Registra un usuario nuevo. La contraseña se guarda como hash PBKDF2 con sal.
     *
     * @param actorId quien hace el alta (debe ser Gerencia)
     */
    public Usuario crear(String numEmpleado, String nombre, String correo, String contrasena, String confirmacion,
            Rol rol, Long departamentoId, Long actorId) {
        requerirGerencia(actorId);

        // Datos obligatorios y formato
        if (Texto.vacio(numEmpleado) || Texto.vacio(nombre) || rol == null) {
            throw new ReglaNegocioException("Número de empleado, nombre y rol son obligatorios.");
        }
        UsuarioReglas.validarCorreo(correo);
        UsuarioReglas.validarContrasena(contrasena, confirmacion);
        String num = numEmpleado.trim().toUpperCase();
        String mail = correo.trim().toLowerCase();

        // Que no se repitan
        if (usuarioFacade.existeNumEmpleado(num)) {
            throw new ReglaNegocioException("Ya existe un usuario con el número de empleado " + num + ".");
        }
        if (usuarioFacade.existeCorreo(mail, null)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo " + mail + ".");
        }
        Departamento dep = requerirDepartamentoActivo(departamentoId);

        // Guardar con la contraseña cifrada
        Usuario u = new Usuario();
        u.setNumEmpleado(num);
        u.setNombre(nombre.trim());
        u.setCorreo(mail);
        asignarContrasena(u, contrasena);
        u.setRol(rol);
        u.setDepartamento(dep);
        u.setActivo(true);
        usuarioFacade.createAndFlush(u);

        bitacora.registrar(actorId, "ALTA", BitacoraService.ENT_USUARIO, u.getId(),
                "Alta de usuario " + u + " (" + rol.getEtiqueta() + ", " + dep.getNombre() + ")");
        return u;
    }

    // ---------- Edición (Gerencia) ----------

    /** Cambia nombre, correo, rol y departamento. El número de empleado no cambia. */
    public Usuario editar(Long id, String nombre, String correo, Rol rol, Long departamentoId, Long actorId) {
        requerirGerencia(actorId);
        Usuario u = requerir(id);
        if (Texto.vacio(nombre) || rol == null) {
            throw new ReglaNegocioException("Nombre y rol son obligatorios.");
        }
        UsuarioReglas.validarCorreo(correo);
        String mail = correo.trim().toLowerCase();
        if (usuarioFacade.existeCorreo(mail, id)) {
            throw new ReglaNegocioException("Ya existe otro usuario con el correo " + mail + ".");
        }
        if (id.equals(actorId) && rol != Rol.GERENCIA) {
            throw new ReglaNegocioException("No puedes quitarte a ti mismo el rol de Gerencia.");
        }
        Departamento dep = requerirDepartamentoActivo(departamentoId);

        String antes = u.getRol().getEtiqueta() + ", " + u.getDepartamento().getNombre();
        u.setNombre(nombre.trim());
        u.setCorreo(mail);
        u.setRol(rol);
        u.setDepartamento(dep);
        bitacora.registrar(actorId, "EDICION", BitacoraService.ENT_USUARIO, id,
                "Edición de usuario " + u + " (" + antes + " → " + rol.getEtiqueta() + ", " + dep.getNombre() + ")");
        return u;
    }

    /** Activa o desactiva un usuario; uno inactivo no puede iniciar sesión. */
    public Usuario cambiarActivo(Long id, boolean activo, Long actorId) {
        requerirGerencia(actorId);
        Usuario u = requerir(id);
        if (id.equals(actorId) && !activo) {
            throw new ReglaNegocioException("No puedes desactivar tu propio usuario.");
        }
        u.setActivo(activo);
        bitacora.registrar(actorId, activo ? "ACTIVAR" : "DESACTIVAR", BitacoraService.ENT_USUARIO, id,
                (activo ? "Se activó " : "Se desactivó ") + u);
        return u;
    }

    /** Gerencia asigna una contraseña nueva a un usuario (por ejemplo, si la olvidó). */
    public Usuario restablecerContrasena(Long id, String contrasena, String confirmacion, Long actorId) {
        requerirGerencia(actorId);
        Usuario u = requerir(id);
        UsuarioReglas.validarContrasena(contrasena, confirmacion);
        asignarContrasena(u, contrasena);
        bitacora.registrar(actorId, "RESTABLECER_CONTRASENA", BitacoraService.ENT_USUARIO, id,
                "Se restableció la contraseña de " + u);
        return u;
    }

    // ---------- Mi contraseña (cualquier usuario) ----------

    /** El usuario cambia su propia contraseña; debe escribir la actual. */
    public void cambiarPropiaContrasena(Long usuarioId, String actual, String nueva, String confirmacion) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (!Seguridad.verificar(actual, u.getSalt(), u.getPasswordHash())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }
        UsuarioReglas.validarContrasena(nueva, confirmacion);
        if (nueva.equals(actual)) {
            throw new ReglaNegocioException("La contraseña nueva debe ser distinta de la actual.");
        }
        asignarContrasena(u, nueva);
        bitacora.registrar(usuarioId, "CAMBIO_CONTRASENA", BitacoraService.ENT_USUARIO, usuarioId,
                u + " cambió su contraseña");
    }

    // ---------- Apoyo ----------

    private void requerirGerencia(Long actorId) {
        Usuario actor = UsuarioVigente.requerir(usuarioFacade, actorId);
        if (actor.getRol() != Rol.GERENCIA) {
            throw new ReglaNegocioException("Solo Gerencia puede administrar usuarios.");
        }
    }

    private Usuario requerir(Long id) {
        Usuario u = usuarioFacade.find(id);
        if (u == null) {
            throw new ReglaNegocioException("El usuario no existe.");
        }
        return u;
    }

    private Departamento requerirDepartamentoActivo(Long departamentoId) {
        Departamento dep = departamentoFacade.find(departamentoId);
        if (dep == null || !dep.isActivo()) {
            throw new ReglaNegocioException("Selecciona un departamento activo.");
        }
        return dep;
    }

    /** Genera una sal nueva y guarda el hash de la contraseña. */
    private static void asignarContrasena(Usuario u, String contrasena) {
        String sal = Seguridad.nuevaSal();
        u.setSalt(sal);
        u.setPasswordHash(Seguridad.hash(contrasena, sal));
    }
}
