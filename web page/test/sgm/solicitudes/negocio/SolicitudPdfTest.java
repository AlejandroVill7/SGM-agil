package sgm.solicitudes.negocio;

import static org.junit.jupiter.api.Assertions.*;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.modelo.Bitacora;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.EvidenciaMantenimiento;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoEvidencia;
import sgm.solicitudes.modelo.TipoSolicitud;

@DisplayName("PDF de la solicitud")
@SuppressWarnings("deprecation")   // API com.lowagie de OpenPDF 2.x
class SolicitudPdfTest {

    private static final LocalDateTime EMISION = LocalDateTime.of(2026, 12, 3, 10, 30);

    private static Usuario usuario(long id, String nombre, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre(nombre);
        u.setRol(rol);
        return u;
    }

    private static SolicitudMantenimiento solicitud() {
        Departamento d = new Departamento();
        d.setId(1L);
        d.setNombre("Química");

        Activo a = new Activo();
        a.setId(7L);
        a.setCodigoInterno("EQ-QUI-004");
        a.setNombre("Espectrofotómetro de absorción atómica");
        a.setNumeroInventario("INV-2019-0341");
        a.setNumeroSerie("SN-88213");
        a.setMarca("Agilent");
        a.setModelo("240FS");
        a.setDepartamento(d);
        a.setGarantiaVigente(true);
        a.setFechaFinGarantia(LocalDate.of(2027, 3, 31));
        a.setPolizaActiva(false);
        a.setEstado(EstadoActivo.EN_REPARACION);

        SolicitudMantenimiento s = new SolicitudMantenimiento();
        s.setId(42L);
        s.setFolio("3f2a9c1e-5b7d-4e21-9a0c-1d2e3f4a5b6c");
        s.setTipo(TipoSolicitud.CORRECTIVO);
        s.setActivo(a);
        s.setDepartamento(d);
        s.setSolicitante(usuario(2, "María Pérez Ñúñez", Rol.JEFE_DEPTO));
        s.setTecnico(usuario(5, "José Ramírez", Rol.TECNICO));
        s.setAutorizadaPor(usuario(1, "Ana Gómez", Rol.GERENCIA));
        s.setDescripcion("La lámpara de cátodo hueco no enciende; el equipo marca error de calibración.");
        s.setPrioridad(Prioridad.ALTA);
        s.setEstado(EstadoSolicitud.EN_PROCESO);
        s.setEjecutor(Ejecutor.INTERNO);
        s.setExcepcionGarantia(true);
        s.setMotivoExcepcion("El proveedor no tiene técnico disponible en Oaxaca.");
        s.setFechaSolicitud(LocalDateTime.of(2026, 11, 28, 9, 15));
        s.setFechaInicio(LocalDateTime.of(2026, 11, 29, 11, 0));
        return s;
    }

    private static byte[] generar(SolicitudMantenimiento s, List<Bitacora> historial,
            List<EvidenciaMantenimiento> evidencias) throws IOException {
        Path logo = Path.of("web/resources/img/logo-sgm-600.png");
        byte[] bytesLogo = Files.exists(logo) ? Files.readAllBytes(logo) : null;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new SolicitudPdf(s, historial, evidencias, bytesLogo, EMISION).escribir(out);
        return out.toByteArray();
    }

    private static String texto(byte[] pdf) throws IOException {
        PdfReader reader = new PdfReader(pdf);
        try {
            StringBuilder sb = new StringBuilder();
            PdfTextExtractor ext = new PdfTextExtractor(reader);
            for (int p = 1; p <= reader.getNumberOfPages(); p++) {
                sb.append(ext.getTextFromPage(p)).append('\n');
            }
            return sb.toString();
        } finally {
            reader.close();
        }
    }

    @Test
    void incluyeFirmaDigitalDeCalidad() throws IOException {
        SolicitudMantenimiento s = solicitud();
        s.setCalidadValidadaPor(usuario(4, "Laura Calidad", Rol.CALIDAD));
        s.setCalidadFecha(EMISION);
        s.setCalidadFirma(CalidadReglas.firmar(s.getFolio(), "E1004", EMISION, "Aprobado", null));
        String t = texto(generar(s, List.of(), List.of()));
        assertTrue(t.contains("Laura Calidad"));
        assertTrue(t.contains("Firmado digitalmente el"));
        assertTrue(t.contains("03/12/2026 10:30"));
        assertTrue(t.contains(CalidadReglas.firmaCorta(s.getCalidadFirma())));
    }

    @Test
    void dibujaLaFirmaDeCalidadCuandoHayImagen() throws IOException {
        SolicitudMantenimiento s = solicitud();
        s.setCalidadValidadaPor(usuario(4, "Laura Calidad", Rol.CALIDAD));
        s.setCalidadFecha(EMISION);
        s.setCalidadFirmaImagen(pngPequeno());
        s.setCalidadFirma(CalidadReglas.firmar(s.getFolio(), "E1004", EMISION, "", s.getCalidadFirmaImagen()));
        byte[] conImagen = generar(s, List.of(), List.of());
        assertTrue(texto(conImagen).contains("Firmado digitalmente el"));
        assertEquals(1, imagenesDelPdf(conImagen) - imagenesDelPdf(generar(solicitud(), List.of(), List.of())));
    }

    /** PNG de 40 x 15 px generado con Java: la firma de prueba. */
    private static byte[] pngPequeno() throws IOException {
        BufferedImage img = new BufferedImage(40, 15, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.drawLine(2, 12, 38, 3);
        g.dispose();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bytes);
        return bytes.toByteArray();
    }

