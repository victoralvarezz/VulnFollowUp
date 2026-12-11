package es.dam.vulnfollowup.repository;

import es.dam.vulnfollowup.model.Remediacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RemediacionRepository extends JpaRepository<Remediacion, Long> {
    List<Remediacion> findByVulnerabilidadIdOrderByIdAsc(int vulnerabilidadId);
}
