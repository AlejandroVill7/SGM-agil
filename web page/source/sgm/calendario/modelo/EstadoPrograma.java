package sgm.calendario.modelo;

public enum EstadoPrograma {
    PROGRAMADO("Programado"),
    REALIZADO("Realizado"),
    REPROGRAMADO("Reprogramado");

    private final String etiqueta;

    EstadoPrograma(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
