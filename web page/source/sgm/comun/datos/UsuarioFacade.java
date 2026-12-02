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

    public List<Usuario> listarOrdenados() {
        return em.createQuery("SELECT u FROM Usuario u ORDER BY u.nombre", Usuario.class).getResultList();
    }

    public boolean existeNumEmpleado(String numEmpleado) {
        return em.createQuery("SELECT COUNT(u) FROM Usuario u WHERE UPPER(u.numEmpleado) = :n", Long.class)
                .setParameter("n", numEmpleado.toUpperCase()).getSingleResult() > 0;
    }

    /** true si otro usuario (distinto de excluirId; null = ninguno) ya usa ese correo. */
    public boolean existeCorreo(String correo, Long excluirId) {
        return em.createQuery("SELECT COUNT(u) FROM Usuario u WHERE LOWER(u.correo) = :c AND u.id <> :id", Long.class)
                .setParameter("c", correo.toLowerCase())
                .setParameter("id", excluirId == null ? -1L : excluirId)
                .getSingleResult() > 0;
    }

    public List<Usuario> listarPorRol(Rol rol) {
        return em.createQuery("SELECT u FROM Usuario u WHERE u.rol = :r AND u.activo = TRUE ORDER BY u.nombre",
                Usuario.class).setParameter("r", rol).getResultList();
    }
}
