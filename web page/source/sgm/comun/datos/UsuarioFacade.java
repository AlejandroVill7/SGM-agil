package sgm.comun.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import sgm.comun.modelo.Rol;
import sgm.comun.modelo.Usuario;

@Stateless
public class UsuarioFacade extends AbstractFacade<Usuario> {

    @PersistenceContext(unitName = "sigmaPU")
    private EntityManager em;

    public UsuarioFacade() {
        super(Usuario.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    /** Busca por número de empleado o por correo (sin distinguir mayúsculas). */
    public Usuario buscarPorIdentificador(String identificador) {
        List<Usuario> r = em.createQuery("SELECT u FROM Usuario u WHERE u.numEmpleado = :i OR LOWER(u.correo) = :c",
                Usuario.class).setParameter("i", identificador).setParameter("c", identificador.toLowerCase())
                .getResultList();
        return r.isEmpty() ? null : r.get(0);
    }

    public List<Usuario> listarPorRol(Rol rol) {
        return em.createQuery("SELECT u FROM Usuario u WHERE u.rol = :r AND u.activo = TRUE ORDER BY u.nombre",
                Usuario.class).setParameter("r", rol).getResultList();
    }
}
