package sgm.activos.modelo;

public enum TipoActivo {
    EQUIPO("Equipo"),
    INMUEBLE("Inmueble"),
    SISTEMA("Sistema");

    private final String etiqueta;

    TipoActivo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
