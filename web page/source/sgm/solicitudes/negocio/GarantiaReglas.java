package sgm.solicitudes.negocio;

import java.time.LocalDate;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;
import sgm.comun.util.Texto;

/**
 * Regla de garantía/póliza: un activo con garantía vigente o póliza activa no se atiende
 * con personal INTERNO, salvo excepción registrada por Gerencia o el Encargado de mantenimiento.
 */
public final class GarantiaReglas {

    private GarantiaReglas() {
    }

    /** La garantía cuenta como vigente si está marcada y no ha pasado su fecha de fin (si la hay). */
    public static boolean garantiaVigente(boolean marcada, LocalDate fechaFin, LocalDate hoy) {
        return marcada && (fechaFin == null || !hoy.isAfter(fechaFin));
    }

    public static boolean puedeAutorizarExcepcion(Rol rol) {
        return rol == Rol.GERENCIA || rol == Rol.ENCARGADO_MANT;
    }

    /**
     * Valida el ejecutor elegido.
     *
     * @return true si se aplicó una excepción de garantía (hay que registrarla en bitácora).
     */
    public static boolean validar(boolean garantiaVigente, boolean polizaActiva, Ejecutor ejecutor,
            boolean excepcionSolicitada, String motivo, Rol rol) {
        if (ejecutor != Ejecutor.INTERNO || (!garantiaVigente && !polizaActiva)) {
            return false;
        }
        String cobertura = garantiaVigente ? "garantía vigente" : "póliza de servicio activa";
        if (!excepcionSolicitada) {
            throw new ReglaNegocioException("El activo tiene " + cobertura
                    + ": debe atenderlo el proveedor (ejecutor EXTERNO). Solo Gerencia o el Encargado de "
                    + "mantenimiento pueden registrar una excepción.");
        }
        if (!puedeAutorizarExcepcion(rol)) {
            throw new ReglaNegocioException("Solo Gerencia o el Encargado de mantenimiento pueden autorizar "
                    + "una excepción de garantía/póliza.");
        }
        if (Texto.vacio(motivo)) {
            throw new ReglaNegocioException("La excepción de garantía/póliza requiere un motivo.");
        }
        return true;
    }
}
