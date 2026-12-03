package sgm.solicitudes.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.controlador.SesionBean;
import sgm.solicitudes.modelo.EvidenciaMantenimiento;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoEvidencia;
import sgm.solicitudes.negocio.AlmacenEvidencias;
import sgm.solicitudes.negocio.EvidenciaReglas;
import sgm.solicitudes.negocio.EvidenciaService;

/**
 * Sección "Evidencias fotográficas" del detalle de una solicitud (detalle.xhtml):
 * galería de fotos, formulario para subir y botón para quitar.
 * Usa la solicitud que ya cargó {@link SolicitudDetalleBean} (mismo ciclo de vida: la vista).
 */
@Named
@ViewScoped
public class SolicitudEvidenciasBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private EvidenciaService evidenciaService;

    @Inject
    private SolicitudDetalleBean detalle;

    @Inject
    private SesionBean sesion;

    /** Archivos elegidos en el formulario (no se guardan en la sesión: transient). */
    private transient List<Part> archivos;

    private List<EvidenciaMantenimiento> evidencias;

    // ---------- Consultar ----------

    public List<EvidenciaMantenimiento> getEvidencias() {
        if (evidencias == null) {
            SolicitudMantenimiento s = detalle.getSolicitud();
            evidencias = s == null ? List.of() : evidenciaService.deSolicitud(s.getId());
        }
        return evidencias;
    }

    public List<EvidenciaMantenimiento> getFotos() {
        return getEvidencias().stream().filter(e -> e.getTipo() == TipoEvidencia.FOTO).toList();
    }

    /** Otras evidencias (reportes, informes, certificados) que no son fotos. */
    public List<EvidenciaMantenimiento> getDocumentos() {
        return getEvidencias().stream().filter(e -> e.getTipo() != TipoEvidencia.FOTO).toList();
    }

    public boolean disponible(EvidenciaMantenimiento e) {
        return AlmacenEvidencias.existe(e.getRutaArchivo());
    }

    public String tamano(EvidenciaMantenimiento e) {
        return EvidenciaReglas.tamanoLegible(e.getTamanoBytes());
    }

    // ---------- Visor (foto grande en la misma página: ?foto=ID) ----------

    /** Parámetro de la URL: id de la foto abierta en el visor (null = visor cerrado). */
    private Long foto;

    /** Posición (0..n-1) de la foto abierta dentro de la galería, o -1 si no hay. */
    private int indiceFoto() {
        List<EvidenciaMantenimiento> lista = getFotos();
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).getId().equals(foto)) {
                return i;
            }
        }
        return -1;
    }

    public boolean isVisorAbierto() {
        return foto != null && indiceFoto() >= 0;
    }

    public EvidenciaMantenimiento getFotoActual() {
        int i = indiceFoto();
        return i < 0 ? null : getFotos().get(i);
    }

    /** "2 de 5" */
    public String getPosicionFoto() {
        return (indiceFoto() + 1) + " de " + getFotos().size();
    }

    /** Id de la foto anterior / siguiente (da la vuelta al llegar al extremo); null si solo hay una. */
    public Long getFotoAnterior() {
        List<EvidenciaMantenimiento> lista = getFotos();
        return lista.size() < 2 ? null : lista.get((indiceFoto() - 1 + lista.size()) % lista.size()).getId();
    }

    public Long getFotoSiguiente() {
        List<EvidenciaMantenimiento> lista = getFotos();
        return lista.size() < 2 ? null : lista.get((indiceFoto() + 1) % lista.size()).getId();
    }

    public Long getFoto() { return foto; }
    public void setFoto(Long foto) { this.foto = foto; }

    // ---------- Subir ----------

    public String subir() {
        try {
            List<EvidenciaService.ArchivoSubido> recibidos = new ArrayList<>();
            if (archivos != null) {
                for (Part p : archivos) {
                    if (p.getSize() == 0 && (p.getSubmittedFileName() == null || p.getSubmittedFileName().isBlank())) {
                        continue;                                   // campo enviado sin archivos
                    }
                    recibidos.add(new EvidenciaService.ArchivoSubido(p.getSubmittedFileName(), leer(p)));
                }
            }
            int n = evidenciaService.subirFotos(detalle.getId(), recibidos, sesion.getUsuarioId());
            FacesUtil.info(n == 1 ? "Se agregó 1 foto." : "Se agregaron " + n + " fotos.");
            FacesUtil.conservarMensajes();
            return recargar();
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            return null;
        }
    }

    private static byte[] leer(Part p) {
        EvidenciaReglas.validarTamano(p.getSubmittedFileName(), p.getSize());   // antes de leerla a memoria
        try (InputStream in = p.getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la foto " + p.getSubmittedFileName(), e);
        }
    }

    // ---------- Quitar ----------

    public String quitar(EvidenciaMantenimiento e) {
        try {
            evidenciaService.quitar(e.getId(), sesion.getUsuarioId());
            FacesUtil.info("Foto quitada.");
            FacesUtil.conservarMensajes();
            return recargar();
        } catch (RuntimeException ex) {
            FacesUtil.error(ex);
            return null;
        }
    }

    private String recargar() {
        return "/vistas/solicitudes/detalle?faces-redirect=true&id=" + detalle.getId();
    }

    // ---------- Permisos ----------

    public boolean isPuedeSubir() {
        SolicitudMantenimiento s = detalle.getSolicitud();
        if (s == null) {
            return false;
        }
        boolean esSolicitante = s.getSolicitante().getId().equals(sesion.getUsuarioId());
        boolean esTecnico = s.getTecnico() != null && s.getTecnico().getId().equals(sesion.getUsuarioId());
        return EvidenciaReglas.puedeSubir(sesion.getRol(), esSolicitante, esTecnico, s.getEstado());
    }

    public boolean puedeQuitar(EvidenciaMantenimiento e) {
        return EvidenciaReglas.puedeQuitar(sesion.getRol(), e.getSubidoPor().getId().equals(sesion.getUsuarioId()));
    }

    // ---------- Datos para la vista ----------

    public String getMaximo() { return EvidenciaReglas.tamanoLegible(EvidenciaReglas.MAX_BYTES); }
    public int getMaximoPorEnvio() { return EvidenciaReglas.MAX_POR_ENVIO; }

    public List<Part> getArchivos() { return archivos; }
    public void setArchivos(List<Part> archivos) { this.archivos = archivos; }
}
