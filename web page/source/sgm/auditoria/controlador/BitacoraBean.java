package sgm.auditoria.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;
import sgm.comun.modelo.Bitacora;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.util.FacesUtil;

/**
 * Consulta de la bitácora de auditoría (solo Gerencia y Calidad; lo restringe AuthFilter).
 * Se pagina en la base de datos: solo se trae la página que se ve.
 */
@Named
@ViewScoped
public class BitacoraBean implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final int POR_PAGINA = 25;

    @EJB
    private BitacoraService bitacoraService;

    private String entidad;
    private String texto;
    private int pagina = 1;          // empieza en 1
    private long total;              // registros que coinciden con el filtro
    private List<Bitacora> registros;

    /** Al cambiar un filtro se vuelve a la primera página. */
    public void buscar() {
        pagina = 1;
        cargar();
    }

    public void limpiar() {
        entidad = null;
        texto = null;
        buscar();
    }

    public void anterior() {
        if (pagina > 1) {
            pagina--;
            cargar();
        }
    }

    public void siguiente() {
        if (pagina < getTotalPaginas()) {
            pagina++;
            cargar();
        }
    }

    private void cargar() {
        try {
            total = bitacoraService.contar(entidad, texto);
            registros = bitacoraService.listar(entidad, texto, (pagina - 1) * POR_PAGINA, POR_PAGINA);
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            total = 0;
            registros = List.of();
        }
    }

    public List<Bitacora> getRegistros() {
        if (registros == null) {
            cargar();
        }
        return registros;
    }

    /** Al menos 1 página, aunque no haya registros. */
    public int getTotalPaginas() {
        return (int) Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA);
    }

    /** Número del primer registro de la página (0 si no hay ninguno). */
    public long getDesde() { return total == 0 ? 0 : (long) (pagina - 1) * POR_PAGINA + 1; }
    public long getHasta() { return Math.min((long) pagina * POR_PAGINA, total); }
    public long getTotal() { return total; }
    public int getPagina() { return pagina; }
    public boolean isHayAnterior() { return pagina > 1; }
    public boolean isHaySiguiente() { return pagina < getTotalPaginas(); }

    public List<String> getEntidades() { return bitacoraService.entidades(); }
    public String getEntidad() { return entidad; }
    public void setEntidad(String entidad) { this.entidad = entidad; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
}
