package es.dam.vulnfollowup.dto;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import java.time.LocalDate;
import java.util.List;

public class VulnerabilidadDTO {

    private String codigo;
    private String titulo;
    private String descripcion;
    private String fechaDeteccion;
    private LocalDate fechaObjetivo;
    private String referencias;
    private ValoracionCVSS valoracion;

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

    public ValoracionCVSS getValoracion() {
        return valoracion;
    }

    public void setValoracion(ValoracionCVSS valoracion) {
        this.valoracion = valoracion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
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

    public String getFechaDeteccion() {
        return fechaDeteccion;
    }

    public void setFechaDeteccion(String fechaDeteccion) {
        this.fechaDeteccion = fechaDeteccion;
    }

    public String getResponsable() {
        return responsable;
    }

    public void setResponsable(String responsable) {
        this.responsable = responsable;
    }

    public List<Integer> getActivosIds() {
        return activosIds;
    }

    public void setActivosIds(List<Integer> activosIds) {
        this.activosIds = activosIds;
    }

    private String estado;
    private String responsable;
    private List<Integer> activosIds;

    public VulnerabilidadDTO() {
    }
}
