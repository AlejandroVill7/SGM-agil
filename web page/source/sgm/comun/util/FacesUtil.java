package sgm.comun.util;

import jakarta.ejb.EJBException;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import java.util.logging.Level;
import java.util.logging.Logger;
import sgm.comun.ReglaNegocioException;

/** Mensajes FacesMessage y traducción de excepciones de negocio a texto para el usuario. */
public final class FacesUtil {

    private static final Logger LOG = Logger.getLogger(FacesUtil.class.getName());

    private FacesUtil() {
    }

    public static void info(String mensaje) {
        agregar(FacesMessage.SEVERITY_INFO, mensaje);
    }

    public static void advertencia(String mensaje) {
        agregar(FacesMessage.SEVERITY_WARN, mensaje);
    }

    public static void error(String mensaje) {
        agregar(FacesMessage.SEVERITY_ERROR, mensaje);
    }

    /** Muestra el mensaje de la excepción (las de negocio tal cual; las demás, genérico y al log). */
    public static void error(Exception e) {
        error(mensajeDe(e));
    }

    /** Conserva los mensajes a través de un redirect (patrón PRG). */
    public static void conservarMensajes() {
        FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
    }

    public static String mensajeDe(Throwable e) {
        Throwable t = e;
        while (t != null) {
            if (t instanceof ReglaNegocioException) {
                return t.getMessage();
            }
            t = t.getCause() == t ? null : t.getCause();
        }
        LOG.log(Level.SEVERE, "Error no controlado", e);
        if (e instanceof EJBException) {
            return "No se pudo completar la operación por un error del servidor o de la base de datos. "
                    + "Inténtalo de nuevo o avisa al administrador.";
        }
        return "Ocurrió un error inesperado: " + e.getMessage();
    }

    private static void agregar(FacesMessage.Severity severidad, String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severidad, mensaje, null));
    }
}
