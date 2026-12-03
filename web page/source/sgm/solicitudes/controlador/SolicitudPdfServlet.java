package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import sgm.comun.negocio.BitacoraService;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.EvidenciaService;
import sgm.solicitudes.negocio.SolicitudPdf;
import sgm.solicitudes.negocio.SolicitudService;

/**
 * Entrega el PDF de una solicitud: /solicitud-pdf?id=N (botón «Ver PDF» del detalle y de la lista).
 * Se abre en el visor del navegador (inline). El armado del documento está en {@link SolicitudPdf}.
 * Requiere sesión iniciada (AuthFilter redirige al login); los permisos de lectura son los del detalle:
 * cualquier usuario autenticado puede ver una solicitud.
 */
@WebServlet(name = "SolicitudPdfServlet", urlPatterns = "/solicitud-pdf")
public class SolicitudPdfServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String LOGO = "/resources/img/logo-sgm-600.png";

    @EJB
    private SolicitudService solicitudService;

    @EJB
    private BitacoraService bitacoraService;

    @EJB
    private EvidenciaService evidenciaService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Segunda barrera por si el servlet quedara fuera del filtro: sin sesión no hay PDF.
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute(SesionBean.ATTR_ROL) == null) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Inicia sesión para ver la solicitud.");
            return;
        }
        SolicitudMantenimiento s;
        try {
            s = solicitudService.obtener(Long.valueOf(req.getParameter("id")));
        } catch (NumberFormatException ex) {
            s = null;
        }
        if (s == null) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND, "La solicitud no existe o ya fue eliminada.");
            return;
        }

        // Se arma completo en memoria: si algo falla no se manda un PDF a medias.
        ByteArrayOutputStream pdf = new ByteArrayOutputStream(64 * 1024);
        new SolicitudPdf(s,
                bitacoraService.listarPorEntidad(BitacoraService.ENT_SOLICITUD, s.getId()),
                evidenciaService.deSolicitud(s.getId()),
                logo(), LocalDateTime.now()).escribir(pdf);

        res.setContentType("application/pdf");
        res.setContentLength(pdf.size());
        res.setHeader("Content-Disposition", "inline; filename=\"" + SolicitudPdf.nombreArchivo(s) + "\"");
        res.setHeader("Cache-Control", "private, no-store");   // refleja el estado actual: no se guarda
        res.setHeader("X-Content-Type-Options", "nosniff");
        pdf.writeTo(res.getOutputStream());
    }

    /** Bytes del logo oficial, o null si no se encuentra (el PDF sale sin logo). */
    private byte[] logo() throws IOException {
        try (InputStream in = getServletContext().getResourceAsStream(LOGO)) {
            return in == null ? null : in.readAllBytes();
        }
    }
}
