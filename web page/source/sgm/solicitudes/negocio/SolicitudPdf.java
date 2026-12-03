package sgm.solicitudes.negocio;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import sgm.activos.modelo.Activo;
import sgm.comun.modelo.Bitacora;
import sgm.comun.modelo.Usuario;
import sgm.solicitudes.modelo.EvidenciaMantenimiento;
import sgm.solicitudes.modelo.SolicitudMantenimiento;

/**
 * Arma el PDF (tamaño carta) de una solicitud de mantenimiento con OpenPDF: encabezado con el logo,
 * datos de la solicitud y del activo, historial, evidencias, firmas y pie con "Página X de Y".
 * No depende del servidor: recibe las entidades ya cargadas y escribe en un {@link OutputStream},
 * así lo usa {@code SolicitudPdfServlet} y se prueba con JUnit.
 * <p>OpenPDF 2.x marca como obsoleto todo el paquete {@code com.lowagie} (en 3.x pasa a {@code org.openpdf}),
 * pero sigue siendo su API pública; por eso se suprime el aviso.
 */
@SuppressWarnings("deprecation")
public final class SolicitudPdf {

    // Paleta del logo
    static final Color CARMESI = new Color(0xA2, 0x20, 0x44);
    static final Color VINO = new Color(0x69, 0x19, 0x32);
    static final Color DORADO = new Color(0xBE, 0x96, 0x59);
    static final Color CARMESI_CLARO = new Color(0xF8, 0xEC, 0xF0);
    static final Color GRIS = new Color(0x55, 0x55, 0x55);
    static final Color GRIS_CLARO = new Color(0xDD, 0xD5, 0xCC);

    static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String SIN_DATO = "—";

    private final SolicitudMantenimiento s;
    private final List<Bitacora> historial;
    private final List<EvidenciaMantenimiento> evidencias;
    private final byte[] logo;
    private final LocalDateTime emision;

    // Fuentes base de OpenPDF con codificación Cp1252 (cubre acentos, ñ, ¿¡, — y ·).
    private final BaseFont normal;
    private final BaseFont negrita;
    private final Font fTexto;
    private final Font fEtiqueta;
    private final Font fChica;
    private final Font fSeccion;
    private final Font fTablaEnc;

    /**
     * @param s          solicitud con su activo, departamento y usuarios cargados
     * @param historial  movimientos de la bitácora de esta solicitud (puede ser vacía; null = sin la sección, para el Técnico)
     * @param evidencias evidencias de la solicitud (puede ser vacía)
     * @param logo       bytes del PNG del logo, o null para omitirlo
     * @param emision    fecha y hora de emisión del documento
     */
    public SolicitudPdf(SolicitudMantenimiento s, List<Bitacora> historial, List<EvidenciaMantenimiento> evidencias,
            byte[] logo, LocalDateTime emision) {
        this.s = s;
        this.historial = historial;   // null = sin la sección de historial (así lo ve el Técnico)
        this.evidencias = evidencias == null ? List.of() : evidencias;
        this.logo = logo;
        this.emision = emision == null ? LocalDateTime.now() : emision;
        try {
            normal = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
            negrita = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("No se pudieron cargar las fuentes del PDF.", e);
        }
        fTexto = new Font(normal, 9.5f, Font.NORMAL, Color.BLACK);
        fEtiqueta = new Font(negrita, 8f, Font.NORMAL, VINO);
        fChica = new Font(normal, 7f, Font.NORMAL, GRIS);
        fSeccion = new Font(negrita, 10.5f, Font.NORMAL, Color.WHITE);
        fTablaEnc = new Font(negrita, 8.5f, Font.NORMAL, Color.WHITE);
    }

    /** Nombre sugerido del archivo: solicitud-3F2A9C1E.pdf */
    public static String nombreArchivo(SolicitudMantenimiento s) {
        return "solicitud-" + s.getFolioCorto() + ".pdf";
    }

