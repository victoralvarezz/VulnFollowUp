package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import es.dam.vulnfollowup.service.ValoracionCVSSService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/valoraciones")
public class ValoracionCVSSController {

    private final ValoracionCVSSService service;

    public ValoracionCVSSController(ValoracionCVSSService service) {
        this.service = service;
    }

    @GetMapping
    public List<ValoracionCVSS> listar() {
        return service.listar();

    }
    @PostMapping
    public ValoracionCVSS crear(@RequestBody ValoracionCVSS valoracion) {
        return service.crear(valoracion);
    }

    @PutMapping("/{id}")
    public ValoracionCVSS actualizar(@PathVariable int id,
                                     @RequestBody ValoracionCVSS valoracion) {
        return service.actualizar(id, valoracion);
    }

    @DeleteMapping("/{id}")
    public boolean eliminar(@PathVariable int id) {
        return service.eliminar(id);
    }
}