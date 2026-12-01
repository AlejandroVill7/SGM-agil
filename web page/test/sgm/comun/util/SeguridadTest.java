package sgm.comun.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Hash de contraseñas PBKDF2")
class SeguridadTest {

    @Test
    @DisplayName("Verifica la contraseña correcta y rechaza una incorrecta")
    void verifica() {
        String sal = Seguridad.nuevaSal();
        String hash = Seguridad.hash("Sigma2026!", sal);
        assertTrue(Seguridad.verificar("Sigma2026!", sal, hash));
        assertFalse(Seguridad.verificar("sigma2026!", sal, hash));
        assertFalse(Seguridad.verificar(null, sal, hash));
    }

    @Test
    @DisplayName("Sales distintas producen hashes distintos; el hash es determinista")
    void salDistinta() {
        String s1 = Seguridad.nuevaSal();
        String s2 = Seguridad.nuevaSal();
        assertNotEquals(s1, s2);
        assertNotEquals(Seguridad.hash("Sigma2026!", s1), Seguridad.hash("Sigma2026!", s2));
        assertEquals(Seguridad.hash("x", s1), Seguridad.hash("x", s1));
    }

    @Test
    @DisplayName("Coincide con un hash de la semilla SQL (usuario E1001)")
    void semilla() {
        assertTrue(Seguridad.verificar("Sigma2026!", "48qbIRdZ3HEQIiaMGgaV8A==",
                "7TCq0N9/Y52Ps2i5nZTwixG09A/MUyYeHhfW1sX7wSc="));
    }
}