    /** Cuenta los objetos imagen (XObject) que tiene el PDF. */
    private static int imagenesDelPdf(byte[] pdf) {
        String crudo = new String(pdf, StandardCharsets.ISO_8859_1);
        return crudo.split("/Subtype\\s*/Image", -1).length - 1;
    }

    @Test
    @DisplayName("Genera un PDF con encabezado, datos, activo, historial, evidencias y firmas")
    void generaPdfCompleto() throws IOException {
        SolicitudMantenimiento s = solicitud();
        Usuario encargado = usuario(3, "Luis Hernández", Rol.ENCARGADO_MANT);
        List<Bitacora> historial = List.of(
                new Bitacora(s.getSolicitante(), "CREAR", "solicitudes_mantenimiento", 42L, "Solicitud registrada."),
                new Bitacora(encargado, "ASIGNAR_TECNICO", "solicitudes_mantenimiento", 42L, "Técnico: José Ramírez"));
        EvidenciaMantenimiento ev = new EvidenciaMantenimiento();
        ev.setTipo(TipoEvidencia.FOTO);
        ev.setSubidoPor(encargado);
        ev.setFecha(LocalDateTime.of(2026, 11, 29, 12, 5));
        ev.setTamanoBytes(345_678);

        byte[] pdf = generar(s, historial, List.of(ev));

        assertTrue(pdf.length > 1000, "El PDF no debe estar vacío");
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));

        String t = texto(pdf);
        assertTrue(t.contains("Servicio Geológico Mexicano"), "encabezado con acentos");
        assertTrue(t.contains("Centro Experimental Oaxaca"));
        assertTrue(t.contains("Solicitud de mantenimiento"));
        assertTrue(t.contains("3F2A9C1E"), "folio corto");
        assertTrue(t.contains("3f2a9c1e-5b7d-4e21-9a0c-1d2e3f4a5b6c"), "folio completo");
        assertTrue(t.contains("Correctivo") && t.contains("Alta") && t.contains("En proceso"));
        assertTrue(t.contains("María Pérez Ñúñez"), "solicitante con acentos y ñ");
        assertTrue(t.contains("cátodo hueco"), "descripción de la falla");
        assertTrue(t.contains("técnico disponible en Oaxaca"), "motivo de la excepción");
        assertTrue(t.contains("EQ-QUI-004") && t.contains("INV-2019-0341") && t.contains("Agilent / 240FS"));
        assertTrue(t.contains("31/03/2027"), "fin de garantía");
        assertTrue(t.contains("ASIGNAR_TECNICO"), "historial");
        assertTrue(t.contains("Fotografía") && t.contains("Luis Hernández"), "evidencias");
        assertTrue(t.contains("Vo. Bo. Gerencia") && t.contains("Encargado de mantenimiento"), "firmas");
        assertTrue(t.contains("Documento generado por SIGMA-SGM el 03/12/2026 10:30"), "pie");
        assertTrue(t.contains("Página 1 de"), "numeración de páginas");
    }

    @Test
    @DisplayName("Sin historial, sin evidencias, sin técnico ni logo también se genera")
    void generaPdfMinimo() throws IOException {
        SolicitudMantenimiento s = solicitud();
        s.setTecnico(null);
        s.setAutorizadaPor(null);
        s.setExcepcionGarantia(false);
        s.setFechaInicio(null);
        s.getActivo().setMarca(null);
        s.getActivo().setModelo(null);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new SolicitudPdf(s, List.of(), null, null, EMISION).escribir(out);
        byte[] pdf = out.toByteArray();

        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
        String t = texto(pdf);
        assertTrue(t.contains("Sin asignar"));
        assertTrue(t.contains("HISTORIAL DE CAMBIOS"));
        assertTrue(t.contains("Sin movimientos registrados."));
        assertTrue(t.contains("No hay evidencias registradas."));
        assertFalse(t.contains("Marca / modelo"), "marca/modelo solo si existen");
    }

    @Test
    @DisplayName("Para el Técnico (historial null) el PDF sale sin la sección de historial")
    void sinSeccionHistorialParaTecnico() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new SolicitudPdf(solicitud(), null, null, null, EMISION).escribir(out);
        String t = texto(out.toByteArray());
        assertFalse(t.contains("HISTORIAL DE CAMBIOS"));   // los títulos de sección van en mayúsculas
        assertTrue(t.contains("DATOS DE LA SOLICITUD"));
    }

    @Test
    @DisplayName("Un historial largo ocupa varias páginas y cada una lleva su número")
    void variasPaginas() throws IOException {
        SolicitudMantenimiento s = solicitud();
        List<Bitacora> historial = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            historial.add(new Bitacora(s.getSolicitante(), "EDITAR", "solicitudes_mantenimiento", 42L,
                    "Movimiento número " + i));
        }
        byte[] pdf = generar(s, historial, List.of());
        PdfReader reader = new PdfReader(pdf);
        int paginas = reader.getNumberOfPages();
        reader.close();
        assertTrue(paginas >= 2, "debe ocupar más de una página");
        assertTrue(texto(pdf).contains("Página " + paginas + " de"));
        assertEquals("solicitud-3F2A9C1E.pdf", SolicitudPdf.nombreArchivo(s));
    }

    @Test
    @DisplayName("Los caracteres fuera de Cp1252 no se pierden: la flecha de la bitácora sale como ->")
    void caracteresFueraDeCp1252() {
        assertEquals("EN_PROCESO -> CONCLUIDO", SolicitudPdf.texto("EN_PROCESO → CONCLUIDO"));
        assertEquals("Química — ñandú ¿sí?", SolicitudPdf.texto("Química — ñandú ¿sí?"));
        assertEquals("—", SolicitudPdf.texto("  "));
        assertEquals("ok ?", SolicitudPdf.texto("ok \u2603"));
    }
}
