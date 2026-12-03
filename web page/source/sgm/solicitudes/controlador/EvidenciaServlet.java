package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import sgm.solicitudes.modelo.EvidenciaMantenimiento;
import sgm.solicitudes.negocio.AlmacenEvidencias;
import sgm.solicitudes.negocio.EvidenciaReglas;
import sgm.solicitudes.negocio.EvidenciaService;

/**
 * Entrega el archivo de una evidencia: /evidencia?id=N (se usa en las miniaturas y al abrir la foto).
 * Requiere sesión iniciada: lo protege AuthFilter como al resto de la aplicación.
 */
@WebServlet(name = "EvidenciaServlet", urlPatterns = "/evidencia")
public class EvidenciaServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @EJB
    private EvidenciaService evidenciaService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        EvidenciaMantenimiento e;
        try {
            e = evidenciaService.obtener(Long.valueOf(req.getParameter("id")));
        } catch (NumberFormatException ex) {
            e = null;
        }
        if (e == null || !AlmacenEvidencias.existe(e.getRutaArchivo())) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND, "La evidencia no existe.");
            return;
        }
        if (!SolicitudPdfServlet.puedeVer(req.getSession(false), e.getSolicitud())) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo puedes ver las fotos de las solicitudes que tienes asignadas.");
            return;
        }
        Path archivo = AlmacenEvidencias.resolver(e.getRutaArchivo());
        String nombre = archivo.getFileName().toString();
        String formato = nombre.substring(nombre.lastIndexOf('.') + 1);

        res.setContentType(EvidenciaReglas.tipoContenido(formato));
        res.setContentLengthLong(Files.size(archivo));
        res.setHeader("Content-Disposition", "inline; filename=\"" + e.getSolicitud().getFolioCorto() + "-" + nombre + "\"");
        res.setHeader("Cache-Control", "private, max-age=86400");   // la foto no cambia: el navegador la guarda un día
        res.setHeader("X-Content-Type-Options", "nosniff");
        Files.copy(archivo, res.getOutputStream());
    }
}
