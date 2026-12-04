package sgm.comun.negocio;

import java.text.Normalizer;
import java.util.Locale;
import sgm.comun.modelo.Usuario;
import sgm.comun.modelo.Rol;
import sgm.comun.ReglaNegocioException;
import sgm.comun.util.Texto;

/** Reglas puras del alta de usuarios (sin contenedor, se prueban con JUnit). */
public final class UsuarioReglas {

    /** Longitud mínima de la contraseña. */
    public static final int MIN_CONTRASENA = 8;

    private UsuarioReglas() {
    }

    /** Combina los filtros; un valor vacío significa todos. */
    public static boolean coincide(Usuario usuario, String texto, Long departamento, Rol rol, Boolean activo) {
        String buscado = normalizar(texto);
        return (normalizar(usuario.getNombre()).contains(buscado)
                || normalizar(usuario.getNumEmpleado()).contains(buscado))
                && (departamento == null || usuario.getDepartamento() != null
                    && departamento.equals(usuario.getDepartamento().getId()))
                && (rol == null || rol == usuario.getRol())
                && (activo == null || activo == usuario.isActivo());
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    /** El correo es obligatorio y debe tener la forma usuario@dominio. */
    public static void validarCorreo(String correo) {
        if (Texto.vacio(correo)) {
            throw new ReglaNegocioException("El correo es obligatorio.");
        }
        if (!correo.trim().matches("[^@\\s]+@[^@\\s]+")) {
            throw new ReglaNegocioException("El correo no es válido (ejemplo: nombre@sigma.local).");
        }
    }

    /** La contraseña debe tener al menos 8 caracteres y coincidir con la confirmación. */
    public static void validarContrasena(String contrasena, String confirmacion) {
        if (contrasena == null || contrasena.length() < MIN_CONTRASENA) {
            throw new ReglaNegocioException("La contraseña debe tener al menos " + MIN_CONTRASENA + " caracteres.");
        }
        if (!contrasena.equals(confirmacion)) {
            throw new ReglaNegocioException("La contraseña y su confirmación no coinciden.");
        }
    }
}
