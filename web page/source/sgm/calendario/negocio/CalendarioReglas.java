package sgm.calendario.negocio;

import java.util.Collection;
import java.util.function.Function;
import sgm.calendario.modelo.TipoPrograma;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;
import sgm.comun.util.Texto;

/** Reglas del calendario anual compartido de mantenimiento y calibración. */
public final class CalendarioReglas {

    /** Umbral de saturación: preventivos con ejecutor INTERNO por mes. */
    public static final int UMBRAL_SATURACION = 4;

    public static final String[] MESES = {"Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio",
        "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};

    public static final String[] MESES_CORTOS = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago",
        "Sep", "Oct", "Nov", "Dic"};

    private CalendarioReglas() {
    }

    public static String nombreMes(int mes) {
        validarMes(mes);
        return MESES[mes - 1];
    }

    public static void validarMes(int mes) {
        if (mes < 1 || mes > 12) {
            throw new ReglaNegocioException("El mes debe estar entre 1 y 12.");
        }
    }

    /** Solo los preventivos internos cargan al personal de mantenimiento. */
    public static boolean cuentaParaCarga(TipoPrograma tipo, Ejecutor ejecutor) {
        return tipo == TipoPrograma.PREVENTIVO && ejecutor == Ejecutor.INTERNO;
    }

    public static boolean saturado(long carga) {
        return carga >= UMBRAL_SATURACION;
    }

    /** Carga por mes (índice 0 = enero) de preventivos internos. */
    public static <T> long[] cargaPorMes(Collection<T> programas, Function<T, Integer> mes,
            Function<T, TipoPrograma> tipo, Function<T, Ejecutor> ejecutor) {
        long[] carga = new long[12];
        for (T p : programas) {
            Integer m = mes.apply(p);
            if (m != null && m >= 1 && m <= 12 && cuentaParaCarga(tipo.apply(p), ejecutor.apply(p))) {
                carga[m - 1]++;
            }
        }
        return carga;
    }

    /**
     * Advertencia (no bloqueante) si el mes ya llega o supera el umbral y el nuevo registro
     * suma carga. Devuelve null si no hay nada que advertir.
     */
    public static String advertenciaSaturacion(long cargaExistente, int mes, TipoPrograma tipo, Ejecutor ejecutor) {
        if (!cuentaParaCarga(tipo, ejecutor) || !saturado(cargaExistente)) {
            return null;
        }
        return "Atención: " + nombreMes(mes) + " ya tiene " + cargaExistente
                + " mantenimientos preventivos internos (umbral " + UMBRAL_SATURACION
                + "). Se registró, pero conviene negociar otro mes con el Encargado de mantenimiento.";
    }

    /**
     * El mantenimiento preventivo siempre va antes (o en el mismo mes) que la calibración del
     * mismo activo en el mismo año. Los parámetros nulos indican que no existe ese registro.
     */
    public static void validarMantenimientoAntesDeCalibracion(Integer mesPreventivo, Integer mesCalibracion) {
        if (mesPreventivo != null && mesCalibracion != null && mesCalibracion < mesPreventivo) {
            throw new ReglaNegocioException("La calibración (" + nombreMes(mesCalibracion)
                    + ") no puede programarse antes del mantenimiento preventivo (" + nombreMes(mesPreventivo)
                    + ") del mismo activo.");
        }
    }

    /** Si el mes real difiere del programado se exige justificación. */
    public static void validarDesfase(int mesProgramado, int mesReal, String justificacion) {
        validarMes(mesReal);
        if (mesReal != mesProgramado && Texto.vacio(justificacion)) {
            throw new ReglaNegocioException("Se realizó en " + nombreMes(mesReal) + " pero estaba programado en "
                    + nombreMes(mesProgramado) + ": captura la justificación del desfase.");
        }
    }

    /** JEFE_DEPTO solo para activos de su departamento; ENCARGADO_MANT para cualquiera; el resto solo consulta. */
    public static boolean puedeEditar(Rol rol, Long departamentoUsuario, Long departamentoActivo) {
        if (rol == Rol.ENCARGADO_MANT) {
            return true;
        }
        return rol == Rol.JEFE_DEPTO && departamentoUsuario != null && departamentoUsuario.equals(departamentoActivo);
    }
}
