package sgm.comun.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import sgm.comun.modelo.Departamento;

@Stateless
public class DepartamentoFacade extends AbstractFacade<Departamento> {

    public DepartamentoFacade() {
        super(Departamento.class);
    }

    public List<Departamento> listarOrdenados() {
        return em.createQuery("SELECT d FROM Departamento d ORDER BY d.nombre", Departamento.class).getResultList();
    }

    public List<Departamento> listarActivos() {
        return em.createQuery("SELECT d FROM Departamento d WHERE d.activo = TRUE ORDER BY d.nombre",
                Departamento.class).getResultList();
    }

    public boolean existeClave(String clave) {
        return em.createQuery("SELECT COUNT(d) FROM Departamento d WHERE UPPER(d.clave) = :c", Long.class)
                .setParameter("c", clave.toUpperCase()).getSingleResult() > 0;
    }
}
