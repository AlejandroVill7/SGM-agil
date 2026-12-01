package sgm.comun.modelo;

public enum Rol {
    GERENCIA("Gerencia"),
    JEFE_DEPTO("Jefe de departamento"),
    ENCARGADO_MANT("Encargado de mantenimiento"),
    CALIDAD("Calidad"),
    TECNICO("Técnico");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
