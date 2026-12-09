package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.repository.ValoracionCVSSRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ValoracionCVSSService {

    private final ValoracionCVSSRepository repository;
    private final VulnerabilidadRepository vulnerabilidadRepository;

    public ValoracionCVSSService(ValoracionCVSSRepository repository,
                                 VulnerabilidadRepository vulnerabilidadRepository) {
        this.repository = repository;
        this.vulnerabilidadRepository = vulnerabilidadRepository;
    }

    public List<ValoracionCVSS> listar() {
        return repository.findAll();
    }

    public ValoracionCVSS crear(ValoracionCVSS valoracion) {
        comprobarVulnerabilidad(valoracion);
        valoracion.setId(0);
        return repository.save(valoracion);
    }

    public ValoracionCVSS actualizar(int id, ValoracionCVSS valoracion) {
        if (repository.existsById(id)) {
            comprobarVulnerabilidad(valoracion);
            valoracion.setId(id);
            return repository.save(valoracion);
        }
        return null;
    }

    public boolean eliminar(int id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return true;
        }
        return false;
    }

    private void comprobarVulnerabilidad(ValoracionCVSS valoracion) {
        if (valoracion.getVulnerabilidad() == null) {
            throw new IllegalArgumentException("La vulnerabilidad es obligatoria");
        }

        Vulnerabilidad vulnerabilidad = vulnerabilidadRepository
                .findById(valoracion.getVulnerabilidad().getId())
                .orElse(null);

        if (vulnerabilidad == null) {
            throw new IllegalArgumentException("La vulnerabilidad no existe");
        }

        valoracion.setVulnerabilidad(vulnerabilidad);
    }

}