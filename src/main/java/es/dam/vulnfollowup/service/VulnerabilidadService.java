package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VulnerabilidadService {

    private final VulnerabilidadRepository vulnerabilidadRepository;

    public VulnerabilidadService(VulnerabilidadRepository vulnerabilidadRepository) {
        this.vulnerabilidadRepository = vulnerabilidadRepository;
    }

    public List<Vulnerabilidad> listar() {
        return vulnerabilidadRepository.findAll();
    }
}