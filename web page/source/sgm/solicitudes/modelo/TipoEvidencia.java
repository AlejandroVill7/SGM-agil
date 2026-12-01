package sgm.solicitudes.modelo;

public enum TipoEvidencia {
    REPORTE_FIRMADO("Reporte firmado"),
    INFORME_EXTERNO("Informe externo"),
    CERTIFICADO_CALIBRACION("Certificado de calibración"),
    FOTO("Fotografía");

    private final String etiqueta;

    TipoEvidencia(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClave() {
        return name();
    }
}
