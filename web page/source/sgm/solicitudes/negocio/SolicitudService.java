package sgm.solicitudes.negocio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.activos.datos.ActivoFacade;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.EstadoActivo;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.negocio.CalendarioReglas;
import sgm.calendario.negocio.ProgramaAnualService;
import sgm.calendario.negocio.ResultadoProgramacion;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.negocio.UsuarioVigente;
import sgm.comun.util.Texto;
import sgm.solicitudes.datos.EvidenciaFacade;
import sgm.solicitudes.datos.SolicitudFacade;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.Prioridad;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoSolicitud;

/**
 * Solicitudes de mantenimiento: CRUD (crear, consultar, editar, eliminar), ciclo de vida
 * (estado, técnico, prioridad, ejecutor) y la fila visible.
 * Toda alta o cambio queda en la bitácora con el folio corto de la solicitud.
 */
@Stateless
public class SolicitudService {

    @EJB
    private SolicitudFacade solicitudFacade;

    @EJB
    private EvidenciaFacade evidenciaFacade;

    @EJB
    private ActivoFacade activoFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private ProgramaAnualService programaService;

    @EJB
    private BitacoraService bitacora;

    // =========================================================================
    // Consultar (R)
    // =========================================================================

    public SolicitudMantenimiento obtener(Long id) {
        return solicitudFacade.find(id);
    }

    /** Búsqueda de la lista. El folio puede ser corto (3F2A9C1E), completo o solo una parte; se ignoran "#" y espacios. */
    public List<SolicitudMantenimiento> buscar(String folio, EstadoSolicitud estado, Prioridad prioridad,
            Long departamentoId, boolean soloAbiertas) {
        String limpio = folio == null ? null : folio.replace("#", "").trim();
        return solicitudFacade.buscar(limpio, estado, prioridad, departamentoId, soloAbiertas);
    }

    /** Solicitudes abiertas en el orden de la fila (prioridad y antigüedad). */
    public List<SolicitudMantenimiento> cola() {
        return FilaReglas.ordenar(solicitudFacade.abiertas(), SolicitudMantenimiento::getPrioridad,
                SolicitudMantenimiento::getFechaSolicitud, SolicitudMantenimiento::getFolio);
    }

    /** Posición en la fila (1..n) por folio de cada solicitud abierta. */
    public Map<String, Integer> posicionesEnFila() {
        return FilaReglas.posiciones(solicitudFacade.abiertas(), SolicitudMantenimiento::getPrioridad,
                SolicitudMantenimiento::getFechaSolicitud, SolicitudMantenimiento::getFolio);
    }

    public Map<EstadoSolicitud, Long> conteoPorEstado() {
        return solicitudFacade.conteoPorEstado();
    }

    public List<SolicitudMantenimiento> deUsuario(Long usuarioId) {
        return solicitudFacade.deUsuario(usuarioId);
    }

    public long contarEvidencias(Long solicitudId) {
        return solicitudFacade.contarEvidencias(solicitudId);
    }

    /** true si al eliminar esta solicitud su activo dejaría de estar bloqueado por calidad. */
    public boolean liberaActivoAlEliminar(SolicitudMantenimiento s) {
        return s.getActivo().getEstado() == EstadoActivo.BLOQUEADO
                && !solicitudFacade.hayOtraEnCurso(s.getActivo().getId(), s.getId());
    }

    public List<Usuario> tecnicos() {
        return usuarioFacade.listarPorRol(Rol.TECNICO);
    }

    // =========================================================================
    // Crear (C)
    // =========================================================================

