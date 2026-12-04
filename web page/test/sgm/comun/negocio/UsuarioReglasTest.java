package sgm.comun.negocio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Usuario;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Rol;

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
    private Usuario ejemplo() {
        var u = new Usuario();
        u.setNombre("José Álvarez");
        u.setNumEmpleado("E1005");
        u.setRol(Rol.TECNICO);
        var d = new Departamento();
        d.setId(7L);
        u.setDepartamento(d);
        return u;
    }

    @Test
    void buscaSinAcentosNiMayusculasYPorEmpleado() {
        var u = ejemplo();
        assertTrue(UsuarioReglas.coincide(u, " JOSE alv ", null, null, null));
        assertTrue(UsuarioReglas.coincide(u, "e100", null, null, null));
        assertTrue(UsuarioReglas.coincide(u, null, null, null, null));
        assertFalse(UsuarioReglas.coincide(u, "María", null, null, null));
    }

    @Test
    void combinaDepartamentoRolYSituacion() {
        var u = ejemplo();
        var tecnico = Rol.TECNICO;
        assertTrue(UsuarioReglas.coincide(u, "jose", 7L, tecnico, true));
        assertFalse(UsuarioReglas.coincide(u, "jose", 8L, tecnico, true));
        assertFalse(UsuarioReglas.coincide(u, "jose", 7L, Rol.GERENCIA, true));
        assertFalse(UsuarioReglas.coincide(u, "jose", 7L, tecnico, false));
        u.setActivo(false);
        assertTrue(UsuarioReglas.coincide(u, "", null, null, false));
        u.setDepartamento(null);
        assertFalse(UsuarioReglas.coincide(u, "", 7L, null, null));
    }
}