    /** Escribe el PDF completo en {@code out} (no lo cierra). */
    public void escribir(OutputStream out) {
        Document doc = new Document(PageSize.LETTER, 48, 48, 42, 60);
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setCloseStream(false);
            writer.setPageEvent(new Pie());
            doc.addTitle("Solicitud de mantenimiento " + s.getFolioCorto());
            doc.addAuthor("SIGMA-SGM");
            doc.addSubject("Servicio Geológico Mexicano — Centro Experimental Oaxaca");
            doc.addCreator("SIGMA-SGM");
            doc.open();
            doc.add(encabezado());
            doc.add(seccion("Datos de la solicitud"));
            doc.add(datosSolicitud());
            doc.add(seccion("Datos del activo"));
            doc.add(datosActivo());
            if (historial != null) {
                doc.add(seccion("Historial de cambios"));
                doc.add(tablaHistorial());
            }
            doc.add(seccion("Evidencias"));
            doc.add(tablaEvidencias());
            doc.add(firmas());
            doc.close();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF de la solicitud.", e);
        }
    }

    // ---------- Encabezado ----------

    private PdfPTable encabezado() throws DocumentException, IOException {
        PdfPTable t = new PdfPTable(new float[] {30, 46, 24});
        t.setWidthPercentage(100);
        t.setSpacingAfter(10);

        PdfPCell celdaLogo = sinBorde(new PdfPCell());
        if (logo != null) {
            Image img = Image.getInstance(logo);
            img.scaleToFit(130, 72);
            celdaLogo.addElement(img);
        }
        celdaLogo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        t.addCell(celdaLogo);

        PdfPCell centro = sinBorde(new PdfPCell());
        centro.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph org = new Paragraph("Servicio Geológico Mexicano", new Font(negrita, 12, Font.NORMAL, VINO));
        Paragraph centroExp = new Paragraph("Centro Experimental Oaxaca", new Font(normal, 10, Font.NORMAL, VINO));
        Paragraph titulo = new Paragraph("SIGMA-SGM · Solicitud de mantenimiento",
                new Font(negrita, 11, Font.NORMAL, CARMESI));
        titulo.setSpacingBefore(6);
        centro.addElement(org);
        centro.addElement(centroExp);
        centro.addElement(titulo);
        t.addCell(centro);

        PdfPCell folio = new PdfPCell();
        folio.setBorderColor(DORADO);
        folio.setBorderWidth(1f);
        folio.setBackgroundColor(CARMESI_CLARO);
        folio.setPadding(6);
        folio.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph pf = new Paragraph("FOLIO", fEtiqueta);
        pf.setAlignment(Element.ALIGN_CENTER);
        Paragraph nf = new Paragraph(s.getFolioCorto(), new Font(negrita, 15, Font.NORMAL, CARMESI));
        nf.setAlignment(Element.ALIGN_CENTER);
        Paragraph pe = new Paragraph("Emitido el " + emision.format(FECHA_HORA), fChica);
        pe.setAlignment(Element.ALIGN_CENTER);
        pe.setSpacingBefore(3);
        folio.addElement(pf);
        folio.addElement(nf);
        folio.addElement(pe);
        t.addCell(folio);

        // Filete carmesí con línea dorada debajo del encabezado
        PdfPCell filete = sinBorde(new PdfPCell());
        filete.setColspan(3);
        filete.setFixedHeight(3);
        filete.setBackgroundColor(CARMESI);
        t.addCell(filete);
        PdfPCell oro = sinBorde(new PdfPCell());
        oro.setColspan(3);
        oro.setFixedHeight(1.2f);
        oro.setBackgroundColor(DORADO);
        t.addCell(oro);
        return t;
    }

    // ---------- Secciones ----------

    private PdfPTable seccion(String titulo) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        t.setSpacingBefore(10);
        t.setKeepTogether(true);
        PdfPCell c = new PdfPCell(new Phrase(titulo.toUpperCase(), fSeccion));
        c.setBackgroundColor(VINO);
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColorBottom(DORADO);
        c.setBorderWidthBottom(2f);
        c.setPaddingTop(3);
        c.setPaddingBottom(5);
        c.setPaddingLeft(6);
        t.addCell(c);
        return t;
    }

    private PdfPTable datosSolicitud() {
        PdfPTable t = tablaDatos();
        // Folio: corto grande y el UUID completo en letra pequeña
        PdfPCell etFolio = etiqueta("Folio");
        t.addCell(etFolio);
        Phrase folio = new Phrase();
        folio.add(new Chunk(s.getFolioCorto(), new Font(negrita, 9.5f, Font.NORMAL, CARMESI)));
        folio.add(new Chunk("   " + texto(s.getFolio()), fChica));
        PdfPCell vFolio = valor(folio);
        vFolio.setColspan(3);
        t.addCell(vFolio);

        par(t, "Tipo", s.getTipo() == null ? null : s.getTipo().getEtiqueta());
        par(t, "Prioridad", s.getPrioridad() == null ? null : s.getPrioridad().getEtiqueta());
        par(t, "Estado", s.getEstado() == null ? null : s.getEstado().getEtiqueta());
        par(t, "Ejecutor", s.getEjecutor() == null ? null : s.getEjecutor().getEtiqueta());
        par(t, "Fecha de solicitud", fechaHora(s.getFechaSolicitud()));
        par(t, "Fecha de inicio", fechaHora(s.getFechaInicio()));
        par(t, "Fecha de cierre", fechaHora(s.getFechaCierre()));
        par(t, "Departamento", s.getDepartamento() == null ? null : s.getDepartamento().getNombre());
        par(t, "Solicitante", nombre(s.getSolicitante()));
        par(t, "Técnico asignado", s.getTecnico() == null ? "Sin asignar" : nombre(s.getTecnico()));
        par(t, "Autorizada por", nombre(s.getAutorizadaPor()));
        par(t, "Excepción de garantía", s.isExcepcionGarantia() ? "Sí" : "No");
        if (s.isExcepcionGarantia()) {
            largo(t, "Motivo de la excepción", s.getMotivoExcepcion());
        }
        largo(t, "Descripción de la falla", s.getDescripcion());
        largo(t, "Trabajo realizado", s.getTrabajoRealizado());
        t.completeRow();
        return t;
    }

    private PdfPTable datosActivo() {
        PdfPTable t = tablaDatos();
        Activo a = s.getActivo();
        if (a == null) {
            largo(t, "Activo", null);
            return t;
        }
        par(t, "Código", a.getCodigoInterno());
        par(t, "Nombre", a.getNombre());
        par(t, "No. de inventario", a.getNumeroInventario());
        par(t, "No. de serie", a.getNumeroSerie());
        if (noVacio(a.getMarca()) || noVacio(a.getModelo())) {
            par(t, "Marca / modelo", unir(a.getMarca(), a.getModelo()));
        }
        par(t, "Departamento", a.getDepartamento() == null ? null : a.getDepartamento().getNombre());
        par(t, "Ubicación", a.getUbicacion());
        par(t, "Estado del activo", a.getEstado() == null ? null : a.getEstado().getEtiqueta());
        String garantia = a.isGarantiaVigente()
                ? "Vigente" + (a.getFechaFinGarantia() == null ? "" : " hasta el " + fecha(a.getFechaFinGarantia()))
                : "No vigente";
        par(t, "Garantía", garantia);
        par(t, "Póliza de mantenimiento", a.isPolizaActiva() ? "Activa" : "Sin póliza");
        par(t, "Impacta calidad", a.isImpactaCalidad() ? "Sí" : "No");
        t.completeRow();
        return t;
    }

    private PdfPTable tablaHistorial() {
        if (historial.isEmpty()) {
            return vacio("Sin movimientos registrados.");
        }
        PdfPTable t = tablaListado(new float[] {17, 22, 18, 43}, "Fecha", "Usuario", "Acción", "Detalle");
        boolean par = false;
        for (Bitacora b : historial) {
            Color fondo = par ? CARMESI_CLARO : null;
            t.addCell(celdaListado(fechaHora(b.getFecha()), fondo));
            t.addCell(celdaListado(nombre(b.getUsuario()), fondo));
            t.addCell(celdaListado(b.getAccion(), fondo));
            t.addCell(celdaListado(b.getDetalle(), fondo));
            par = !par;
        }
        return t;
    }

    private PdfPTable tablaEvidencias() {
        if (evidencias.isEmpty()) {
            return vacio("No hay evidencias registradas.");
        }
        PdfPTable t = tablaListado(new float[] {8, 30, 22, 28, 12}, "#", "Tipo", "Fecha", "Subida por", "Tamaño");
        int n = 0;
        for (EvidenciaMantenimiento e : evidencias) {
            Color fondo = n % 2 == 1 ? CARMESI_CLARO : null;
            t.addCell(celdaListado(String.valueOf(++n), fondo));
            t.addCell(celdaListado(e.getTipo() == null ? null : e.getTipo().getEtiqueta(), fondo));
            t.addCell(celdaListado(fechaHora(e.getFecha()), fondo));
            t.addCell(celdaListado(nombre(e.getSubidoPor()), fondo));
            t.addCell(celdaListado(EvidenciaReglas.tamanoLegible(e.getTamanoBytes()), fondo));
        }
        return t;
    }

    // ---------- Firmas ----------

    private PdfPTable firmas() throws DocumentException, IOException {
        PdfPTable t = new PdfPTable(new float[] {1, 0.06f, 1, 0.06f, 1, 0.06f, 1});
        t.setWidthPercentage(100);
        t.setSpacingBefore(46);
        t.setKeepTogether(true);
        String calidad = s.isValidadaCalidad() ? nombre(s.getCalidadValidadaPor()) : "";
        String[][] firmas = {
            {"Solicitante", nombre(s.getSolicitante())},
            {"Encargado de mantenimiento", ""},
            {"Vo. Bo. Gerencia", ""},
            {"Calidad", calidad},
        };
        for (int i = 0; i < firmas.length; i++) {
            if (i > 0) {
                t.addCell(sinBorde(new PdfPCell()));
            }
            PdfPCell c = new PdfPCell();
            c.setBorder(Rectangle.TOP);
            c.setBorderColorTop(VINO);
            c.setBorderWidthTop(0.8f);
            c.setPaddingTop(4);
            if (i == 3 && s.getCalidadFirmaImagen() != null) {
                c.addElement(imagenFirma());   // la firma dibujada va arriba del rol y del nombre
            }
            Paragraph rol = new Paragraph(firmas[i][0], new Font(negrita, 8.5f, Font.NORMAL, VINO));
            rol.setAlignment(Element.ALIGN_CENTER);
            c.addElement(rol);
            Paragraph quien = new Paragraph(firmas[i][1].isEmpty() || SIN_DATO.equals(firmas[i][1])
                    ? "Nombre y firma" : firmas[i][1], fChica);
            quien.setAlignment(Element.ALIGN_CENTER);
            c.addElement(quien);
            if (i == 3 && s.isValidadaCalidad()) {
                // Firma digital de Calidad: fecha y sello corto
                Paragraph sello = new Paragraph("Firmado digitalmente el " + fechaHora(s.getCalidadFecha())
                        + " · " + CalidadReglas.firmaCorta(s.getCalidadFirma()), fChica);
                sello.setAlignment(Element.ALIGN_CENTER);
                c.addElement(sello);
            }
            t.addCell(c);
        }
        return t;
    }

    /** Firma dibujada por Calidad, escalada a unos 120 x 45 pt y centrada. */
    private Image imagenFirma() throws DocumentException, IOException {
        Image img = Image.getInstance(s.getCalidadFirmaImagen());
        img.scaleToFit(120, 45);
        img.setAlignment(Element.ALIGN_CENTER);
        return img;
    }

    // ---------- Pie: "Documento generado…" y "Página X de Y" ----------

    /** Evento de página: dibuja el pie; el total de páginas se escribe en una plantilla al cerrar. */
    private final class Pie extends PdfPageEventHelper {

        private PdfTemplate total;

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            total = writer.getDirectContent().createTemplate(30, 12);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float izq = document.left();
            float der = document.right();
            float y = document.bottom() - 26;

            cb.saveState();
            cb.setColorStroke(DORADO);
            cb.setLineWidth(0.8f);
            cb.moveTo(izq, y + 12);
            cb.lineTo(der, y + 12);
            cb.stroke();

            cb.beginText();
            cb.setFontAndSize(normal, 7.5f);
            cb.setColorFill(GRIS);
            cb.setTextMatrix(izq, y);
            cb.showText("Documento generado por SIGMA-SGM el " + emision.format(FECHA_HORA)
                    + "  ·  Solicitud " + s.getFolioCorto());
            String pagina = "Página " + writer.getPageNumber() + " de ";
            float anchoPagina = normal.getWidthPoint(pagina, 7.5f);
            float anchoTotal = normal.getWidthPoint("000", 7.5f);
            cb.setTextMatrix(der - anchoPagina - anchoTotal, y);
            cb.showText(pagina);
            cb.endText();
            cb.addTemplate(total, der - anchoTotal, y);
            cb.restoreState();
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            total.beginText();
            total.setFontAndSize(normal, 7.5f);
            total.setColorFill(GRIS);
            total.setTextMatrix(0, 0);
            total.showText(String.valueOf(writer.getPageNumber() - 1));
            total.endText();
        }
    }

    // ---------- Ayudantes de tablas ----------

    private static PdfPTable tablaDatos() {
        PdfPTable t = new PdfPTable(new float[] {19, 31, 19, 31});
        t.setWidthPercentage(100);
        return t;
    }

    private void par(PdfPTable t, String etiqueta, String valor) {
        t.addCell(etiqueta(etiqueta));
        t.addCell(valor(new Phrase(texto(valor), fTexto)));
    }

    /** Renglón completo para textos largos (descripción, trabajo realizado, motivos). */
    private void largo(PdfPTable t, String etiqueta, String valor) {
        t.completeRow();
        t.addCell(etiqueta(etiqueta));
        PdfPCell v = valor(new Phrase(texto(valor), fTexto));
        v.setColspan(3);
        v.setMinimumHeight(30);
        t.addCell(v);
    }

    private PdfPCell etiqueta(String texto) {
        PdfPCell c = new PdfPCell(new Phrase(texto, fEtiqueta));
        c.setBackgroundColor(CARMESI_CLARO);
        c.setBorderColor(GRIS_CLARO);
        c.setBorderWidth(0.5f);
        c.setPadding(4);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return c;
    }

    private PdfPCell valor(Phrase p) {
        PdfPCell c = new PdfPCell(p);
        c.setBorderColor(GRIS_CLARO);
        c.setBorderWidth(0.5f);
        c.setPadding(4);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return c;
    }

    private PdfPTable tablaListado(float[] anchos, String... encabezados) {
        PdfPTable t = new PdfPTable(anchos);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        for (String e : encabezados) {
            PdfPCell c = new PdfPCell(new Phrase(e, fTablaEnc));
            c.setBackgroundColor(CARMESI);
            c.setBorderColor(CARMESI);
            c.setPadding(4);
            t.addCell(c);
        }
        return t;
    }

    private PdfPCell celdaListado(String texto, Color fondo) {
        PdfPCell c = new PdfPCell(new Phrase(texto(texto), new Font(normal, 8.5f, Font.NORMAL, Color.BLACK)));
        c.setBorderColor(GRIS_CLARO);
        c.setBorderWidth(0.5f);
        c.setPadding(4);
        if (fondo != null) {
            c.setBackgroundColor(fondo);
        }
        return c;
    }

    private PdfPTable vacio(String mensaje) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        PdfPCell c = new PdfPCell(new Phrase(mensaje, new Font(normal, 9, Font.ITALIC, GRIS)));
        c.setBorderColor(GRIS_CLARO);
        c.setBorderWidth(0.5f);
        c.setPadding(6);
        t.addCell(c);
        return t;
    }

    private static PdfPCell sinBorde(PdfPCell c) {
        c.setBorder(Rectangle.NO_BORDER);
        return c;
    }

    // ---------- Formato de valores ----------

    /**
     * Texto listo para las fuentes Cp1252: guion largo si viene vacío, la flecha de la bitácora (→) como "->"
     * y cualquier otro carácter fuera de Cp1252 como "?" (si no, OpenPDF lo omite sin avisar).
     */
    static String texto(String v) {
        if (v == null || v.isBlank()) {
            return SIN_DATO;
        }
        String t = v.strip().replace("→", "->").replace("←", "<-");
        java.nio.charset.CharsetEncoder cp1252 = java.nio.charset.Charset.forName("windows-1252").newEncoder();
        if (cp1252.canEncode(t)) {
            return t;
        }
        StringBuilder sb = new StringBuilder(t.length());
        t.codePoints().forEach(cp -> sb.append(cp1252.canEncode(new String(Character.toChars(cp))) ? Character.toString(cp) : "?"));
        return sb.toString();
    }

    static String fechaHora(LocalDateTime f) {
        return f == null ? SIN_DATO : f.format(FECHA_HORA);
    }

    static String fecha(LocalDate f) {
        return f == null ? SIN_DATO : f.format(FECHA);
    }

    private static String nombre(Usuario u) {
        return u == null ? SIN_DATO : u.getNombre();
    }

    private static boolean noVacio(String v) {
        return v != null && !v.isBlank();
    }

    private static String unir(String marca, String modelo) {
        if (noVacio(marca) && noVacio(modelo)) {
            return marca.strip() + " / " + modelo.strip();
        }
        return noVacio(marca) ? marca.strip() : modelo.strip();
    }
}
