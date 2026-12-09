package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.Proveedor;
import es.dam.vulnfollowup.service.ProveedorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public List<Proveedor> listar() {
        return proveedorService.listar();
    }
    @PostMapping
    public Proveedor crear(@RequestBody Proveedor proveedor) {
        return proveedorService.crear(proveedor);
    }
    @PutMapping("/{id}")
    public Proveedor actualizar(@PathVariable int id,
                                @RequestBody Proveedor proveedor) {
        return proveedorService.actualizar(id, proveedor);
    }
    @DeleteMapping("/{id}")
    public boolean eliminar(@PathVariable int id) {
        return proveedorService.eliminar(id);
    }
}