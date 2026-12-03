package sgm.calendario.negocio;

import java.io.Serializable;
import sgm.solicitudes.modelo.SolicitudMantenimiento;

/** Resultado de abrir una marca del calendario: su solicitud y si se acaba de crear. */
public class SolicitudDePrograma implements Serializable {

    private static final long serialVersionUID = 1L;

    private final SolicitudMantenimiento solicitud;
    private final boolean creada;

    public SolicitudDePrograma(SolicitudMantenimiento solicitud, boolean creada) {
        this.solicitud = solicitud;
        this.creada = creada;
    }

    public SolicitudMantenimiento getSolicitud() { return solicitud; }
    public boolean isCreada() { return creada; }
}
