package es.dam.vulnfollowup.dto;

import java.util.List;

public class VulnerabilidadDTO {

    private String codigo;
    private String titulo;
    private String descripcion;
    private String fechaDeteccion;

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