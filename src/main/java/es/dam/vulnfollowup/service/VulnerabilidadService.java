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
    public Vulnerabilidad crear(Vulnerabilidad vulnerabilidad) {
        vulnerabilidad.setId(0);
        return vulnerabilidadRepository.save(vulnerabilidad);
    }

    public Vulnerabilidad actualizar(int id, Vulnerabilidad vulnerabilidad) {
        if (vulnerabilidadRepository.existsById(id)) {
            vulnerabilidad.setId(id);
            return vulnerabilidadRepository.save(vulnerabilidad);
        }
        return null;
    }

    public boolean eliminar(int id) {
        if (vulnerabilidadRepository.existsById(id)) {
            vulnerabilidadRepository.deleteById(id);
            return true;
        }
        return false;
    }
}