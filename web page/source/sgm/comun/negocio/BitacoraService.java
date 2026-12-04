package sgm.comun.negocio;

import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.comun.datos.BitacoraFacade;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Bitacora;
import sgm.comun.modelo.Usuario;

/** Escritura y consulta de la bitácora de auditoría inmutable. */
@Stateless
public class BitacoraService {

    public static final String ENT_SESION = "sesion";
    public static final String ENT_DEPARTAMENTO = "departamentos";
    public static final String ENT_USUARIO = "usuarios";
    public static final String ENT_ACTIVO = "activos";
    public static final String ENT_PROGRAMA = "programa_anual";
    public static final String ENT_SOLICITUD = "solicitudes_mantenimiento";

    @EJB
    private BitacoraFacade bitacoraFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    /** Escribe un registro dentro de la transacción del llamador. */
    public void registrar(Long usuarioId, String accion, String entidad, Long entidadId, String detalle) {
        Usuario u = usuarioFacade.find(usuarioId);
        String d = detalle != null && detalle.length() > 2000 ? detalle.substring(0, 2000) : detalle;
        bitacoraFacade.create(new Bitacora(u, accion, entidad, entidadId, d));
    }

    public List<Bitacora> listar(String entidad, String texto, int inicio, int cantidad) {
        return bitacoraFacade.buscar(entidad, texto, inicio, cantidad);
    }

    public long contar(String entidad, String texto) {
        return bitacoraFacade.contar(entidad, texto);
    }

    public List<Bitacora> listarPorEntidad(String entidad, Long entidadId) {
        return bitacoraFacade.porEntidad(entidad, entidadId);
    }

    public List<String> entidades() {
        return bitacoraFacade.entidades();
    }
}
