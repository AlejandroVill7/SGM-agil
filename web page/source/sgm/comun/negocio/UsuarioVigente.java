package sgm.comun.negocio;

import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Usuario;


/** Obtiene el usuario actor desde la BD para validar permisos con datos vigentes, no con la sesión. */
public final class UsuarioVigente {

    private UsuarioVigente() {
    }

    public static Usuario requerir(UsuarioFacade facade, Long usuarioId) {
        Usuario u = facade.find(usuarioId);
        if (u == null || !u.isActivo()) {
            throw new ReglaNegocioException("Sesión no válida: vuelve a iniciar sesión.");
        }
        return u;
    }
}
