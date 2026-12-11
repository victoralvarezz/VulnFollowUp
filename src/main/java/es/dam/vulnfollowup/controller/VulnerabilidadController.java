package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.model.Remediacion;
import es.dam.vulnfollowup.model.ValoracionCVSS;
import es.dam.vulnfollowup.service.ValoracionCVSSService;
import es.dam.vulnfollowup.service.VulnerabilidadService;
import org.springframework.web.bind.annotation.*;
import es.dam.vulnfollowup.dto.VulnerabilidadDTO;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import es.dam.vulnfollowup.model.Activo;

@RestController
@RequestMapping("/api/vulnerabilidades")
public class VulnerabilidadController {

    private final VulnerabilidadService vulnerabilidadService;
    private final ValoracionCVSSService valoraciones;

    public VulnerabilidadController(VulnerabilidadService vulnerabilidadService, ValoracionCVSSService valoraciones) {
        this.vulnerabilidadService = vulnerabilidadService;
        this.valoraciones = valoraciones;
    }

    @GetMapping
    public List<Vulnerabilidad> listar(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String responsable,
            @RequestParam(required = false) Integer activoId,
            @RequestParam(required = false) String severidad,
            @RequestParam(required = false) BigDecimal puntuacionMin,
            @RequestParam(required = false) BigDecimal puntuacionMax) {
        return vulnerabilidadService.filtrar(estado, responsable, activoId, severidad,
                puntuacionMin, puntuacionMax);
    }
    @GetMapping("/{id}")
    public Vulnerabilidad consultar(@PathVariable int id) {
        return vulnerabilidadService.consultar(id);
    }

    @GetMapping("/{id}/valoraciones")
    public List<ValoracionCVSS> consultarValoraciones(@PathVariable int id) {
        return valoraciones.listarDe(id);
    }

    @PostMapping("/{id}/valoraciones")
    public ValoracionCVSS crearValoracion(@PathVariable int id, @RequestBody ValoracionCVSS valoracion) {
        return valoraciones.crearPara(id, valoracion);
    }

    @PostMapping
    public Vulnerabilidad crear(@RequestBody VulnerabilidadDTO dto) {
        return vulnerabilidadService.crearDesdeDTO(dto);
    }

    @PutMapping("/{id}")
    public Vulnerabilidad actualizar(@PathVariable int id,
                                     @RequestBody Vulnerabilidad vulnerabilidad, Principal principal) {
        return vulnerabilidadService.actualizar(id, vulnerabilidad, principal.getName());
    }

    @PatchMapping("/{id}/estado")
    public Vulnerabilidad cambiarEstado(@PathVariable int id, @RequestBody CambioEstado cambio, Principal principal) {
        return vulnerabilidadService.cambiarEstado(id, cambio.version(), cambio.estado(), principal.getName(),
                cambio.comentario(), cambio.evidencia());
    }

    @GetMapping("/{id}/remediacion")
    public List<Remediacion> historial(@PathVariable int id) {
        return vulnerabilidadService.historial(id);
    }

    @PostMapping("/{id}/remediacion")
    public Remediacion anotar(@PathVariable int id, @RequestBody Anotacion anotacion, Principal principal) {
        return vulnerabilidadService.anotar(id, principal.getName(), anotacion.comentario(), anotacion.evidencia());
    }

    public record CambioEstado(Long version, String estado, String comentario, String evidencia) {}

    public record Anotacion(String comentario, String evidencia) {}

    @DeleteMapping("/{id}")
    public boolean eliminar(@PathVariable int id) {
        return vulnerabilidadService.eliminar(id);
    }
    @PutMapping("/{id}/activos")
    public Vulnerabilidad actualizarActivos(@PathVariable int id,
                                            @RequestBody List<Activo> activos,
                                            @RequestParam(required = false) Long version) {
        return vulnerabilidadService.actualizarActivos(id, activos, version);
    }
    @PostMapping("/importar")
    public int importar(@RequestBody List<VulnerabilidadDTO> vulnerabilidades) {
        return vulnerabilidadService.importar(vulnerabilidades);
    }
}
