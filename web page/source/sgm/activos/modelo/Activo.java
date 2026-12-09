package sgm.activos.modelo;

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
import sgm.comun.modelo.Departamento;

/** Activo físico (equipo, inmueble o sistema) sujeto a mantenimiento o calibración. */
@Entity
@Table(name = "activos")
public class Activo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_interno", nullable = false, unique = true, length = 30)
    private String codigoInterno;

    @Column(name = "numero_inventario", length = 40)
    private String numeroInventario;

    @Column(name = "numero_serie", length = 60)
    private String numeroSerie;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 15)
    private TipoActivo tipo = TipoActivo.EQUIPO;

    @ManyToOne
    @JoinColumn(name = "departamento_id", nullable = false)
    private Departamento departamento;

    @Column(name = "ubicacion", length = 150)
    private String ubicacion;

    @Column(name = "marca", length = 80)
    private String marca;

    @Column(name = "modelo", length = 80)
    private String modelo;

    @Column(name = "anio_adquisicion")
    private Integer anioAdquisicion;

    @Column(name = "impacta_calidad", nullable = false)
    private boolean impactaCalidad;

    @Column(name = "garantia_vigente", nullable = false)
    private boolean garantiaVigente;

    @Column(name = "fecha_fin_garantia")
    private LocalDate fechaFinGarantia;

    @Column(name = "poliza_activa", nullable = false)
    private boolean polizaActiva;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoActivo estado = EstadoActivo.OPERATIVO;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigoInterno() { return codigoInterno; }
    public void setCodigoInterno(String codigoInterno) { this.codigoInterno = codigoInterno; }
    public String getNumeroInventario() { return numeroInventario; }
    public void setNumeroInventario(String numeroInventario) { this.numeroInventario = numeroInventario; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public TipoActivo getTipo() { return tipo; }
    public void setTipo(TipoActivo tipo) { this.tipo = tipo; }
    public Departamento getDepartamento() { return departamento; }
    /** Id del departamento, o null si no tiene. */
    public Long getDepartamentoId() { return departamento == null ? null : departamento.getId(); }
    public void setDepartamento(Departamento departamento) { this.departamento = departamento; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public Integer getAnioAdquisicion() { return anioAdquisicion; }
    public void setAnioAdquisicion(Integer anioAdquisicion) { this.anioAdquisicion = anioAdquisicion; }
    public boolean isImpactaCalidad() { return impactaCalidad; }
    public void setImpactaCalidad(boolean impactaCalidad) { this.impactaCalidad = impactaCalidad; }
    public boolean isGarantiaVigente() { return garantiaVigente; }
    public void setGarantiaVigente(boolean garantiaVigente) { this.garantiaVigente = garantiaVigente; }
    public LocalDate getFechaFinGarantia() { return fechaFinGarantia; }
    public void setFechaFinGarantia(LocalDate fechaFinGarantia) { this.fechaFinGarantia = fechaFinGarantia; }
    public boolean isPolizaActiva() { return polizaActiva; }
    public void setPolizaActiva(boolean polizaActiva) { this.polizaActiva = polizaActiva; }
    public EstadoActivo getEstado() { return estado; }
    public void setEstado(EstadoActivo estado) { this.estado = estado; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
    public void setFechaAlta(LocalDateTime fechaAlta) { this.fechaAlta = fechaAlta; }

    /** Etiqueta corta para listas desplegables. */
    public String getEtiqueta() { return codigoInterno + " - " + nombre; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Activo && id != null && id.equals(((Activo) o).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() { return getEtiqueta(); }
}