    /** Registra una solicitud nueva; el folio es un UUID. */
    public SolicitudMantenimiento crear(Long activoId, TipoSolicitud tipo, Prioridad prioridad, Ejecutor ejecutor,
            String descripcion, boolean excepcionGarantia, String motivoExcepcion, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (u.getRol() == Rol.CALIDAD) {
            throw new ReglaNegocioException("El rol Calidad solo consulta; no registra solicitudes.");
        }
        if (prioridad == null) {
            throw new ReglaNegocioException("Indica qué tan urgente es.");
        }
        Activo activo = requerirActivo(activoId);
        validarDatos(tipo, ejecutor, descripcion);
        boolean excepcion = validarGarantia(activo, ejecutor, excepcionGarantia, motivoExcepcion, u.getRol());

        SolicitudMantenimiento s = new SolicitudMantenimiento();
        s.setFolio(FolioReglas.nuevo());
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

        bitacora.registrar(usuarioId, "ALTA", BitacoraService.ENT_SOLICITUD, s.getId(), "Solicitud " + s.getFolioCorto()
                + " (" + tipo + ", prioridad " + prioridad + ", ejecutor " + ejecutor + ") para " + activo.getEtiqueta());
        registrarExcepcion(s, excepcion, usuarioId);
        return s;
    }

    // =========================================================================
    // Editar (U) — datos de la solicitud mientras está Pendiente
    // =========================================================================

    /**
     * Edita activo, tipo, descripción y ejecutor (con su excepción de garantía).
     * Solo mientras está Pendiente y solo el solicitante, Gerencia o el Encargado.
     * La prioridad no se edita aquí: la cambia Gerencia con motivo ({@link #cambiarPrioridad}).
     */
    public SolicitudMantenimiento editar(Long solicitudId, Long activoId, TipoSolicitud tipo, Ejecutor ejecutor,
            String descripcion, boolean excepcionGarantia, String motivoExcepcion, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerir(solicitudId);
        if (!SolicitudReglas.puedeEditar(u.getRol(), u.equals(s.getSolicitante()), s.getEstado())) {
            throw new ReglaNegocioException(s.getEstado() != EstadoSolicitud.PENDIENTE
                    ? "Solo se puede editar mientras la solicitud está Pendiente."
                    : "Solo el solicitante, Gerencia o el Encargado de mantenimiento pueden editarla.");
        }
        Activo activo = requerirActivo(activoId);
        validarDatos(tipo, ejecutor, descripcion);
        boolean excepcion = validarGarantia(activo, ejecutor, excepcionGarantia, motivoExcepcion, u.getRol());

        // Lista de cambios para la bitácora (solo lo que cambió)
        List<String> cambios = new ArrayList<>();
        if (!activo.equals(s.getActivo())) {
            cambios.add("activo " + s.getActivo().getCodigoInterno() + " → " + activo.getCodigoInterno());
        }
        if (tipo != s.getTipo()) {
            cambios.add("tipo " + s.getTipo() + " → " + tipo);
        }
        if (ejecutor != s.getEjecutor()) {
            cambios.add("ejecutor " + s.getEjecutor() + " → " + ejecutor);
        }
        if (!descripcion.trim().equals(s.getDescripcion())) {
            cambios.add("descripción");
        }

        s.setActivo(activo);
        s.setDepartamento(activo.getDepartamento());
        s.setTipo(tipo);
        s.setDescripcion(descripcion.trim());
        s.setEjecutor(ejecutor);
        boolean excepcionNueva = excepcion && !s.isExcepcionGarantia();
        s.setExcepcionGarantia(excepcion);
        s.setMotivoExcepcion(excepcion ? motivoExcepcion.trim() : null);

        bitacora.registrar(usuarioId, "EDICION", BitacoraService.ENT_SOLICITUD, s.getId(), s.getFolioCorto() + ": "
                + (cambios.isEmpty() ? "sin cambios en los datos" : String.join(", ", cambios)));
        registrarExcepcion(s, excepcionNueva, usuarioId);
        return s;
    }

    // =========================================================================
    // Eliminar (D)
    // =========================================================================

