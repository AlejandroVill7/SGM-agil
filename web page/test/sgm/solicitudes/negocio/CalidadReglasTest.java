package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;
import sgm.solicitudes.modelo.EstadoSolicitud;

class CalidadReglasTest {
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 3, 10, 30, 0);

    @Test
    void permisosPorRolEstadoYValidacion() {
        for (Rol rol : Rol.values()) {
            for (EstadoSolicitud estado : EstadoSolicitud.values()) {
                boolean permitido = rol == Rol.CALIDAD && (estado == EstadoSolicitud.EN_PROCESO
                        || estado == EstadoSolicitud.ESPERA_PROVEEDOR);
                assertEquals(permitido, CalidadReglas.puedeValidar(rol, true, estado, false));
                assertFalse(CalidadReglas.puedeValidar(rol, false, estado, false));
                assertFalse(CalidadReglas.puedeValidar(rol, true, estado, true));
            }
        }
        assertFalse(CalidadReglas.puedeValidar(null, true, EstadoSolicitud.EN_PROCESO, false));
        assertFalse(CalidadReglas.puedeValidar(Rol.CALIDAD, true, null, false));
    }

    @Test
    void requiereValidacionAntesDeConcluir() {
        assertTrue(CalidadReglas.requiereValidacion(true, false));
        assertFalse(CalidadReglas.requiereValidacion(true, true));
        assertFalse(CalidadReglas.requiereValidacion(false, false));
        assertFalse(CalidadReglas.requiereValidacion(false, true));
    }

    private static final byte[] IMAGEN = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    private static String dataUrl(byte[] bytes) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void firmaDeterministaYTodosLosDatosParticipan() {
        String firma = CalidadReglas.firmar("folio", "E1004", FECHA, "Aprobado", IMAGEN);
        assertTrue(firma.matches("[0-9a-f]{64}"));
        assertEquals(firma, CalidadReglas.firmar("folio", "E1004", FECHA, "Aprobado", IMAGEN));
        assertNotEquals(firma, CalidadReglas.firmar("otro", "E1004", FECHA, "Aprobado", IMAGEN));
        assertNotEquals(firma, CalidadReglas.firmar("folio", "E1005", FECHA, "Aprobado", IMAGEN));
        assertNotEquals(firma, CalidadReglas.firmar("folio", "E1004", FECHA.plusSeconds(1), "Aprobado", IMAGEN));
        assertNotEquals(firma, CalidadReglas.firmar("folio", "E1004", FECHA, "Revisado", IMAGEN));
        assertNotEquals(firma, CalidadReglas.firmar("folio", "E1004", FECHA, "Aprobado", new byte[] {9}));
        assertEquals(firma, CalidadReglas.firmar("folio", "E1004", FECHA.plusNanos(99), "Aprobado", IMAGEN));
        assertEquals(CalidadReglas.firmar("folio", "E1004", FECHA, "", IMAGEN),
                CalidadReglas.firmar("folio", "E1004", FECHA, null, IMAGEN));
        assertEquals(CalidadReglas.firmar("folio", "E1004", FECHA, "", null),
                CalidadReglas.firmar("folio", "E1004", FECHA, "", new byte[0]));
    }

    @Test
    void decodificaUnPngValido() {
        assertArrayEquals(IMAGEN, CalidadReglas.decodificarFirma(dataUrl(IMAGEN)));
    }

    @Test
    void rechazaFirmasVaciasOInvalidas() {
        for (String vacia : new String[] {null, "", "   "}) {
            assertEquals("Dibuja tu firma antes de confirmar.",
                    assertThrows(ReglaNegocioException.class, () -> CalidadReglas.decodificarFirma(vacia)).getMessage());
        }
        String[] invalidas = {
            "hola",
            "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(IMAGEN),
            "data:image/png;base64,###no-es-base64###",
            dataUrl(new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9}),          // sin firma PNG
            dataUrl(new byte[] {(byte) 0x89, 'P', 'N'}),               // demasiado corto
            dataUrl(Arrays.copyOf(IMAGEN, 300 * 1024 + 1)),            // pasa de 300 KB
        };
        for (String invalida : invalidas) {
            assertEquals("La firma no es una imagen válida.",
                    assertThrows(ReglaNegocioException.class, () -> CalidadReglas.decodificarFirma(invalida)).getMessage());
        }
    }

    @Test
    void firmaCortaAgrupada() {
        assertEquals("0123 4567 89ab cdef", CalidadReglas.firmaCorta("0123456789abcdef".repeat(4)));
        assertEquals("", CalidadReglas.firmaCorta(null));
        assertEquals("", CalidadReglas.firmaCorta(""));
    }
}
