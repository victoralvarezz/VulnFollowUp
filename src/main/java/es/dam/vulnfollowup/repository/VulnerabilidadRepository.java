package es.dam.vulnfollowup.repository;

import es.dam.vulnfollowup.model.Vulnerabilidad;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VulnerabilidadRepository extends JpaRepository<Vulnerabilidad, Integer> {
    boolean existsByCodigoAndIdNot(String codigo, int id);
    boolean existsByCodigo(String codigo);
}