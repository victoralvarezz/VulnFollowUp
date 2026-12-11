package es.dam.vulnfollowup.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "remediaciones")
public class Remediacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vulnerabilidad_id")
    private int vulnerabilidadId;
    private String usuario;
    private Instant fecha;
    private String estadoAnterior;
    private String estadoNuevo;
    private String comentario;
    private String evidencia;

    protected Remediacion() {
    }

    public Remediacion(int vulnerabilidadId, String usuario, String estadoAnterior, String estadoNuevo,
                       String comentario, String evidencia) {
        this.vulnerabilidadId = vulnerabilidadId;
        this.usuario = usuario;
        this.fecha = Instant.now();
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.comentario = comentario;
        this.evidencia = evidencia;
    }

    public Long getId() { return id; }
    public int getVulnerabilidadId() { return vulnerabilidadId; }
    public String getUsuario() { return usuario; }
    public Instant getFecha() { return fecha; }
    public String getEstadoAnterior() { return estadoAnterior; }
    public String getEstadoNuevo() { return estadoNuevo; }
    public String getComentario() { return comentario; }
    public String getEvidencia() { return evidencia; }
}
