package sgm.calendario.modelo;

public enum TipoPrograma {
    PREVENTIVO("Preventivo"),
    CALIBRACION("Calibración");

    private final String etiqueta;

    TipoPrograma(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
