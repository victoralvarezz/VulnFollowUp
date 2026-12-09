package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.service.VulnerabilidadService;
import org.springframework.web.bind.annotation.*;
import es.dam.vulnfollowup.dto.VulnerabilidadDTO;

import java.util.List;
import es.dam.vulnfollowup.model.Activo;

@RestController
@RequestMapping("/api/vulnerabilidades")
public class VulnerabilidadController {

    private final VulnerabilidadService vulnerabilidadService;

    public VulnerabilidadController(VulnerabilidadService vulnerabilidadService) {
        this.vulnerabilidadService = vulnerabilidadService;
    }

    @GetMapping
    public List<Vulnerabilidad> listar() {
        return vulnerabilidadService.listar();
    }
    @PostMapping
    public Vulnerabilidad crear(@RequestBody VulnerabilidadDTO dto) {
        return vulnerabilidadService.crearDesdeDTO(dto);
    }

    @PutMapping("/{id}")
    public Vulnerabilidad actualizar(@PathVariable int id,
                                     @RequestBody Vulnerabilidad vulnerabilidad) {
        return vulnerabilidadService.actualizar(id, vulnerabilidad);
    }

    @DeleteMapping("/{id}")
    public boolean eliminar(@PathVariable int id) {
        return vulnerabilidadService.eliminar(id);
    }
    @PutMapping("/{id}/activos")
    public Vulnerabilidad actualizarActivos(@PathVariable int id,
                                            @RequestBody List<Activo> activos) {
        return vulnerabilidadService.actualizarActivos(id, activos);
    }
    @PostMapping("/importar")
    public int importar(@RequestBody List<VulnerabilidadDTO> vulnerabilidades) {
        return vulnerabilidadService.importar(vulnerabilidades);
    }
}