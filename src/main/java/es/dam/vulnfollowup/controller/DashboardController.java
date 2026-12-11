package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.service.ConsultaResumenService;
import es.dam.vulnfollowup.service.ConsultaResumenService.Dashboard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final ConsultaResumenService resumenes;

    public DashboardController(ConsultaResumenService resumenes) {
        this.resumenes = resumenes;
    }

    @GetMapping("/resumen")
    public Dashboard resumen() {
        return resumenes.dashboard();
    }
}
