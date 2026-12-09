package sgm.activos.negocio;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.activos.datos.ActivoFacade;
import sgm.activos.modelo.Activo;
import sgm.activos.modelo.EstadoActivo;
import sgm.activos.modelo.TipoActivo;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.DepartamentoFacade;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Usuario;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.negocio.UsuarioVigente;
import sgm.comun.util.Texto;

/** Alta progresiva y edición de activos. */
@Stateless
public class ActivoService {

    @EJB
    private ActivoFacade activoFacade;

    @EJB
    private DepartamentoFacade departamentoFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private BitacoraService bitacora;

    public List<Activo> buscar(String texto, TipoActivo tipo, Long departamentoId) {
        return activoFacade.buscar(texto, tipo, departamentoId);
    }

    public List<Activo> listar() {
        return activoFacade.buscar(null, null, null);
    }

    public Activo obtener(Long id) {
        return activoFacade.find(id);
    }

    /** Crea (id null) o actualiza un activo: valida, copia los datos del formulario y lo anota en la bitácora. */
    public Activo guardar(Activo datos, Long departamentoId, Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        Departamento dep = departamentoFacade.find(departamentoId);
        if (dep == null) {
            throw new ReglaNegocioException("Selecciona el departamento responsable del activo.");
        }
        Activo original = datos.getId() == null ? null : activoFacade.find(datos.getId());
        if (datos.getId() != null && original == null) {
            throw new ReglaNegocioException("El activo ya no existe.");
        }
        verificarPermiso(u, dep, original);
        String codigo = validarDatos(datos);
        EstadoActivo estado = datos.getEstado() == null ? EstadoActivo.OPERATIVO : datos.getEstado();
        ActivoReglas.validarEstadoManual(original == null ? null : original.getEstado(), estado);

        Activo a = original == null ? new Activo() : original;
        a.setCodigoInterno(codigo);
        a.setNumeroInventario(Texto.limpio(datos.getNumeroInventario()));
        a.setNumeroSerie(Texto.limpio(datos.getNumeroSerie()));
        a.setNombre(datos.getNombre().trim());
        a.setTipo(datos.getTipo());
        a.setDepartamento(dep);
        a.setUbicacion(Texto.limpio(datos.getUbicacion()));
        a.setMarca(Texto.limpio(datos.getMarca()));
        a.setModelo(Texto.limpio(datos.getModelo()));
        a.setAnioAdquisicion(datos.getAnioAdquisicion());
        a.setImpactaCalidad(datos.isImpactaCalidad());
        a.setGarantiaVigente(datos.isGarantiaVigente());
        a.setFechaFinGarantia(datos.getFechaFinGarantia());
        a.setPolizaActiva(datos.isPolizaActiva());
        a.setEstado(estado);

        if (original == null) {
            a.setFechaAlta(LocalDateTime.now());
            activoFacade.createAndFlush(a);
            bitacora.registrar(usuarioId, "ALTA", BitacoraService.ENT_ACTIVO, a.getId(), "Alta de activo " + a.getEtiqueta());
        } else {
            bitacora.registrar(usuarioId, "EDICION", BitacoraService.ENT_ACTIVO, a.getId(),
                    "Edición de activo " + a.getEtiqueta() + " (estado " + a.getEstado() + ")");
        }
        return a;
    }

    /** El usuario debe poder editar el departamento nuevo y, si es edición, también el que tenía el activo. */
    private static void verificarPermiso(Usuario u, Departamento nuevo, Activo original) {
        boolean puedeNuevo = ActivoReglas.puedeEditar(u.getRol(), u.getDepartamentoId(), nuevo.getId());
        boolean puedeOriginal = original == null
                || ActivoReglas.puedeEditar(u.getRol(), u.getDepartamentoId(), original.getDepartamentoId());
        if (!puedeNuevo || !puedeOriginal) {
            throw new ReglaNegocioException("No tienes permiso para registrar o editar activos de ese departamento.");
        }
    }

    /** Campos obligatorios, código único, año y garantía. Devuelve el código interno limpio y en mayúsculas. */
    private String validarDatos(Activo datos) {
        String codigo = Texto.limpio(datos.getCodigoInterno());
        if (codigo == null) {
            throw new ReglaNegocioException("El código interno es obligatorio.");
        }
        codigo = codigo.toUpperCase();
        if (Texto.vacio(datos.getNombre())) {
            throw new ReglaNegocioException("El nombre del activo es obligatorio.");
        }
        if (activoFacade.existeCodigo(codigo, datos.getId())) {
            throw new ReglaNegocioException("Ya existe un activo con el código interno " + codigo + ".");
        }
        Integer anio = datos.getAnioAdquisicion();
        if (anio != null && (anio < 1950 || anio > Year.now().getValue())) {
            throw new ReglaNegocioException("El año de adquisición debe estar entre 1950 y el año actual.");
        }
        if (datos.isGarantiaVigente() && datos.getFechaFinGarantia() == null) {
            throw new ReglaNegocioException("Indica la fecha de fin de la garantía vigente.");
        }
        return codigo;
    }
}
