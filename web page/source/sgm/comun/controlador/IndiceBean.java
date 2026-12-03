package sgm.comun.controlador;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.EstadoSolicitud;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.negocio.SolicitudReglas;
import sgm.solicitudes.negocio.SolicitudService;

/** Índice de módulos: resumen de solicitudes por estado y "mis solicitudes" con su posición en fila. */
@Named
@RequestScoped
public class IndiceBean {

    @EJB
    private SolicitudService solicitudService;

    @Inject
    private SesionBean sesion;

    private Map<EstadoSolicitud, Long> conteo;
    private List<SolicitudMantenimiento> misSolicitudes = new ArrayList<>();
    private Map<String, Integer> posiciones;
    private int totalEnFila;

    @PostConstruct
    void init() {
        try {
            conteo = solicitudService.conteoPorEstado();
            posiciones = solicitudService.posicionesEnFila();
            totalEnFila = posiciones.size();
            if (sesion.isAutenticado()) {
                misSolicitudes = new ArrayList<>(solicitudService.deUsuario(sesion.getUsuarioId()));
                // El Técnico solo ve las que tiene asignadas (no las que registró para otro)
                misSolicitudes.removeIf(s -> !SolicitudReglas.puedeVer(sesion.getRol(), sesion.getUsuarioId(),
                        s.getTecnico() == null ? null : s.getTecnico().getId()));
            }
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            conteo = Map.of();
            posiciones = Map.of();
        }
    }

    public List<EstadoSolicitud> getEstados() {
        return List.of(EstadoSolicitud.values());
    }

    public long conteo(EstadoSolicitud e) {
        return conteo.getOrDefault(e, 0L);
    }

    public Integer posicion(SolicitudMantenimiento s) {
        return posiciones.get(s.getFolio());
    }

    public List<SolicitudMantenimiento> getMisSolicitudes() { return misSolicitudes; }
    public int getTotalEnFila() { return totalEnFila; }
}
