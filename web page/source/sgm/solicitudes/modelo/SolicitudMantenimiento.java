package sgm.solicitudes.modelo;

import java.io.Serializable;
import java.time.LocalDate;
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
import sgm.activos.modelo.Activo;
import sgm.comun.modelo.Departamento;
import sgm.comun.modelo.Ejecutor;
import sgm.comun.modelo.Usuario;

/**
 * Solicitud de mantenimiento (preventivo o correctivo).
 * El folio es un UUID; en pantalla se muestra su forma corta (8 caracteres, ver {@link #getFolioCorto()}).
 */
@Entity
@Table(name = "solicitudes_mantenimiento")
public class SolicitudMantenimiento implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "folio", nullable = false, unique = true, length = 36)
    private String folio;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 15)
    private TipoSolicitud tipo;

    @ManyToOne
    @JoinColumn(name = "activo_id", nullable = false)
    private Activo activo;

    @ManyToOne
    @JoinColumn(name = "departamento_id", nullable = false)
    private Departamento departamento;

    @ManyToOne
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @Column(name = "descripcion", nullable = false, length = 2000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad", nullable = false, length = 10)
    private Prioridad prioridad = Prioridad.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "ejecutor", nullable = false, length = 10)
    private Ejecutor ejecutor = Ejecutor.INTERNO;

    @ManyToOne
    @JoinColumn(name = "tecnico_id")
    private Usuario tecnico;

    @ManyToOne
    @JoinColumn(name = "autorizada_por")
    private Usuario autorizadaPor;

    @Column(name = "excepcion_garantia", nullable = false)
    private boolean excepcionGarantia;

    @Column(name = "motivo_excepcion", length = 500)
    private String motivoExcepcion;

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "fecha_inicio")
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @Column(name = "trabajo_realizado", length = 2000)
    private String trabajoRealizado;

    /** Día en que está programado el trabajo (opcional). Si la solicitud viene del calendario, cae en el mes de su marca. */
    @Column(name = "fecha_programada")
    private LocalDate fechaProgramada;

    @ManyToOne
    @JoinColumn(name = "calidad_validada_por")
    private Usuario calidadValidadaPor;

    @Column(name = "calidad_fecha")
    private LocalDateTime calidadFecha;

    @Column(name = "calidad_firma", length = 64)
    private String calidadFirma;

    @Column(name = "calidad_observaciones", length = 500)
    private String calidadObservaciones;

    /** PNG de la firma dibujada (BYTEA). Es null en las validaciones anteriores a la firma manuscrita. */
    @Column(name = "calidad_firma_imagen")
    private byte[] calidadFirmaImagen;

    public Usuario getCalidadValidadaPor() { return calidadValidadaPor; }
    public void setCalidadValidadaPor(Usuario usuario) { this.calidadValidadaPor = usuario; }
    public LocalDateTime getCalidadFecha() { return calidadFecha; }
    public void setCalidadFecha(LocalDateTime fecha) { this.calidadFecha = fecha; }
    public String getCalidadFirma() { return calidadFirma; }
    public void setCalidadFirma(String firma) { this.calidadFirma = firma; }
    public String getCalidadObservaciones() { return calidadObservaciones; }
    public void setCalidadObservaciones(String observaciones) { this.calidadObservaciones = observaciones; }
    public byte[] getCalidadFirmaImagen() { return calidadFirmaImagen; }
    public void setCalidadFirmaImagen(byte[] imagen) { this.calidadFirmaImagen = imagen; }
    public boolean isValidadaCalidad() {
        return calidadValidadaPor != null && calidadFecha != null && calidadFirma != null;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFolio() { return folio; }
    public void setFolio(String folio) { this.folio = folio; }
    public TipoSolicitud getTipo() { return tipo; }
    public void setTipo(TipoSolicitud tipo) { this.tipo = tipo; }
    public Activo getActivo() { return activo; }
    public void setActivo(Activo activo) { this.activo = activo; }
    public Departamento getDepartamento() { return departamento; }
    public void setDepartamento(Departamento departamento) { this.departamento = departamento; }
    public Usuario getSolicitante() { return solicitante; }
    public void setSolicitante(Usuario solicitante) { this.solicitante = solicitante; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }
    public Ejecutor getEjecutor() { return ejecutor; }
    public void setEjecutor(Ejecutor ejecutor) { this.ejecutor = ejecutor; }
    public Usuario getTecnico() { return tecnico; }
    /** Id del técnico asignado, o null si aún no tiene. */
    public Long getTecnicoId() { return tecnico == null ? null : tecnico.getId(); }
    public void setTecnico(Usuario tecnico) { this.tecnico = tecnico; }
    public Usuario getAutorizadaPor() { return autorizadaPor; }
    public void setAutorizadaPor(Usuario autorizadaPor) { this.autorizadaPor = autorizadaPor; }
    public boolean isExcepcionGarantia() { return excepcionGarantia; }
    public void setExcepcionGarantia(boolean excepcionGarantia) { this.excepcionGarantia = excepcionGarantia; }
    public String getMotivoExcepcion() { return motivoExcepcion; }
    public void setMotivoExcepcion(String motivoExcepcion) { this.motivoExcepcion = motivoExcepcion; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }
    public String getTrabajoRealizado() { return trabajoRealizado; }
    public void setTrabajoRealizado(String trabajoRealizado) { this.trabajoRealizado = trabajoRealizado; }
    public LocalDate getFechaProgramada() { return fechaProgramada; }
    public void setFechaProgramada(LocalDate fechaProgramada) { this.fechaProgramada = fechaProgramada; }

    /** Folio corto para pantallas y mensajes: primeros 8 caracteres del UUID en mayúsculas (p. ej. 3F2A9C1E). */
    public String getFolioCorto() {
        return folio == null ? "" : folio.substring(0, Math.min(8, folio.length())).toUpperCase();
    }

    /** Abierta = sigue en la cola de mantenimiento. */
    public boolean isAbierta() {
        return estado == EstadoSolicitud.PENDIENTE || estado == EstadoSolicitud.EN_PROCESO
                || estado == EstadoSolicitud.ESPERA_PROVEEDOR;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SolicitudMantenimiento && id != null && id.equals(((SolicitudMantenimiento) o).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }
}
