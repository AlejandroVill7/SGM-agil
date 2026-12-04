package sgm.auditoria.controlador;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;
import sgm.comun.modelo.Bitacora;
import sgm.comun.negocio.BitacoraService;
import sgm.comun.util.FacesUtil;
import sgm.seguridad.filtro.AuthFilter;

/** Consulta de la bitácora de auditoría (solo Gerencia y Calidad; lo restringe AuthFilter). */
@Named
@ViewScoped
public class BitacoraBean implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final int MAXIMO = 300;

    @EJB
    private BitacoraService bitacoraService;

    private String entidad;
    private String texto;
    private List<Bitacora> registros;

    public void buscar() {
        try {
            registros = bitacoraService.listar(entidad, texto, MAXIMO);
        } catch (RuntimeException e) {
            FacesUtil.error(e);
            registros = List.of();
        }
    }

    public void limpiar() {
        entidad = null;
        texto = null;
        buscar();
    }

    public List<Bitacora> getRegistros() {
        if (registros == null) {
            buscar();
        }
        return registros;
    }

    public List<String> getEntidades() { return bitacoraService.entidades(); }
    public int getMaximo() { return MAXIMO; }
    public String getEntidad() { return entidad; }
    public void setEntidad(String entidad) { this.entidad = entidad; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
}
