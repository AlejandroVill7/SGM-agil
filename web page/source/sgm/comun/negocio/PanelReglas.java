package sgm.comun.negocio;

import java.util.Collection;
import java.util.List;
import sgm.activos.modelo.EstadoActivo;
import sgm.solicitudes.modelo.EstadoSolicitud;

/**
 * Reglas puras del panel de Gerencia (sin base de datos, se prueban con JUnit):
 * en qué situación está cada activo, porcentajes y el degradado de la gráfica de dona.
 */
public final class PanelReglas {

    /** Situación de un activo para la gráfica de dona. El color es el de la rebanada. */
    public enum Situacion {
        DISPONIBLE("Operativo", "#2e6b3f"),
        EN_ESPERA("Esperando mantenimiento", "#c08a1e"),
        EN_MANTENIMIENTO("En mantenimiento", "#1f4e79"),
        EN_CALIDAD("En revisión de calidad", "#a22044"),
        FUERA_SERVICIO("Fuera de servicio", "#8b8b94");

        private final String etiqueta;
        private final String color;

        Situacion(String etiqueta, String color) {
            this.etiqueta = etiqueta;
            this.color = color;
        }

        public String getEtiqueta() { return etiqueta; }
        public String getColor() { return color; }
    }

    private PanelReglas() {
    }

    /**
     * Situación de un activo según su estado y los estados de sus solicitudes abiertas.
     * Se revisa en este orden (gana la primera que aplique):
     * fuera de servicio → bloqueado por calidad → en reparación o con trabajo en curso → con solicitud pendiente → operativo.
     */
    public static Situacion situacion(EstadoActivo estado, Collection<EstadoSolicitud> solicitudesAbiertas) {
        if (estado == EstadoActivo.FUERA_SERVICIO) {
            return Situacion.FUERA_SERVICIO;
        }
        if (estado == EstadoActivo.BLOQUEADO) {
            return Situacion.EN_CALIDAD;
        }
        if (estado == EstadoActivo.EN_REPARACION
                || solicitudesAbiertas.contains(EstadoSolicitud.EN_PROCESO)
                || solicitudesAbiertas.contains(EstadoSolicitud.ESPERA_PROVEEDOR)) {
            return Situacion.EN_MANTENIMIENTO;
        }
        if (solicitudesAbiertas.contains(EstadoSolicitud.PENDIENTE)) {
            return Situacion.EN_ESPERA;
        }
        return Situacion.DISPONIBLE;
    }

    /** Porcentaje entero de parte sobre total (0 si el total es 0). */
    public static int porcentaje(long parte, long total) {
        return total == 0 ? 0 : (int) Math.round(parte * 100.0 / total);
    }

    /**
     * Fondo CSS de la dona: un conic-gradient con una rebanada por cantidad, en el orden dado.
     * Ejemplo con [3, 1] y colores [verde, rojo] → "conic-gradient(verde 0% 75%, rojo 75% 100%)".
     * Sin datos regresa un círculo gris.
     */
    public static String dona(List<Long> cantidades, List<String> colores) {
        long total = cantidades.stream().mapToLong(Long::longValue).sum();
        if (total == 0) {
            return "conic-gradient(#e4e4e9 0% 100%)";
        }
        StringBuilder css = new StringBuilder("conic-gradient(");
        double inicio = 0;
        for (int i = 0; i < cantidades.size(); i++) {
            double fin = inicio + cantidades.get(i) * 100.0 / total;
            if (i > 0) {
                css.append(", ");
            }
            css.append(colores.get(i)).append(' ')
               .append(redondear(inicio)).append("% ").append(redondear(fin)).append('%');
            inicio = fin;
        }
        return css.append(')').toString();
    }

    /** Dos decimales y con punto (CSS no acepta coma decimal). */
    private static String redondear(double valor) {
        return String.format(java.util.Locale.ROOT, "%.2f", valor);
    }
}
