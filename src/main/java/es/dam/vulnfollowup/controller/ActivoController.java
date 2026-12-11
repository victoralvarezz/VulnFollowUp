package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.Activo;
import es.dam.vulnfollowup.service.ActivoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/activos")
public class ActivoController {

    private final ActivoService activoService;

    public ActivoController(ActivoService activoService) {
        this.activoService = activoService;
    }

    @GetMapping
    public List<Activo> listar(@RequestParam(required = false) Integer proveedorId) {
        return proveedorId == null ? activoService.listar() : activoService.listarPorProveedor(proveedorId);
    }
    @PostMapping
    public Activo crear(@RequestBody Activo activo) {
        return activoService.crear(activo);
    }

    @PutMapping("/{id}")
    public Activo actualizar(@PathVariable int id,
                             @RequestBody Activo activo) {
        return activoService.actualizar(id, activo);
    }

    @DeleteMapping("/{id}")
    public boolean eliminar(@PathVariable int id) {
        return activoService.eliminar(id);
    }
}
