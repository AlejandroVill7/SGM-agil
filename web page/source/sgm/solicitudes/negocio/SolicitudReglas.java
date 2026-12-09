package sgm.solicitudes.negocio;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;
import sgm.comun.modelo.Rol;
import sgm.comun.util.Texto;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;

/** Transiciones de estado, bloqueo por calidad y cambio de prioridad de solicitudes. */
public final class SolicitudReglas {

    private static final Map<EstadoSolicitud, Set<EstadoSolicitud>> TRANSICIONES = new EnumMap<>(EstadoSolicitud.class);

    static {
        TRANSICIONES.put(EstadoSolicitud.PENDIENTE, EnumSet.of(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CANCELADO));
        TRANSICIONES.put(EstadoSolicitud.EN_PROCESO, EnumSet.of(EstadoSolicitud.ESPERA_PROVEEDOR,
                EstadoSolicitud.CONCLUIDO, EstadoSolicitud.CANCELADO));
        TRANSICIONES.put(EstadoSolicitud.ESPERA_PROVEEDOR, EnumSet.of(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CANCELADO));
        TRANSICIONES.put(EstadoSolicitud.CONCLUIDO, EnumSet.noneOf(EstadoSolicitud.class));
        TRANSICIONES.put(EstadoSolicitud.CANCELADO, EnumSet.noneOf(EstadoSolicitud.class));
    }

    private SolicitudReglas() {
    }

    /** Estados a los que se puede pasar desde el estado actual. */
    public static Set<EstadoSolicitud> siguientes(EstadoSolicitud actual) {
        return Collections.unmodifiableSet(TRANSICIONES.getOrDefault(actual, EnumSet.noneOf(EstadoSolicitud.class)));
    }

    public static boolean esTransicionValida(EstadoSolicitud de, EstadoSolicitud a) {
        return de != null && a != null && siguientes(de).contains(a);
    }

    public static boolean esAbierta(EstadoSolicitud estado) {
        return estado == EstadoSolicitud.PENDIENTE || estado == EstadoSolicitud.EN_PROCESO
                || estado == EstadoSolicitud.ESPERA_PROVEEDOR;
    }

    /** Valida la transición; concluir exige capturar el trabajo realizado. */
    public static void validarTransicion(EstadoSolicitud de, EstadoSolicitud a, String trabajoRealizado) {
        if (!esTransicionValida(de, a)) {
            throw new ReglaNegocioException("No se permite cambiar la solicitud de «"
                    + etiqueta(de) + "» a «" + etiqueta(a) + "».");
        }
        if (a == EstadoSolicitud.CONCLUIDO && Texto.vacio(trabajoRealizado)) {
            throw new ReglaNegocioException("Para concluir la solicitud describe el trabajo realizado.");
        }
    }

    /**
     * Estado del activo después de que su solicitud cambie a {@code nuevoEstadoSolicitud}.
     * Si impacta calidad, EN_PROCESO lo bloquea. CONCLUIDO/CANCELADO libera un activo bloqueado
     * (aunque mientras tanto le hayan quitado la marca de calidad), salvo que otra solicitud del
     * mismo activo siga en curso (en proceso o en espera de proveedor).
     */
    public static EstadoActivo estadoActivoTras(EstadoSolicitud nuevoEstadoSolicitud, boolean impactaCalidad,
            EstadoActivo estadoActual, boolean otraSolicitudEnCurso) {
        if (nuevoEstadoSolicitud == EstadoSolicitud.EN_PROCESO) {
            return impactaCalidad ? EstadoActivo.BLOQUEADO : estadoActual;
        }
        if ((nuevoEstadoSolicitud == EstadoSolicitud.CONCLUIDO || nuevoEstadoSolicitud == EstadoSolicitud.CANCELADO)
                && estadoActual == EstadoActivo.BLOQUEADO && !otraSolicitudEnCurso) {
            return EstadoActivo.OPERATIVO;
        }
        return estadoActual;
    }

    /**
     * El Técnico solo ve (en la lista, el detalle, el PDF y las fotos) las solicitudes que tiene asignadas;
     * los demás roles ven todas.
     */
    public static boolean puedeVer(Rol rol, Long usuarioId, Long tecnicoAsignadoId) {
        if (rol != Rol.TECNICO) {
            return true;
        }
        return tecnicoAsignadoId != null && tecnicoAsignadoId.equals(usuarioId);
    }

    /**
     * Quién cambia el estado: Gerencia, el Encargado o el técnico asignado (siguiendo las transiciones);
     * el solicitante solo puede cancelarla mientras está Pendiente.
     */
    public static boolean puedeCambiarEstado(Rol rol, boolean esTecnicoAsignado, boolean esSolicitante,
            EstadoSolicitud actual, EstadoSolicitud nuevo) {
        if (esGestor(rol) || esTecnicoAsignado) {
            return true;
        }
        return esSolicitante && actual == EstadoSolicitud.PENDIENTE && nuevo == EstadoSolicitud.CANCELADO;
    }

    /** El historial (bitácora) de una solicitud no se le muestra al Técnico. */
    public static boolean puedeVerHistorial(Rol rol) {
        return rol != Rol.TECNICO;
    }

    /** Gerencia y el Encargado de mantenimiento gestionan solicitudes (asignan, cambian ejecutor, eliminan). */
    public static boolean esGestor(Rol rol) {
        return rol == Rol.GERENCIA || rol == Rol.ENCARGADO_MANT;
    }

    /** Editar los datos (activo, tipo, descripción, ejecutor): solo mientras está Pendiente, el solicitante o un gestor. */
    public static boolean puedeEditar(Rol rol, boolean esSolicitante, EstadoSolicitud estado) {
        return estado == EstadoSolicitud.PENDIENTE && (esSolicitante || esGestor(rol));
    }

    /** Eliminar: solo Gerencia y el Encargado de mantenimiento, en cualquier estado. */
    public static boolean puedeEliminar(Rol rol) {
        return esGestor(rol);
    }

    /** Solo Gerencia cambia la prioridad, con motivo, y a un valor distinto del actual. */
    public static void validarCambioPrioridad(Rol rol, Prioridad actual, Prioridad nueva, String motivo) {
        if (rol != Rol.GERENCIA) {
            throw new ReglaNegocioException("Solo Gerencia puede cambiar la prioridad de una solicitud.");
        }
        if (nueva == null) {
            throw new ReglaNegocioException("Selecciona la nueva prioridad.");
        }
        if (nueva == actual) {
            throw new ReglaNegocioException("La solicitud ya tiene prioridad " + nueva.getEtiqueta() + ".");
        }
        if (Texto.vacio(motivo)) {
            throw new ReglaNegocioException("El cambio de prioridad requiere un motivo.");
        }
    }

    private static String etiqueta(EstadoSolicitud e) {
        return e == null ? "(sin estado)" : e.getEtiqueta();
    }
}
