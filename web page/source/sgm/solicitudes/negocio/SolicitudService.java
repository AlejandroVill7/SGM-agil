package sgm.solicitudes.negocio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.activos.datos.ActivoFacade;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.EstadoActivo;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.negocio.UsuarioVigente;
import sgm.comun.util.Texto;
import sgm.solicitudes.datos.SolicitudFacade;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoSolicitud;

/** Ciclo de vida de las solicitudes de mantenimiento y la fila visible. */
@Stateless
public class SolicitudService {

    @EJB
    private SolicitudFacade solicitudFacade;

    @EJB
    private ActivoFacade activoFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private BitacoraService bitacora;

    public SolicitudMantenimiento obtener(Long id) {
        return solicitudFacade.find(id);
    }

    public List<SolicitudMantenimiento> buscar(EstadoSolicitud estado, Prioridad prioridad, Long departamentoId,
            boolean soloAbiertas) {
        return solicitudFacade.buscar(estado, prioridad, departamentoId, soloAbiertas);
    }

    /** Solicitudes abiertas en el orden de la fila (prioridad y folio). */
    public List<SolicitudMantenimiento> cola() {
        return FilaReglas.ordenar(solicitudFacade.abiertas(), SolicitudMantenimiento::getPrioridad,
                SolicitudMantenimiento::getFolio);
    }

    /** Posición en la fila (1..n) por folio de cada solicitud abierta. */
    public Map<String, Integer> posicionesEnFila() {
        return FilaReglas.posiciones(solicitudFacade.abiertas(), SolicitudMantenimiento::getPrioridad,
                SolicitudMantenimiento::getFolio);
    }

    public Map<EstadoSolicitud, Long> conteoPorEstado() {
        return solicitudFacade.conteoPorEstado();
    }

    public List<SolicitudMantenimiento> deUsuario(Long usuarioId) {
        return solicitudFacade.deUsuario(usuarioId);
    }

    public List<Usuario> tecnicos() {
        return usuarioFacade.listarPorRol(Rol.TECNICO);
    }

    /** Registra una solicitud nueva con folio consecutivo del año. */
    public SolicitudMantenimiento crear(Long activoId, TipoSolicitud tipo, Prioridad prioridad, Ejecutor ejecutor,
            String descripcion, boolean excepcionGarantia, String motivoExcepcion, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (u.getRol() == Rol.CALIDAD) {
            throw new ReglaNegocioException("El rol Calidad solo consulta; no registra solicitudes.");
        }
        Activo activo = activoFacade.find(activoId);
        if (activo == null) {
            throw new ReglaNegocioException("Selecciona el activo a atender.");
        }
        if (tipo == null || prioridad == null || ejecutor == null) {
            throw new ReglaNegocioException("Tipo, prioridad y ejecutor son obligatorios.");
        }
        if (Texto.vacio(descripcion)) {
            throw new ReglaNegocioException("Describe la falla o el servicio requerido.");
        }
        boolean excepcion = GarantiaReglas.validar(
                GarantiaReglas.garantiaVigente(activo.isGarantiaVigente(), activo.getFechaFinGarantia(), LocalDate.now()),
                activo.isPolizaActiva(), ejecutor, excepcionGarantia, motivoExcepcion, u.getRol());

        int anio = LocalDate.now().getYear();
        int consecutivo = FolioReglas.siguienteConsecutivo(solicitudFacade.bloquearYObtenerMaxConsecutivo(anio));
        SolicitudMantenimiento s = new SolicitudMantenimiento();
        s.setAnio(anio);
        s.setConsecutivo(consecutivo);
        s.setFolio(FolioReglas.formatear(anio, consecutivo));
        s.setTipo(tipo);
        s.setActivo(activo);
        s.setDepartamento(activo.getDepartamento());
        s.setSolicitante(u);
        s.setDescripcion(descripcion.trim());
        s.setPrioridad(prioridad);
        s.setEstado(EstadoSolicitud.PENDIENTE);
        s.setEjecutor(ejecutor);
        s.setExcepcionGarantia(excepcion);
        s.setMotivoExcepcion(excepcion ? motivoExcepcion.trim() : null);
        s.setFechaSolicitud(LocalDateTime.now());
        solicitudFacade.createAndFlush(s);
        bitacora.registrar(usuarioId, "ALTA", BitacoraService.ENT_SOLICITUD, s.getId(), "Solicitud " + s.getFolio()
                + " (" + tipo + ", prioridad " + prioridad + ", ejecutor " + ejecutor + ") para " + activo.getEtiqueta());
        if (excepcion) {
            bitacora.registrar(usuarioId, "EXCEPCION_GARANTIA", BitacoraService.ENT_SOLICITUD, s.getId(),
                    "Excepción de garantía/póliza en " + s.getFolio() + ": " + s.getMotivoExcepcion());
        }
        return s;
    }