    /**
     * Elimina la solicitud y sus evidencias (registros y archivos). Solo Gerencia o el Encargado de mantenimiento.
     * Si el activo estaba bloqueado por calidad y no tiene otra solicitud en curso, se libera.
     * La bitácora conserva qué se eliminó y quién lo hizo.
     *
     * @return el folio corto de la solicitud eliminada
     */
    public String eliminar(Long solicitudId, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (!SolicitudReglas.puedeEliminar(u.getRol())) {
            throw new ReglaNegocioException("Solo Gerencia o el Encargado de mantenimiento pueden eliminar solicitudes.");
        }
        SolicitudMantenimiento s = requerir(solicitudId);
        String folio = s.getFolioCorto();

        // Liberar el activo como si la solicitud se cancelara
        Activo activo = s.getActivo();
        EstadoActivo antes = activo.getEstado();
        EstadoActivo despues = SolicitudReglas.estadoActivoTras(EstadoSolicitud.CANCELADO, activo.isImpactaCalidad(),
                antes, solicitudFacade.hayOtraEnCurso(activo.getId(), s.getId()));
        if (despues != antes) {
            activo.setEstado(despues);
            bitacora.registrar(usuarioId, "DESBLOQUEO_CALIDAD", BitacoraService.ENT_ACTIVO, activo.getId(),
                    activo.getEtiqueta() + ": " + antes + " → " + despues + " al eliminar la solicitud " + folio);
        }

        bitacora.registrar(usuarioId, "ELIMINAR", BitacoraService.ENT_SOLICITUD, s.getId(), "Se eliminó la solicitud "
                + folio + " (" + s.getEstado() + ", " + s.getTipo() + ", " + activo.getEtiqueta() + "): "
                + s.getDescripcion());
        programaService.desligarSolicitud(s.getId());          // su marca del calendario queda sin solicitud
        List<String> archivos = evidenciaFacade.rutasDeSolicitud(s.getId());
        solicitudFacade.eliminarEvidencias(s.getId());
        solicitudFacade.remove(s);
        archivos.forEach(AlmacenEvidencias::borrar);          // las fotos también se borran del disco
        return folio;
    }

    // =========================================================================
    // Ciclo de vida (acciones del detalle)
    // =========================================================================

    /** Cambia el estado aplicando transiciones válidas y el bloqueo por calidad del activo. */
    public SolicitudMantenimiento cambiarEstado(Long solicitudId, EstadoSolicitud nuevo, String trabajoRealizado,
            Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerir(solicitudId);
        boolean gestor = SolicitudReglas.esGestor(u.getRol());
        boolean tecnicoAsignado = u.getRol() == Rol.TECNICO && u.equals(s.getTecnico());
        boolean solicitanteCancela = u.equals(s.getSolicitante()) && nuevo == EstadoSolicitud.CANCELADO
                && s.getEstado() == EstadoSolicitud.PENDIENTE;
        if (!gestor && !tecnicoAsignado && !solicitanteCancela) {
            throw new ReglaNegocioException("No tienes permiso para cambiar el estado de esta solicitud.");
        }
        EstadoSolicitud anterior = s.getEstado();
        SolicitudReglas.validarTransicion(anterior, nuevo, trabajoRealizado);
        if (nuevo == EstadoSolicitud.CONCLUIDO
                && CalidadReglas.requiereValidacion(s.getActivo().isImpactaCalidad(), s.isValidadaCalidad())) {
            throw new ReglaNegocioException("Falta la validación de Calidad: el activo impacta calidad y Calidad debe aprobarlo antes de concluir.");
        }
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
                s.getFolioCorto() + ": " + anterior + " → " + nuevo);

