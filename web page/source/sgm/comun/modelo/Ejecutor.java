package sgm.comun.modelo;

public enum Ejecutor {
    INTERNO("Interno"),
    EXTERNO("Externo");

    private final String etiqueta;

    Ejecutor(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
