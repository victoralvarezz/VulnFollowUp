package es.dam.vulnfollowup.controller;

import es.dam.vulnfollowup.dto.InformeDTO;
import es.dam.vulnfollowup.service.InformeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/informes")
public class InformeController {
    private final InformeService informes;

    public InformeController(InformeService informes) {
        this.informes = informes;
    }

    @PostMapping
    public ResponseEntity<InformeDTO> solicitar(Principal principal) {
        InformeDTO informe = informes.solicitar(principal.getName());
        return ResponseEntity.accepted()
                .location(URI.create("/api/informes/" + informe.id()))
                .body(informe);
    }

    @GetMapping("/{id}")
    public InformeDTO consultar(@PathVariable UUID id, Principal principal) {
        return informes.consultar(id, principal.getName());
    }
}
