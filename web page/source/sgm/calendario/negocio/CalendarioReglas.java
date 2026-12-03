package sgm.calendario.negocio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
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
        return advertenciaSaturacion(cargaExistente, mes, tipo, ejecutor, null);
    }

    /**
     * Igual que la anterior, pero si se conoce la carga del año (índice 0 = enero) sugiere los meses
     * con menos preventivos internos para negociar el cambio.
     */
    public static String advertenciaSaturacion(long cargaExistente, int mes, TipoPrograma tipo, Ejecutor ejecutor,
            long[] cargaAnual) {
        if (!cuentaParaCarga(tipo, ejecutor) || !saturado(cargaExistente)) {
            return null;
        }
        String sugerencia = cargaAnual == null ? "" : mesesConMenosCarga(cargaAnual, mes, 3);
        return "Se guardó, pero " + nombreMes(mes) + " está saturado: ya tenía " + cargaExistente
                + " mantenimientos preventivos con personal interno y ahora son " + (cargaExistente + 1)
                + " (se satura con " + UMBRAL_SATURACION + "). Si se puede, muévelo a un mes con menos carga"
                + (sugerencia.isEmpty() ? "." : ", por ejemplo " + sugerencia + ".");
    }

    /**
     * Los meses con menos carga (sin contar el mes excluido ni los saturados), en orden de carga y
     * luego de calendario. Ejemplo: "Enero (0), Febrero (0) o Abril (1)". Cadena vacía si no hay.
     */
    public static String mesesConMenosCarga(long[] carga, int mesExcluido, int cuantos) {
        List<Integer> meses = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            if (m != mesExcluido && !saturado(carga[m - 1])) {
                meses.add(m);
            }
        }
        meses.sort(Comparator.comparingLong((Integer m) -> carga[m - 1]).thenComparing(m -> m));
        List<String> textos = new ArrayList<>();
        for (Integer m : meses.subList(0, Math.min(cuantos, meses.size()))) {
            textos.add(nombreMes(m) + " (" + carga[m - 1] + ")");
        }
        if (textos.size() <= 1) {
            return String.join("", textos);
        }
        return String.join(", ", textos.subList(0, textos.size() - 1)) + " o " + textos.get(textos.size() - 1);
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
            throw new ReglaNegocioException("Se hizo en " + nombreMes(mesReal) + " pero estaba programado en "
                    + nombreMes(mesProgramado) + ": escribe por qué cambió de mes (justificación del desfase).");
        }
    }

    /** No se puede marcar como realizado en un mes que todavía no llega. */
    public static void validarMesRealNoFuturo(int anio, int mesReal, YearMonth hoy) {
        validarMes(mesReal);
        if (YearMonth.of(anio, mesReal).isAfter(hoy)) {
            throw new ReglaNegocioException(nombreMes(mesReal) + " " + anio
                    + " todavía no llega: solo se marca como realizado lo que ya se hizo.");
        }
    }

    /**
     * La fecha programada de una solicitud ligada al calendario debe caer en el año de su marca:
     * para pasarla a otro año se programa en el calendario de ese año.
     */
    public static void validarFechaEnAnio(LocalDate fecha, int anio) {
        if (fecha == null) {
            throw new ReglaNegocioException("Elige la fecha programada.");
        }
        if (fecha.getYear() != anio) {
            throw new ReglaNegocioException("La fecha debe quedar en " + anio + ", el año de su marca en el calendario. "
                    + "Para otro año, prográmalo en el calendario de ese año.");
        }
    }

    /**
     * Cuando una marca se mueve de mes, su fecha programada conserva el día dentro del mes nuevo
     * (si el mes es más corto, queda en su último día: 31 de marzo → 30 de abril).
     */
    public static LocalDate moverAlMes(LocalDate fecha, int anio, int mes) {
        validarMes(mes);
        YearMonth destino = YearMonth.of(anio, mes);
        return destino.atDay(Math.min(fecha.getDayOfMonth(), destino.lengthOfMonth()));
    }

    /** JEFE_DEPTO solo para activos de su departamento; ENCARGADO_MANT para cualquiera; el resto solo consulta. */
    public static boolean puedeEditar(Rol rol, Long departamentoUsuario, Long departamentoActivo) {
        if (rol == Rol.ENCARGADO_MANT) {
            return true;
        }
        return rol == Rol.JEFE_DEPTO && departamentoUsuario != null && departamentoUsuario.equals(departamentoActivo);
    }
}
