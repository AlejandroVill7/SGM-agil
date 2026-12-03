package sgm.seguridad.filtro;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import sgm.comun.modelo.Rol;
import sgm.seguridad.controlador.SesionBean;

/**
 * Exige sesión iniciada para todo excepto el login y los recursos estáticos, y restringe
 * ciertas páginas por rol (403 → página de error amable).
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = "/*")
public class AuthFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    /** Páginas con acceso restringido por rol (prefijo de ruta → roles permitidos). */
    static final Map<String, Set<Rol>> ROLES_POR_RUTA = new LinkedHashMap<>();

    static {
        ROLES_POR_RUTA.put("/vistas/auditoria/", EnumSet.of(Rol.GERENCIA, Rol.CALIDAD));
        ROLES_POR_RUTA.put("/vistas/usuarios/", EnumSet.of(Rol.GERENCIA));
        ROLES_POR_RUTA.put("/vistas/activos/form.xhtml", EnumSet.of(Rol.GERENCIA, Rol.JEFE_DEPTO, Rol.ENCARGADO_MANT));
        // Departamentos: todos menos el Técnico
        ROLES_POR_RUTA.put("/vistas/departamentos/", EnumSet.of(Rol.GERENCIA, Rol.JEFE_DEPTO, Rol.ENCARGADO_MANT, Rol.CALIDAD));
    }

    /** Rutas accesibles sin sesión. */
    public static boolean esPublica(String ruta) {
        return ruta.equals("/login.xhtml") || ruta.equals("/vistas/error.xhtml")
                || ruta.startsWith("/jakarta.faces.resource/") || ruta.startsWith("/resources/");
    }

    /** true si el rol puede abrir la ruta (las rutas no listadas son para cualquier usuario autenticado). */
    public static boolean permitido(String ruta, Rol rol) {
        for (Map.Entry<String, Set<Rol>> e : ROLES_POR_RUTA.entrySet()) {
            if (ruta.startsWith(e.getKey())) {
                return rol != null && e.getValue().contains(rol);
            }
        }
        return true;
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String ruta = req.getRequestURI().substring(req.getContextPath().length());
        if (esPublica(ruta)) {
            chain.doFilter(req, res);
            return;
        }
        HttpSession sesion = req.getSession(false);
        Object rolAttr = sesion == null ? null : sesion.getAttribute(SesionBean.ATTR_ROL);
        if (rolAttr == null) {
            String login = req.getContextPath() + "/login.xhtml";
            if ("partial/ajax".equals(req.getHeader("Faces-Request"))) {
                res.setContentType("text/xml");
                res.setCharacterEncoding("UTF-8");
                res.getWriter().printf("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<partial-response><redirect url=\"%s\"></redirect></partial-response>", login);
            } else {
                res.sendRedirect(login);
            }
            return;
        }
        if (!permitido(ruta, Rol.valueOf(rolAttr.toString()))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Tu rol no tiene acceso a esta página.");
            return;
        }
        res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        chain.doFilter(req, res);
    }
}
