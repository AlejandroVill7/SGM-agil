package sgm.calendario.modelo;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import sgm.activos.modelo.Activo;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Usuario;
import sgm.solicitudes.modelo.SolicitudMantenimiento;

/** Entrada del calendario anual compartido de mantenimiento preventivo y calibración. */
@Entity
@Table(name = "programa_anual",
        uniqueConstraints = @UniqueConstraint(columnNames = {"activo_id", "anio", "tipo"}))
public class ProgramaAnual implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "activo_id", nullable = false)
    private Activo activo;

    @Column(name = "anio", nullable = false)
    private int anio;

    @Column(name = "mes", nullable = false)
    private int mes;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 15)
    private TipoPrograma tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "ejecutor", nullable = false, length = 10)
    private Ejecutor ejecutor;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 15)
    private EstadoPrograma estado = EstadoPrograma.PROGRAMADO;

    @Column(name = "mes_real")
    private Integer mesReal;

    @Column(name = "justificacion_desfase", length = 500)
    private String justificacionDesfase;

    @ManyToOne
    @JoinColumn(name = "registrado_por", nullable = false)
    private Usuario registradoPor;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    /** Solicitud de mantenimiento ligada: se crea la primera vez que se abre la marca desde el calendario. */
    @OneToOne
    @JoinColumn(name = "solicitud_id", unique = true)
    private SolicitudMantenimiento solicitud;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Activo getActivo() { return activo; }
    public void setActivo(Activo activo) { this.activo = activo; }
    public int getAnio() { return anio; }
    public void setAnio(int anio) { this.anio = anio; }
    public int getMes() { return mes; }
    public void setMes(int mes) { this.mes = mes; }
    public TipoPrograma getTipo() { return tipo; }
    public void setTipo(TipoPrograma tipo) { this.tipo = tipo; }
    public Ejecutor getEjecutor() { return ejecutor; }
    public void setEjecutor(Ejecutor ejecutor) { this.ejecutor = ejecutor; }
    public EstadoPrograma getEstado() { return estado; }
    public void setEstado(EstadoPrograma estado) { this.estado = estado; }
    public Integer getMesReal() { return mesReal; }
    public void setMesReal(Integer mesReal) { this.mesReal = mesReal; }
    public String getJustificacionDesfase() { return justificacionDesfase; }
    public void setJustificacionDesfase(String justificacionDesfase) { this.justificacionDesfase = justificacionDesfase; }
    public Usuario getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(Usuario registradoPor) { this.registradoPor = registradoPor; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public SolicitudMantenimiento getSolicitud() { return solicitud; }
    public void setSolicitud(SolicitudMantenimiento solicitud) { this.solicitud = solicitud; }

    /** Indica si se realizó en un mes distinto al programado. */
    public boolean isConDesfase() { return mesReal != null && mesReal != mes; }

    @Override
    public boolean equals(Object o) {
        return o instanceof ProgramaAnual && id != null && id.equals(((ProgramaAnual) o).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }
}
