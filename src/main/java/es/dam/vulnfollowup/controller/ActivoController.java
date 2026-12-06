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
    public List<Activo> listar() {
        return activoService.listar();
    }
}