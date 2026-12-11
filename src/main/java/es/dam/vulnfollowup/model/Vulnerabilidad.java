package es.dam.vulnfollowup.model;
import jakarta.persistence.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
@Entity
@Table(name = "vulnerabilidades")
public class Vulnerabilidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String codigo;
    private String titulo;
    private String descripcion;

    @Column(name = "fecha_deteccion")
    private Date fechaDeteccion;

    private String estado;
    private String responsable;
    private LocalDate fechaObjetivo;
    private String referencias;

    @Version
    private Long version;

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public List<Activo> getActivos() {
        return activos;
    }

    public void setActivos(List<Activo> activos) {
        this.activos = activos;
    }

    @ManyToMany

    @JoinTable(
            name = "vulnerabilidad_activo",
            joinColumns = @JoinColumn(name = "vulnerabilidad_id"),
            inverseJoinColumns = @JoinColumn(name = "activo_id")
    )
    private List<Activo> activos = new ArrayList<>();

    public Vulnerabilidad() {
    }

    public Vulnerabilidad(int id, String codigo, String titulo, String descripcion,
                          Date fechaDeteccion, String estado, String responsable) {
        this.id = id;
        this.codigo = codigo;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.fechaDeteccion = fechaDeteccion;
        this.estado = estado;
        this.responsable = responsable;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Date getFechaDeteccion() {
        return fechaDeteccion;
    }

    public void setFechaDeteccion(Date fechaDeteccion) {
        this.fechaDeteccion = fechaDeteccion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getResponsable() {
        return responsable;
    }

    public void setResponsable(String responsable) {
        this.responsable = responsable;
    }

    public LocalDate getFechaObjetivo() {
        return fechaObjetivo;
    }

    public void setFechaObjetivo(LocalDate fechaObjetivo) {
        this.fechaObjetivo = fechaObjetivo;
    }

    public String getReferencias() {
        return referencias;
    }

    public void setReferencias(String referencias) {
        this.referencias = referencias;
    }
}