        Activo activo = s.getActivo();
        EstadoActivo antes = activo.getEstado();
        boolean otraEnCurso = solicitudFacade.hayOtraEnCurso(activo.getId(), s.getId());
        EstadoActivo despues = SolicitudReglas.estadoActivoTras(nuevo, activo.isImpactaCalidad(), antes, otraEnCurso);
        if (despues != antes) {
            activo.setEstado(despues);
            bitacora.registrar(usuarioId, despues == EstadoActivo.BLOQUEADO ? "BLOQUEO_CALIDAD" : "DESBLOQUEO_CALIDAD",
                    BitacoraService.ENT_ACTIVO, activo.getId(), activo.getEtiqueta() + ": " + antes + " → " + despues
                    + " por solicitud " + s.getFolioCorto());
        }
        return s;
    }

    /** Calidad firma la validación con la firma dibujada (data URL PNG) y se guarda un sello de integridad. */
    public SolicitudMantenimiento validarCalidad(Long solicitudId, String firmaPng, String observaciones, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerir(solicitudId);
        if (!CalidadReglas.puedeValidar(u.getRol(), s.getActivo().isImpactaCalidad(), s.getEstado(), s.isValidadaCalidad())) {
            throw new ReglaNegocioException("Solo Calidad puede validar un activo pendiente de calidad en proceso o en espera de proveedor.");
        }
        byte[] imagen = CalidadReglas.decodificarFirma(firmaPng);
        String notas = observaciones == null ? "" : observaciones.trim();
        if (notas.length() > 500) {
            throw new ReglaNegocioException("Las observaciones de calidad admiten hasta 500 caracteres.");
        }
        LocalDateTime fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        String sello = CalidadReglas.firmar(s.getFolio(), u.getNumEmpleado(), fecha, notas, imagen);
        s.setCalidadValidadaPor(u);
        s.setCalidadFecha(fecha);
        s.setCalidadFirma(sello);
        s.setCalidadFirmaImagen(imagen);
        s.setCalidadObservaciones(notas);
        bitacora.registrar(usuarioId, "VALIDACION_CALIDAD", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolioCorto() + ": validada por " + u.getNombre() + " · sello " + CalidadReglas.firmaCorta(sello));
        return s;
    }

    public SolicitudMantenimiento asignarTecnico(Long solicitudId, Long tecnicoId, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (!SolicitudReglas.esGestor(u.getRol())) {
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
                s.getFolioCorto() + ": técnico " + antes + " → " + tecnico.getNombre());
        return s;
    }

    public SolicitudMantenimiento cambiarPrioridad(Long solicitudId, Prioridad nueva, String motivo, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerirAbierta(solicitudId);
        Prioridad anterior = s.getPrioridad();
        SolicitudReglas.validarCambioPrioridad(u.getRol(), anterior, nueva, motivo);
        s.setPrioridad(nueva);
        bitacora.registrar(usuarioId, "CAMBIO_PRIORIDAD", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolioCorto() + ": " + u.getNombre() + " cambió prioridad " + anterior + " → " + nueva
                + ". Motivo: " + motivo.trim());
        return s;
    }

    /**
     * Cambia el ejecutor de una solicitud ya en curso (en proceso o en espera de proveedor).
     * Mientras está Pendiente el ejecutor se cambia con {@link #editar}.
     */
    public SolicitudMantenimiento cambiarEjecutor(Long solicitudId, Ejecutor ejecutor, boolean excepcion,
            String motivo, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (!SolicitudReglas.esGestor(u.getRol())) {
            throw new ReglaNegocioException("Solo el Encargado de mantenimiento o Gerencia cambian el ejecutor.");
        }
        SolicitudMantenimiento s = requerirAbierta(solicitudId);
        if (ejecutor == null) {
            throw new ReglaNegocioException("Selecciona el ejecutor.");
        }
        boolean aplicada = validarGarantia(s.getActivo(), ejecutor, excepcion, motivo, u.getRol());
        Ejecutor anterior = s.getEjecutor();
        s.setEjecutor(ejecutor);
        s.setExcepcionGarantia(aplicada);
        s.setMotivoExcepcion(aplicada ? motivo.trim() : null);
        bitacora.registrar(usuarioId, "CAMBIO_EJECUTOR", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolioCorto() + ": ejecutor " + anterior + " → " + ejecutor);
        registrarExcepcion(s, aplicada, usuarioId);
        return s;
    }

    /**
     * Fecha programada (día) de una solicitud abierta. La cambia quien puede editar el calendario de ese activo
     * (Encargado de mantenimiento: cualquiera; Jefe de departamento: los de su departamento).
     * Si la solicitud viene del calendario, la fecha debe quedar en el año de su marca, y si cae en otro mes
     * la marca se mueve a ese mes con las reglas del calendario (realizado, calibración después del preventivo
     * y aviso de saturación).
     *
     * @return advertencia de saturación del calendario, o null
     */
    public String cambiarFechaProgramada(Long solicitudId, LocalDate fecha, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = requerirAbierta(solicitudId);
        Long depU = u.getDepartamento() == null ? null : u.getDepartamento().getId();
        if (!CalendarioReglas.puedeEditar(u.getRol(), depU, s.getActivo().getDepartamento().getId())) {
            throw new ReglaNegocioException(u.getRol() == Rol.JEFE_DEPTO
                    ? "Solo puedes cambiar la fecha de solicitudes de activos de tu departamento."
                    : "Solo el Encargado de mantenimiento o el Jefe del departamento del activo cambian la fecha.");
        }
        if (fecha == null) {
            throw new ReglaNegocioException("Elige la fecha programada.");
        }
        LocalDate anterior = s.getFechaProgramada();
        if (fecha.equals(anterior)) {
            throw new ReglaNegocioException("Esa ya es la fecha programada.");
        }

        String advertencia = null;
        String calendario = "";
        ProgramaAnual p = programaService.deSolicitud(s.getId());
        if (p != null) {
            CalendarioReglas.validarFechaEnAnio(fecha, p.getAnio());
            int mesAnterior = p.getMes();
            if (fecha.getMonthValue() != mesAnterior) {
                ResultadoProgramacion r = programaService.programar(p.getActivo().getId(), p.getAnio(), p.getTipo(),
                        p.getEjecutor(), fecha.getMonthValue(), usuarioId);
                advertencia = r.getAdvertencia();
                calendario = "; en el calendario pasó de " + CalendarioReglas.nombreMes(mesAnterior) + " a "
                        + CalendarioReglas.nombreMes(fecha.getMonthValue());
            }
        }
        s.setFechaProgramada(fecha);
        bitacora.registrar(usuarioId, "CAMBIO_FECHA", BitacoraService.ENT_SOLICITUD, s.getId(), s.getFolioCorto()
                + ": fecha programada " + (anterior == null ? "(sin fecha)" : anterior.format(FMT_FECHA)) + " → "
                + fecha.format(FMT_FECHA) + calendario);
        return advertencia;
    }

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // =========================================================================
    // Apoyo
    // =========================================================================

    private SolicitudMantenimiento requerir(Long id) {
        SolicitudMantenimiento s = id == null ? null : solicitudFacade.find(id);
        if (s == null) {
            throw new ReglaNegocioException("La solicitud no existe o ya fue eliminada.");
        }
        return s;
    }

    private SolicitudMantenimiento requerirAbierta(Long id) {
        SolicitudMantenimiento s = requerir(id);
        if (!s.isAbierta()) {
            throw new ReglaNegocioException("La solicitud " + s.getFolioCorto() + " ya está cerrada.");
        }
        return s;
    }

    private Activo requerirActivo(Long activoId) {
        Activo activo = activoId == null ? null : activoFacade.find(activoId);
        if (activo == null) {
            throw new ReglaNegocioException("Elige el equipo que necesita atención.");
        }
        return activo;
    }

    private static void validarDatos(TipoSolicitud tipo, Ejecutor ejecutor, String descripcion) {
        if (tipo == null || ejecutor == null) {
            throw new ReglaNegocioException("Tipo y ejecutor son obligatorios.");
        }
        if (Texto.vacio(descripcion)) {
            throw new ReglaNegocioException("Describe la falla o el servicio requerido.");
        }
    }

    /** Regla de garantía/póliza; devuelve true si se aplicó una excepción autorizada. */
    private static boolean validarGarantia(Activo activo, Ejecutor ejecutor, boolean excepcion, String motivo, Rol rol) {
        return GarantiaReglas.validar(
                GarantiaReglas.garantiaVigente(activo.isGarantiaVigente(), activo.getFechaFinGarantia(), LocalDate.now()),
                activo.isPolizaActiva(), ejecutor, excepcion, motivo, rol);
    }

    private void registrarExcepcion(SolicitudMantenimiento s, boolean aplicada, Long usuarioId) {
        if (aplicada) {
            bitacora.registrar(usuarioId, "EXCEPCION_GARANTIA", BitacoraService.ENT_SOLICITUD, s.getId(),
                    "Excepción de garantía/póliza en " + s.getFolioCorto() + ": " + s.getMotivoExcepcion());
        }
    }
}
