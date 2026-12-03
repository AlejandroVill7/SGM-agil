package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;
import sgm.solicitudes.modelo.EstadoSolicitud;

@DisplayName("Evidencias fotográficas")
class EvidenciaReglasTest {

    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0};
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};

    @Test
    @DisplayName("Reconoce JPG, PNG y WEBP por su contenido")
    void formatos() {
        assertEquals("jpg", EvidenciaReglas.formatoImagen(JPG));
        assertEquals("png", EvidenciaReglas.formatoImagen(PNG));
        assertEquals("webp", EvidenciaReglas.formatoImagen(WEBP));
        assertNull(EvidenciaReglas.formatoImagen(PDF));
        assertNull(EvidenciaReglas.formatoImagen(new byte[0]));
    }

    @Test
    @DisplayName("Rechaza archivos vacíos, que no son foto o de más de 10 MB")
    void validar() {
        assertEquals("png", EvidenciaReglas.validarFoto("a.png", PNG));
        assertEquals("jpg", EvidenciaReglas.validarFoto("renombrado.png", JPG));   // manda el contenido, no el nombre
        assertThrows(ReglaNegocioException.class, () -> EvidenciaReglas.validarFoto("v.jpg", new byte[0]));
        assertThrows(ReglaNegocioException.class, () -> EvidenciaReglas.validarFoto("doc.jpg", PDF));
        byte[] grande = new byte[(int) EvidenciaReglas.MAX_BYTES + 1];
        System.arraycopy(JPG, 0, grande, 0, JPG.length);
        assertThrows(ReglaNegocioException.class, () -> EvidenciaReglas.validarFoto("grande.jpg", grande));
    }

    @Test
    @DisplayName("Suben fotos el solicitante, el técnico asignado y los gestores; no Calidad ni en canceladas")
    void puedeSubir() {
        assertTrue(EvidenciaReglas.puedeSubir(Rol.JEFE_DEPTO, true, false, EstadoSolicitud.PENDIENTE));
        assertTrue(EvidenciaReglas.puedeSubir(Rol.TECNICO, false, true, EstadoSolicitud.EN_PROCESO));
        assertTrue(EvidenciaReglas.puedeSubir(Rol.ENCARGADO_MANT, false, false, EstadoSolicitud.CONCLUIDO));
        assertFalse(EvidenciaReglas.puedeSubir(Rol.TECNICO, false, false, EstadoSolicitud.EN_PROCESO));
        assertFalse(EvidenciaReglas.puedeSubir(Rol.JEFE_DEPTO, false, false, EstadoSolicitud.PENDIENTE));
        assertFalse(EvidenciaReglas.puedeSubir(Rol.CALIDAD, false, false, EstadoSolicitud.PENDIENTE));
        assertFalse(EvidenciaReglas.puedeSubir(Rol.GERENCIA, false, false, EstadoSolicitud.CANCELADO));
    }

    @Test
    @DisplayName("Quitan una foto quien la subió y los gestores")
    void puedeQuitar() {
        assertTrue(EvidenciaReglas.puedeQuitar(Rol.TECNICO, true));
        assertTrue(EvidenciaReglas.puedeQuitar(Rol.GERENCIA, false));
        assertFalse(EvidenciaReglas.puedeQuitar(Rol.JEFE_DEPTO, false));
    }

    @Test
    @DisplayName("Tamaño legible")
    void tamano() {
        assertEquals("512 B", EvidenciaReglas.tamanoLegible(512));
        assertEquals("2 KB", EvidenciaReglas.tamanoLegible(2048));
        assertEquals("3.3 MB", EvidenciaReglas.tamanoLegible(3_500_000));
    }
}
