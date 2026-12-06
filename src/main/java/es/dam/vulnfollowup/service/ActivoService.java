package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Activo;
import es.dam.vulnfollowup.repository.ActivoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivoService {

    private final ActivoRepository activoRepository;

    public ActivoService(ActivoRepository activoRepository) {
        this.activoRepository = activoRepository;
    }

    public List<Activo> listar() {
        return activoRepository.findAll();
    }
}