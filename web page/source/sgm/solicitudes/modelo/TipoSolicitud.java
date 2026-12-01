package sgm.solicitudes.modelo;

public enum TipoSolicitud {
    PREVENTIVO("Preventivo"),
    CORRECTIVO("Correctivo");

    private final String etiqueta;

    TipoSolicitud(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
