package sgm.activos.modelo;

public enum EstadoActivo {
    OPERATIVO("Operativo"),
    EN_REPARACION("En reparación"),
    FUERA_SERVICIO("Fuera de servicio"),
    BLOQUEADO("Bloqueado (calidad)");

    private final String etiqueta;

    EstadoActivo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
