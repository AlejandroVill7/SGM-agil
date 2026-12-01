package sgm.comun.negocio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.comun.ReglaNegocioException;

@DisplayName("Alta de usuarios")
class UsuarioReglasTest {

    @Test
    @DisplayName("Acepta correos con forma usuario@dominio")
    void correoValido() {
        assertDoesNotThrow(() -> UsuarioReglas.validarCorreo("tecnico2@sigma.local"));
        assertDoesNotThrow(() -> UsuarioReglas.validarCorreo("  ana@sgm.gob.mx  "));
    }

    @Test
    @DisplayName("Rechaza correos vacíos o mal formados")
    void correoInvalido() {
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarCorreo(null));
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarCorreo("   "));
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarCorreo("sin-arroba"));
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarCorreo("dos@@arrobas"));
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarCorreo("con espacio@sigma.local"));
    }

    @Test
    @DisplayName("Contraseña de 8 o más caracteres que coincide con la confirmación")
    void contrasenaValida() {
        assertDoesNotThrow(() -> UsuarioReglas.validarContrasena("Sigma2026!", "Sigma2026!"));
    }

    @Test
    @DisplayName("Rechaza contraseña corta o distinta de la confirmación")
    void contrasenaInvalida() {
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarContrasena("corta", "corta"));
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarContrasena(null, null));
        assertThrows(ReglaNegocioException.class, () -> UsuarioReglas.validarContrasena("Sigma2026!", "Sigma2027!"));
    }
}
