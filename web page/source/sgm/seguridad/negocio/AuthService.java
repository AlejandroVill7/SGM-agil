package sgm.seguridad.negocio;

import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.util.Seguridad;
import sgm.comun.util.Texto;

/** Autenticación contra la tabla usuarios (PBKDF2WithHmacSHA256). */
@Stateless
public class AuthService {

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private BitacoraService bitacora;

    /**
     * Autentica por número de empleado o correo.
     *
     * @return el usuario autenticado, o null si las credenciales no son válidas (queda en bitácora).
     */
    public Usuario autenticar(String identificador, String password) {
        if (Texto.vacio(identificador) || Texto.vacio(password)) {
            return null;
        }
        String id = identificador.trim();
        Usuario u = usuarioFacade.buscarPorIdentificador(id);
        if (u == null || !u.isActivo() || !Seguridad.verificar(password, u.getSalt(), u.getPasswordHash())) {
            bitacora.registrar(null, "LOGIN_FALLIDO", BitacoraService.ENT_SESION, null,
                    "Intento fallido con identificador «" + id + "»");
            return null;
        }
        bitacora.registrar(u.getId(), "LOGIN", BitacoraService.ENT_SESION, u.getId(),
                "Inicio de sesión de " + u.getNombre() + " (" + u.getRol() + ")");
        return u;
    }

    public void registrarSalida(Long usuarioId) {
        bitacora.registrar(usuarioId, "LOGOUT", BitacoraService.ENT_SESION, usuarioId, "Cierre de sesión");
    }

    public Usuario obtener(Long id) {
        return usuarioFacade.find(id);
    }

    public List<Usuario> listarPorRol(Rol rol) {
        return usuarioFacade.listarPorRol(rol);
    }
}
