package sgm.comun.datos;

import java.util.List;
import jakarta.ejb.Stateless;
import sgm.comun.modelo.Bitacora;

/** Acceso a la bitácora. No ofrece modificación: la tabla es inmutable (trigger en BD). */
@Stateless
public class BitacoraFacade extends AbstractFacade<Bitacora> {

    public BitacoraFacade() {
        super(Bitacora.class);
    }

    @Override
    public Bitacora edit(Bitacora entity) {
        throw new UnsupportedOperationException("La bitácora es inmutable");
    }

    @Override
    public void remove(Bitacora entity) {
        throw new UnsupportedOperationException("La bitácora es inmutable");
    }

    /** Una página de registros que coinciden con el filtro, del más reciente al más antiguo. */
    public List<Bitacora> buscar(String entidad, String texto, int inicio, int cantidad) {
        return filtrar("SELECT b", entidad, texto)
                .crear(em, "ORDER BY b.fecha DESC, b.id DESC", Bitacora.class)
                .setFirstResult(inicio)
                .setMaxResults(cantidad)
                .getResultList();
    }

    /** Cuántos registros coinciden con el filtro (para saber cuántas páginas hay). */
    public long contar(String entidad, String texto) {
        return filtrar("SELECT COUNT(b)", entidad, texto).crear(em, "", Long.class).getSingleResult();
    }

    /** Los mismos filtros para buscar y contar, así la paginación siempre cuadra. */
    private static ConsultaConFiltros filtrar(String select, String entidad, String texto) {
        return new ConsultaConFiltros(select + " FROM Bitacora b LEFT JOIN b.usuario u")
                .si("b.entidad = :entidad", "entidad", entidad == null || entidad.isBlank() ? null : entidad)
                .texto("(LOWER(b.accion) LIKE :t OR LOWER(b.detalle) LIKE :t OR LOWER(u.nombre) LIKE :t)", "t", texto);
    }

    public List<Bitacora> porEntidad(String entidad, Long entidadId) {
        return em.createQuery("SELECT b FROM Bitacora b WHERE b.entidad = :e AND b.entidadId = :id "
                        + "ORDER BY b.fecha DESC, b.id DESC", Bitacora.class)
                .setParameter("e", entidad)
                .setParameter("id", entidadId)
                .getResultList();
    }

    public List<String> entidades() {
        return em.createQuery("SELECT DISTINCT b.entidad FROM Bitacora b ORDER BY b.entidad", String.class)
                .getResultList();
    }
}
