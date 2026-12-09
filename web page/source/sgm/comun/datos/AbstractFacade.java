package sgm.comun.datos;

import java.util.List;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaQuery;

/**
 * Capa de datos: CRUD básico sobre una entidad (patrón facade de NetBeans).
 * Cada subclase es un EJB @Stateless que solo agrega sus consultas propias;
 * el EntityManager de la unidad sigmaPU se inyecta aquí una sola vez.
 */
public abstract class AbstractFacade<T> {

    @PersistenceContext(unitName = "sigmaPU")
    protected EntityManager em;

    private final Class<T> entityClass;

    protected AbstractFacade(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    public void create(T entity) {
        em.persist(entity);
    }

    /** Inserta y sincroniza para que el id generado quede disponible. */
    public T createAndFlush(T entity) {
        em.persist(entity);
        em.flush();
        return entity;
    }

    public T edit(T entity) {
        return em.merge(entity);
    }

    public void remove(T entity) {
        em.remove(em.merge(entity));
    }

    public T find(Object id) {
        return id == null ? null : em.find(entityClass, id);
    }

    public List<T> findAll() {
        CriteriaQuery<T> cq = em.getCriteriaBuilder().createQuery(entityClass);
        cq.select(cq.from(entityClass));
        return em.createQuery(cq).getResultList();
    }

    public long count() {
        CriteriaQuery<Long> cq = em.getCriteriaBuilder().createQuery(Long.class);
        cq.select(em.getCriteriaBuilder().count(cq.from(entityClass)));
        return em.createQuery(cq).getSingleResult();
    }

    /** El primer resultado de una consulta, o null si no hubo ninguno. */
    protected static <E> E primero(List<E> resultados) {
        return resultados.isEmpty() ? null : resultados.get(0);
    }

    /**
     * Id para la condición "a.id &lt;&gt; :id" cuando no hay nada que excluir: -1 (ningún registro lo tiene),
     * porque PostgreSQL no acepta un parámetro null sin tipo.
     */
    protected static long idExcluido(Long id) {
        return id == null ? -1L : id;
    }
}
