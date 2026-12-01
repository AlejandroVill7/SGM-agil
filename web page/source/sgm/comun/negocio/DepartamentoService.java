package sgm.comun.negocio;

import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import sgm.comun.ReglaNegocioException;
import sgm.comun.datos.DepartamentoFacade;
import sgm.comun.datos.UsuarioFacade;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;
import sgm.comun.util.Texto;

/** Catálogo de departamentos. */
@Stateless
public class DepartamentoService {

    @EJB
    private DepartamentoFacade departamentoFacade;

    @EJB
    private UsuarioFacade usuarioFacade;

    @EJB
    private BitacoraService bitacora;

    public List<Departamento> listar() {
        return departamentoFacade.listarOrdenados();
    }

    public List<Departamento> listarActivos() {
        return departamentoFacade.listarActivos();
    }

    public Departamento obtener(Long id) {
        return departamentoFacade.find(id);
    }

    public Departamento crear(String clave, String nombre, Long usuarioId) {
        validarPermiso(usuarioId);
        if (Texto.vacio(clave) || Texto.vacio(nombre)) {
            throw new ReglaNegocioException("Clave y nombre del departamento son obligatorios.");
        }
        String c = clave.trim().toUpperCase();
        if (departamentoFacade.existeClave(c)) {
            throw new ReglaNegocioException("Ya existe un departamento con clave " + c + ".");
        }
        Departamento d = new Departamento();
        d.setClave(c);
        d.setNombre(nombre.trim());
        d.setActivo(true);
        departamentoFacade.createAndFlush(d);
        bitacora.registrar(usuarioId, "ALTA", BitacoraService.ENT_DEPARTAMENTO, d.getId(), "Alta de " + d);
        return d;
    }

    /** Cambia el nombre del departamento. La clave no cambia porque identifica al departamento en listas y folios. */
    public Departamento editar(Long id, String nombre, Long usuarioId) {
        validarPermiso(usuarioId);
        Departamento d = departamentoFacade.find(id);
        if (d == null) {
            throw new ReglaNegocioException("El departamento no existe.");
        }
        if (Texto.vacio(nombre)) {
            throw new ReglaNegocioException("El nombre del departamento es obligatorio.");
        }
        String antes = d.getNombre();
        d.setNombre(nombre.trim());
        bitacora.registrar(usuarioId, "EDICION", BitacoraService.ENT_DEPARTAMENTO, id,
                d.getClave() + ": nombre «" + antes + "» → «" + d.getNombre() + "»");
        return d;
    }

    public void cambiarActivo(Long id, boolean activo, Long usuarioId) {
        validarPermiso(usuarioId);
        Departamento d = departamentoFacade.find(id);
        if (d == null) {
            throw new ReglaNegocioException("El departamento no existe.");
        }
        d.setActivo(activo);
        bitacora.registrar(usuarioId, activo ? "ACTIVAR" : "DESACTIVAR", BitacoraService.ENT_DEPARTAMENTO, id,
                (activo ? "Se activó " : "Se desactivó ") + d);
    }

    private void validarPermiso(Long usuarioId) {
        Usuario u = UsuarioVigente.requerir(usuarioFacade, usuarioId);
        if (u.getRol() != Rol.GERENCIA && u.getRol() != Rol.ENCARGADO_MANT) {
            throw new ReglaNegocioException("Solo Gerencia o el Encargado de mantenimiento administran el catálogo.");
        }
    }
}
