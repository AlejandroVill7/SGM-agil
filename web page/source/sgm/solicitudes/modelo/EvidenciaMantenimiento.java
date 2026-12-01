package sgm.solicitudes.modelo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import sgm.comun.modelo.Usuario;

/** Evidencia (archivo) asociada a una solicitud. En C4 solo existe la tabla y la entidad. */
@Entity
@Table(name = "evidencias_mantenimiento")
public class EvidenciaMantenimiento implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "solicitud_id", nullable = false)
    private SolicitudMantenimiento solicitud;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private TipoEvidencia tipo;

    @Column(name = "ruta_archivo", nullable = false, length = 400)
    private String rutaArchivo;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Column(name = "tamano_bytes", nullable = false)
    private long tamanoBytes;

    @ManyToOne
    @JoinColumn(name = "subido_por", nullable = false)
    private Usuario subidoPor;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public SolicitudMantenimiento getSolicitud() { return solicitud; }
    public void setSolicitud(SolicitudMantenimiento solicitud) { this.solicitud = solicitud; }
    public TipoEvidencia getTipo() { return tipo; }
    public void setTipo(TipoEvidencia tipo) { this.tipo = tipo; }
    public String getRutaArchivo() { return rutaArchivo; }
    public void setRutaArchivo(String rutaArchivo) { this.rutaArchivo = rutaArchivo; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public long getTamanoBytes() { return tamanoBytes; }
    public void setTamanoBytes(long tamanoBytes) { this.tamanoBytes = tamanoBytes; }
    public Usuario getSubidoPor() { return subidoPor; }
    public void setSubidoPor(Usuario subidoPor) { this.subidoPor = subidoPor; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    @Override
    public boolean equals(Object o) {
        return o instanceof EvidenciaMantenimiento && id != null && id.equals(((EvidenciaMantenimiento) o).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }
}
