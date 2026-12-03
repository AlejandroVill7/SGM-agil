package sgm.seguridad.filtro;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.comun.modelo.Rol;

@DisplayName("Restricción de páginas por rol")
class AuthFilterTest {

    @Test
    @DisplayName("Login, error y recursos son públicos")
    void publicas() {
        assertTrue(AuthFilter.esPublica("/login.xhtml"));
        assertTrue(AuthFilter.esPublica("/jakarta.faces.resource/sigma.css.xhtml"));
        assertFalse(AuthFilter.esPublica("/index.xhtml"));
    }

    @Test
    @DisplayName("Bitácora solo para Gerencia y Calidad")
    void bitacora() {
        assertTrue(AuthFilter.permitido("/vistas/auditoria/bitacora.xhtml", Rol.GERENCIA));
        assertTrue(AuthFilter.permitido("/vistas/auditoria/bitacora.xhtml", Rol.CALIDAD));
        assertFalse(AuthFilter.permitido("/vistas/auditoria/bitacora.xhtml", Rol.TECNICO));
        assertFalse(AuthFilter.permitido("/vistas/auditoria/bitacora.xhtml", Rol.ENCARGADO_MANT));
    }

    @Test
    @DisplayName("Usuarios solo para Gerencia")
    void usuarios() {
        assertTrue(AuthFilter.permitido("/vistas/usuarios/lista.xhtml", Rol.GERENCIA));
        assertFalse(AuthFilter.permitido("/vistas/usuarios/lista.xhtml", Rol.ENCARGADO_MANT));
        assertFalse(AuthFilter.permitido("/vistas/usuarios/lista.xhtml", Rol.TECNICO));
    }

    @Test
    @DisplayName("Técnico no edita activos; todos consultan el calendario")
    void otras() {
        assertFalse(AuthFilter.permitido("/vistas/activos/form.xhtml", Rol.TECNICO));
        assertTrue(AuthFilter.permitido("/vistas/activos/form.xhtml", Rol.JEFE_DEPTO));
        assertTrue(AuthFilter.permitido("/vistas/calendario/calendario.xhtml", Rol.CALIDAD));
    }

    @Test
    void departamentosParaTodosMenosElTecnico() {
        assertFalse(AuthFilter.permitido("/vistas/departamentos/lista.xhtml", Rol.TECNICO));
        assertTrue(AuthFilter.permitido("/vistas/departamentos/lista.xhtml", Rol.GERENCIA));
        assertTrue(AuthFilter.permitido("/vistas/departamentos/lista.xhtml", Rol.JEFE_DEPTO));
        assertTrue(AuthFilter.permitido("/vistas/departamentos/lista.xhtml", Rol.ENCARGADO_MANT));
        assertTrue(AuthFilter.permitido("/vistas/departamentos/lista.xhtml", Rol.CALIDAD));
    }
}
