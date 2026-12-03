package sgm.calendario.negocio;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.activos.datos.ActivoFacade;
import sgm.activos.modelo.Activo;
import sgm.calendario.datos.ProgramaAnualFacade;
import sgm.calendario.modelo.EstadoPrograma;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.modelo.TipoPrograma;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.negocio.UsuarioVigente;

/** Calendario anual compartido de mantenimiento preventivo y calibración. */
@Stateless
public class ProgramaAnualService {

    @EJB
    private ProgramaAnualFacade programaFacade;

    @EJB
    private ActivoFacade activoFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private BitacoraService bitacora;

    public List<ProgramaAnual> listar(int anio, Long departamentoId, TipoPrograma tipo) {
        return programaFacade.delAnio(anio, departamentoId, tipo);
    }

    /** Carga de preventivos internos por mes (índice 0 = enero), sin filtros. */
    public long[] cargaPorMes(int anio) {
        return CalendarioReglas.cargaPorMes(programaFacade.delAnio(anio, null, null), ProgramaAnual::getMes,
                ProgramaAnual::getTipo, ProgramaAnual::getEjecutor);
    }

    public List<Integer> anios() {
        return programaFacade.anios();
    }

    public ProgramaAnual obtener(Long id) {
        return programaFacade.find(id);
    }

    /**
     * Registra o mueve (si ya existe para activo/año/tipo) un mantenimiento o calibración.
     * Devuelve advertencia (no bloqueante) si el mes ya está saturado.
     */
    public ResultadoProgramacion programar(Long activoId, int anio, TipoPrograma tipo, Ejecutor ejecutor, int mes,
            Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        Activo activo = activoFacade.find(activoId);
        if (activo == null) {
            throw new ReglaNegocioException("Selecciona el activo a programar.");
        }
        if (tipo == null || ejecutor == null) {
            throw new ReglaNegocioException("Tipo y ejecutor son obligatorios.");
        }
        if (anio < 2000 || anio > 2100) {
            throw new ReglaNegocioException("Año inválido.");
        }
        CalendarioReglas.validarMes(mes);
        verificarPermiso(u, activo);

        ProgramaAnual existente = programaFacade.buscar(activoId, anio, tipo);
        if (existente != null && existente.getEstado() == EstadoPrograma.REALIZADO) {
            throw new ReglaNegocioException("Ese " + tipo.getEtiqueta().toLowerCase()
                    + " ya se marcó como realizado; no se puede mover.");
        }
        TipoPrograma otroTipo = tipo == TipoPrograma.PREVENTIVO ? TipoPrograma.CALIBRACION : TipoPrograma.PREVENTIVO;
        ProgramaAnual otro = programaFacade.buscar(activoId, anio, otroTipo);
        Integer mesOtro = otro == null ? null : otro.getMes();
        if (tipo == TipoPrograma.PREVENTIVO) {
            CalendarioReglas.validarMantenimientoAntesDeCalibracion(mes, mesOtro);
        } else {
            CalendarioReglas.validarMantenimientoAntesDeCalibracion(mesOtro, mes);
        }

        long cargaExistente = programaFacade.cargaPreventivaInterna(anio, mes,
                existente == null ? null : existente.getId());
        String advertencia = CalendarioReglas.advertenciaSaturacion(cargaExistente, mes, tipo, ejecutor,
                cargaPorMes(anio));

        ProgramaAnual p;
        boolean movido = existente != null;
        if (existente == null) {
            p = new ProgramaAnual();
            p.setActivo(activo);
            p.setAnio(anio);
            p.setTipo(tipo);
            p.setEjecutor(ejecutor);
            p.setMes(mes);
            p.setEstado(EstadoPrograma.PROGRAMADO);
            p.setRegistradoPor(u);
            p.setFechaRegistro(LocalDateTime.now());
            programaFacade.createAndFlush(p);
            bitacora.registrar(usuarioId, "PROGRAMAR", BitacoraService.ENT_PROGRAMA, p.getId(), tipo + " "
                    + ejecutor + " de " + activo.getEtiqueta() + " en " + CalendarioReglas.nombreMes(mes) + " " + anio
                    + (advertencia != null ? " (mes saturado: " + cargaExistente + ")" : ""));
        } else {
            p = existente;
            int mesAnterior = p.getMes();
            Ejecutor ejecutorAnterior = p.getEjecutor();
            p.setMes(mes);
            p.setEjecutor(ejecutor);
            if (mesAnterior != mes) {
                p.setEstado(EstadoPrograma.REPROGRAMADO);
            }
            bitacora.registrar(usuarioId, "REPROGRAMAR", BitacoraService.ENT_PROGRAMA, p.getId(), tipo + " de "
                    + activo.getEtiqueta() + ": " + CalendarioReglas.nombreMes(mesAnterior) + " → "
                    + CalendarioReglas.nombreMes(mes) + ", ejecutor " + ejecutorAnterior + " → " + ejecutor
                    + (advertencia != null ? " (mes saturado: " + cargaExistente + ")" : ""));
        }
        return new ResultadoProgramacion(p, advertencia, movido);
    }

    /** Marca realizado; si el mes real difiere del programado exige justificación del desfase. */
    public ProgramaAnual marcarRealizado(Long programaId, int mesReal, String justificacion, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        ProgramaAnual p = programaFacade.find(programaId);
        if (p == null) {
            throw new ReglaNegocioException("El registro del calendario no existe.");
        }
        verificarPermiso(u, p.getActivo());
        if (p.getEstado() == EstadoPrograma.REALIZADO) {
            throw new ReglaNegocioException("Ya estaba marcado como realizado.");
        }
        CalendarioReglas.validarMesRealNoFuturo(p.getAnio(), mesReal, YearMonth.now());
        CalendarioReglas.validarDesfase(p.getMes(), mesReal, justificacion);
        p.setEstado(EstadoPrograma.REALIZADO);
        p.setMesReal(mesReal);
        p.setJustificacionDesfase(mesReal != p.getMes() ? justificacion.trim() : null);
        bitacora.registrar(usuarioId, "MARCAR_REALIZADO", BitacoraService.ENT_PROGRAMA, p.getId(), p.getTipo() + " de "
                + p.getActivo().getEtiqueta() + " realizado en " + CalendarioReglas.nombreMes(mesReal)
                + (p.isConDesfase() ? " (programado " + CalendarioReglas.nombreMes(p.getMes()) + "; justificación: "
                + p.getJustificacionDesfase() + ")" : ""));
        return p;
    }

    private void verificarPermiso(Usuario u, Activo activo) {
        Long depU = u.getDepartamento() == null ? null : u.getDepartamento().getId();
        if (!CalendarioReglas.puedeEditar(u.getRol(), depU, activo.getDepartamento().getId())) {
            throw new ReglaNegocioException(u.getRol() == Rol.JEFE_DEPTO
                    ? "Solo puedes programar activos de tu departamento."
                    : "Tu rol solo puede consultar el calendario.");
        }
    }
}