    /** Cambia el estado aplicando transiciones válidas y el bloqueo por calidad del activo. */
    public SolicitudMantenimiento cambiarEstado(Long solicitudId, EstadoSolicitud nuevo, String trabajoRealizado,
            Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerir(solicitudId);
        boolean gestor = u.getRol() == Rol.ENCARGADO_MANT || u.getRol() == Rol.GERENCIA;
        boolean tecnicoAsignado = u.getRol() == Rol.TECNICO && u.equals(s.getTecnico());
        boolean solicitanteCancela = u.equals(s.getSolicitante()) && nuevo == EstadoSolicitud.CANCELADO
                && s.getEstado() == EstadoSolicitud.PENDIENTE;
        if (!gestor && !tecnicoAsignado && !solicitanteCancela) {
            throw new ReglaNegocioException("No tienes permiso para cambiar el estado de esta solicitud.");
        }
        EstadoSolicitud anterior = s.getEstado();
        SolicitudReglas.validarTransicion(anterior, nuevo, trabajoRealizado);
        LocalDateTime ahora = LocalDateTime.now();
        s.setEstado(nuevo);
        if (nuevo == EstadoSolicitud.EN_PROCESO) {
            if (s.getFechaInicio() == null) {
                s.setFechaInicio(ahora);
            }
            if (s.getAutorizadaPor() == null && gestor) {
                s.setAutorizadaPor(u);
            }
        }
        if (nuevo == EstadoSolicitud.CONCLUIDO || nuevo == EstadoSolicitud.CANCELADO) {
            s.setFechaCierre(ahora);
        }
        if (!Texto.vacio(trabajoRealizado)) {
            s.setTrabajoRealizado(trabajoRealizado.trim());
        }
        bitacora.registrar(usuarioId, "CAMBIO_ESTADO", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolio() + ": " + anterior + " → " + nuevo);

        Activo activo = s.getActivo();
        EstadoActivo antes = activo.getEstado();
        boolean otraEnCurso = solicitudFacade.hayOtraEnCurso(activo.getId(), s.getId());
        EstadoActivo despues = SolicitudReglas.estadoActivoTras(nuevo, activo.isImpactaCalidad(), antes, otraEnCurso);
        if (despues != antes) {
            activo.setEstado(despues);
            bitacora.registrar(usuarioId, despues == EstadoActivo.BLOQUEADO ? "BLOQUEO_CALIDAD" : "DESBLOQUEO_CALIDAD",
                    BitacoraService.ENT_ACTIVO, activo.getId(), activo.getEtiqueta() + ": " + antes + " → " + despues
                    + " por solicitud " + s.getFolio());
        }
        return s;
    }

    public SolicitudMantenimiento asignarTecnico(Long solicitudId, Long tecnicoId, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (u.getRol() != Rol.ENCARGADO_MANT && u.getRol() != Rol.GERENCIA) {
            throw new ReglaNegocioException("Solo el Encargado de mantenimiento o Gerencia asignan técnicos.");
        }
        SolicitudMantenimiento s = requerirAbierta(solicitudId);
        Usuario tecnico = usuarioFacade.find(tecnicoId);
        if (tecnico == null || tecnico.getRol() != Rol.TECNICO || !tecnico.isActivo()) {
            throw new ReglaNegocioException("Selecciona un técnico activo.");
        }
        String antes = s.getTecnico() == null ? "(sin asignar)" : s.getTecnico().getNombre();
        s.setTecnico(tecnico);
        bitacora.registrar(usuarioId, "ASIGNAR_TECNICO", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolio() + ": técnico " + antes + " → " + tecnico.getNombre());
        return s;
    }

    public SolicitudMantenimiento cambiarPrioridad(Long solicitudId, Prioridad nueva, String motivo, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerirAbierta(solicitudId);
        Prioridad anterior = s.getPrioridad();
        SolicitudReglas.validarCambioPrioridad(u.getRol(), anterior, nueva, motivo);
        s.setPrioridad(nueva);
        bitacora.registrar(usuarioId, "CAMBIO_PRIORIDAD", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolio() + ": " + u.getNombre() + " cambió prioridad " + anterior + " → " + nueva
                + ". Motivo: " + motivo.trim());
        return s;
    }

    /** Cambia el ejecutor; si el activo tiene garantía/póliza e INTERNO, exige excepción autorizada. */
    public SolicitudMantenimiento cambiarEjecutor(Long solicitudId, Ejecutor ejecutor, boolean excepcion,
            String motivo, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (u.getRol() != Rol.ENCARGADO_MANT && u.getRol() != Rol.GERENCIA) {
            throw new ReglaNegocioException("Solo el Encargado de mantenimiento o Gerencia cambian el ejecutor.");
        }
        SolicitudMantenimiento s = requerirAbierta(solicitudId);
        if (ejecutor == null) {
            throw new ReglaNegocioException("Selecciona el ejecutor.");
        }
        Activo a = s.getActivo();
        boolean aplicada = GarantiaReglas.validar(
                GarantiaReglas.garantiaVigente(a.isGarantiaVigente(), a.getFechaFinGarantia(), LocalDate.now()),
                a.isPolizaActiva(), ejecutor, excepcion, motivo, u.getRol());
        Ejecutor anterior = s.getEjecutor();
        s.setEjecutor(ejecutor);
        s.setExcepcionGarantia(aplicada);
        s.setMotivoExcepcion(aplicada ? motivo.trim() : null);
        bitacora.registrar(usuarioId, "CAMBIO_EJECUTOR", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolio() + ": ejecutor " + anterior + " → " + ejecutor);
        if (aplicada) {
            bitacora.registrar(usuarioId, "EXCEPCION_GARANTIA", BitacoraService.ENT_SOLICITUD, s.getId(),
                    "Excepción de garantía/póliza en " + s.getFolio() + ": " + s.getMotivoExcepcion());
        }
        return s;
    }

    private SolicitudMantenimiento requerir(Long id) {
        SolicitudMantenimiento s = solicitudFacade.find(id);
        if (s == null) {
            throw new ReglaNegocioException("La solicitud no existe.");
        }
        return s;
    }

    private SolicitudMantenimiento requerirAbierta(Long id) {
        SolicitudMantenimiento s = requerir(id);
        if (!s.isAbierta()) {
            throw new ReglaNegocioException("La solicitud " + s.getFolio() + " ya está cerrada.");
        }
        return s;
    }
}
