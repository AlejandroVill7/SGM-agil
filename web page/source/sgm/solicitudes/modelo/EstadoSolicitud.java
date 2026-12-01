package sgm.solicitudes.modelo;

public enum EstadoSolicitud {
    PENDIENTE("Pendiente"),
    EN_PROCESO("En proceso"),
    ESPERA_PROVEEDOR("En espera de proveedor"),
    CONCLUIDO("Concluido"),
    CANCELADO("Cancelado");

    private final String etiqueta;

    EstadoSolicitud(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
