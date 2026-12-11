package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.Proveedor;
import es.dam.vulnfollowup.service.ProveedorService;
import es.dam.vulnfollowup.service.ConsultaResumenService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;
    private final ConsultaResumenService resumenes;

    public ProveedorController(ProveedorService proveedorService, ConsultaResumenService resumenes) {
        this.proveedorService = proveedorService;
        this.resumenes = resumenes;
    }

    @GetMapping
    public List<Proveedor> listar() {
        return proveedorService.listar();
    }

    @GetMapping("/{id}/informe")
    public ConsultaResumenService.InformeProveedor informe(@PathVariable int id) {
        return resumenes.proveedor(id);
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
