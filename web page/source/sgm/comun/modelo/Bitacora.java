package sgm.comun.modelo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Registro de auditoría. Es inmutable: la base de datos rechaza UPDATE y DELETE
 * mediante un trigger, y la entidad no expone modificaciones después del alta.
 */
@Entity
@Table(name = "bitacora_auditoria")
public class Bitacora implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false, updatable = false)
    private LocalDateTime fecha;

    @ManyToOne
    @JoinColumn(name = "usuario_id", updatable = false)
    private Usuario usuario;

    @Column(name = "accion", nullable = false, length = 40, updatable = false)
    private String accion;

    @Column(name = "entidad", nullable = false, length = 40, updatable = false)
    private String entidad;

    @Column(name = "entidad_id", updatable = false)
    private Long entidadId;

    @Column(name = "detalle", length = 2000, updatable = false)
    private String detalle;

    protected Bitacora() {
    }

    public Bitacora(Usuario usuario, String accion, String entidad, Long entidadId, String detalle) {
        this.fecha = LocalDateTime.now();
        this.usuario = usuario;
        this.accion = accion;
        this.entidad = entidad;
        this.entidadId = entidadId;
        this.detalle = detalle;
    }

    public Long getId() { return id; }
    public LocalDateTime getFecha() { return fecha; }
    public Usuario getUsuario() { return usuario; }
    public String getAccion() { return accion; }
    public String getEntidad() { return entidad; }
    public Long getEntidadId() { return entidadId; }
    public String getDetalle() { return detalle; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Bitacora && id != null && id.equals(((Bitacora) o).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }
}
