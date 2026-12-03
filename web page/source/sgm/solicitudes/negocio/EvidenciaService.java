package sgm.solicitudes.negocio;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.negocio.UsuarioVigente;
import sgm.solicitudes.datos.EvidenciaFacade;
import sgm.solicitudes.datos.SolicitudFacade;
import sgm.solicitudes.modelo.EvidenciaMantenimiento;
import sgm.solicitudes.modelo.SolicitudMantenimiento;
import sgm.solicitudes.modelo.TipoEvidencia;

/**
 * Evidencias fotográficas de las solicitudes: subir, listar y quitar.
 * El archivo se guarda en {@link AlmacenEvidencias} y el registro en la tabla evidencias_mantenimiento.
 */
@Stateless
public class EvidenciaService {

    @EJB
    private EvidenciaFacade evidenciaFacade;

    @EJB
    private SolicitudFacade solicitudFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private BitacoraService bitacora;

    /** Un archivo recibido del formulario: su nombre original y su contenido. */
    public record ArchivoSubido(String nombre, byte[] datos) {
    }

    public List<EvidenciaMantenimiento> deSolicitud(Long solicitudId) {
        return evidenciaFacade.deSolicitud(solicitudId);
    }

    public EvidenciaMantenimiento obtener(Long id) {
        return evidenciaFacade.find(id);
    }

    /**
     * Agrega fotos a una solicitud. Se validan todas antes de guardar ninguna: si una falla, no se guarda nada.
     *
     * @return cuántas fotos se guardaron
     */
    public int subirFotos(Long solicitudId, List<ArchivoSubido> archivos, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        SolicitudMantenimiento s = solicitudFacade.find(solicitudId);
        if (s == null) {
            throw new ReglaNegocioException("La solicitud no existe o ya fue eliminada.");
        }
        boolean esSolicitante = u.equals(s.getSolicitante());
        boolean esTecnico = u.equals(s.getTecnico());
        if (!EvidenciaReglas.puedeSubir(u.getRol(), esSolicitante, esTecnico, s.getEstado())) {
            throw new ReglaNegocioException("No puedes agregar fotos a esta solicitud.");
        }
        if (archivos == null || archivos.isEmpty()) {
            throw new ReglaNegocioException("Elige al menos una foto.");
        }
        if (archivos.size() > EvidenciaReglas.MAX_POR_ENVIO) {
            throw new ReglaNegocioException("Puedes subir hasta " + EvidenciaReglas.MAX_POR_ENVIO + " fotos a la vez.");
        }

        // 1. Validar todas
        List<String> formatos = new ArrayList<>();
        for (ArchivoSubido a : archivos) {
            formatos.add(EvidenciaReglas.validarFoto(a.nombre(), a.datos()));
        }

        // 2. Guardar archivo + registro de cada una (si algo falla, se borran los archivos ya escritos)
        List<String> escritos = new ArrayList<>();
        try {
            for (int i = 0; i < archivos.size(); i++) {
                byte[] datos = archivos.get(i).datos();
                String ruta = s.getFechaSolicitud().getYear() + "/" + s.getFolioCorto() + "/"
                        + UUID.randomUUID() + "." + formatos.get(i);
                AlmacenEvidencias.guardar(ruta, datos);
                escritos.add(ruta);

                EvidenciaMantenimiento e = new EvidenciaMantenimiento();
                e.setSolicitud(s);
                e.setTipo(TipoEvidencia.FOTO);
                e.setRutaArchivo(ruta);
                e.setSha256(sha256(datos));
                e.setTamanoBytes(datos.length);
                e.setSubidoPor(u);
                e.setFecha(LocalDateTime.now());
                evidenciaFacade.createAndFlush(e);
            }
        } catch (RuntimeException ex) {
            escritos.forEach(AlmacenEvidencias::borrar);
            throw ex;
        }
        bitacora.registrar(usuarioId, "SUBIR_EVIDENCIA", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolioCorto() + ": " + archivos.size() + " foto(s) agregada(s)");
        return archivos.size();
    }

    /** Quita una evidencia (registro y archivo). Solo quien la subió, Gerencia o el Encargado. */
    public void quitar(Long evidenciaId, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        EvidenciaMantenimiento e = evidenciaFacade.find(evidenciaId);
        if (e == null) {
            throw new ReglaNegocioException("La foto ya no existe.");
        }
        if (!EvidenciaReglas.puedeQuitar(u.getRol(), u.equals(e.getSubidoPor()))) {
            throw new ReglaNegocioException("Solo quien subió la foto, Gerencia o el Encargado pueden quitarla.");
        }
        SolicitudMantenimiento s = e.getSolicitud();
        String ruta = e.getRutaArchivo();
        evidenciaFacade.remove(e);
        bitacora.registrar(usuarioId, "QUITAR_EVIDENCIA", BitacoraService.ENT_SOLICITUD, s.getId(),
                s.getFolioCorto() + ": se quitó una " + e.getTipo().getEtiqueta().toLowerCase()
                + " subida por " + e.getSubidoPor().getNombre());
        AlmacenEvidencias.borrar(ruta);
    }

    private static String sha256(byte[] datos) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(datos));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
