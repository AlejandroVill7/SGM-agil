package sgm.calendario.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import sgm.calendario.modelo.ProgramaAnual;
import sgm.calendario.modelo.TipoPrograma;
import sgm.comun.datos.AbstractFacade;
import sgm.comun.datos.ConsultaConFiltros;
import sgm.comun.modelo.Ejecutor;

@Stateless
public class ProgramaAnualFacade extends AbstractFacade<ProgramaAnual> {

    public ProgramaAnualFacade() {
        super(ProgramaAnual.class);
    }

    /** Marcas de un año; departamento y tipo son filtros opcionales. */
    public List<ProgramaAnual> delAnio(int anio, Long departamentoId, TipoPrograma tipo) {
        return new ConsultaConFiltros("SELECT p FROM ProgramaAnual p")
                .si("p.anio = :anio", "anio", anio)
                .si("p.activo.departamento.id = :dep", "dep", departamentoId)
                .si("p.tipo = :tipo", "tipo", tipo)
                .crear(em, "ORDER BY p.activo.departamento.nombre, p.activo.codigoInterno, p.mes", ProgramaAnual.class)
                .getResultList();
    }

    /** La marca de un activo para un año y tipo, o null (hay a lo más una). */
    public ProgramaAnual buscar(Long activoId, int anio, TipoPrograma tipo) {
        return primero(em.createQuery("SELECT p FROM ProgramaAnual p WHERE p.activo.id = :a "
                        + "AND p.anio = :anio AND p.tipo = :t", ProgramaAnual.class)
                .setParameter("a", activoId)
                .setParameter("anio", anio)
                .setParameter("t", tipo)
                .getResultList());
    }

    /** Preventivos internos ya programados en el mes, sin contar el registro excluido. */
    public long cargaPreventivaInterna(int anio, int mes, Long excluirId) {
        return em.createQuery("SELECT COUNT(p) FROM ProgramaAnual p WHERE p.anio = :anio AND p.mes = :mes "
                        + "AND p.tipo = :t AND p.ejecutor = :e AND p.id <> :id", Long.class)
                .setParameter("anio", anio)
                .setParameter("mes", mes)
                .setParameter("t", TipoPrograma.PREVENTIVO)
                .setParameter("e", Ejecutor.INTERNO)
                .setParameter("id", idExcluido(excluirId))
                .getSingleResult();
    }

    public List<Integer> anios() {
        return em.createQuery("SELECT DISTINCT p.anio FROM ProgramaAnual p ORDER BY p.anio", Integer.class)
                .getResultList();
    }

    /** Marca ligada a la solicitud, o null. */
    public ProgramaAnual porSolicitud(Long solicitudId) {
        return primero(em.createQuery("SELECT p FROM ProgramaAnual p WHERE p.solicitud.id = :id", ProgramaAnual.class)
                .setParameter("id", solicitudId)
                .getResultList());
    }

    /** Quita el enlace de la marca con la solicitud (antes de eliminar la solicitud) y lo escribe ya en la BD. */
    public void desligar(Long solicitudId) {
        ProgramaAnual p = porSolicitud(solicitudId);
        if (p != null) {
            p.setSolicitud(null);
            em.flush();
        }
    }
}
