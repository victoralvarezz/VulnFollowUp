package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Proveedor;
import es.dam.vulnfollowup.repository.ProveedorRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository.FilaResumen;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ConsultaResumenService {
    private final VulnerabilidadRepository vulnerabilidades;
    private final ProveedorRepository proveedores;

    public ConsultaResumenService(VulnerabilidadRepository vulnerabilidades, ProveedorRepository proveedores) {
        this.vulnerabilidades = vulnerabilidades;
        this.proveedores = proveedores;
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard() {
        Map<String, Integer> porEstado = new LinkedHashMap<>();
        Map<String, Integer> porSeveridad = new LinkedHashMap<>();
        for (String estado : VulnerabilidadService.ESTADOS) {
            porEstado.put(estado, 0);
        }
        for (String severidad : List.of("CRITICA", "ALTA", "MEDIA", "BAJA", "NINGUNA", "SIN_VALORACION")) {
            porSeveridad.put(severidad, 0);
        }
        List<FilaResumen> filas = consultarFilas(null, false);
        for (FilaResumen fila : filas) {
            porEstado.merge(VulnerabilidadService.estadoCanonico(fila.getEstado()), 1, Integer::sum);
            porSeveridad.merge(ValoracionCVSSService.severidadDe(fila.getPuntuacion()), 1, Integer::sum);
        }
        return new Dashboard(filas.size(), porEstado, porSeveridad);
    }

    @Transactional(readOnly = true)
    public InformeProveedor proveedor(int id) {
        Proveedor proveedor = proveedores.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<Pendiente> pendientes = consultarFilas(id, true).stream()
                .map(fila -> new Pendiente(fila.getId(), fila.getCodigo(), fila.getTitulo(),
                        VulnerabilidadService.estadoCanonico(fila.getEstado()), fila.getResponsable(),
                        fila.getFechaObjetivo(), fila.getPuntuacion(),
                        ValoracionCVSSService.severidadDe(fila.getPuntuacion())))
                .toList();
        boolean revisionVencida = proveedor.getFechaRevision() != null
                && proveedor.getFechaRevision().isBefore(LocalDate.now());
        boolean altaCriticidad = "ALTA".equalsIgnoreCase(proveedor.getCriticidad())
                || "CRITICA".equalsIgnoreCase(proveedor.getCriticidad());
        boolean criticas = pendientes.stream().anyMatch(fila -> "CRITICA".equals(fila.severidad()));
        return new InformeProveedor(proveedor, pendientes.size(), revisionVencida || altaCriticidad && criticas,
                pendientes);
    }

    private List<FilaResumen> consultarFilas(Integer proveedorId, boolean soloPendientes) {
        return vulnerabilidades.resumen(proveedorId, soloPendientes, VulnerabilidadService.ESTADOS_PENDIENTES);
    }

    public record Dashboard(int total, Map<String, Integer> porEstado, Map<String, Integer> porSeveridad) {}

    public record InformeProveedor(Proveedor proveedor, int totalPendientes, boolean requiereRevision,
                                   List<Pendiente> pendientes) {}

    public record Pendiente(int id, String codigo, String titulo, String estado, String responsable,
                            LocalDate fechaObjetivo, BigDecimal puntuacion, String severidad) {}
}
