package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.service.VulnerabilidadService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
}