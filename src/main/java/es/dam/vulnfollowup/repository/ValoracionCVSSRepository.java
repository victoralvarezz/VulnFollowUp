package es.dam.vulnfollowup.repository;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ValoracionCVSSRepository
        extends JpaRepository<ValoracionCVSS, Integer> {
    List<ValoracionCVSS> findByVulnerabilidadIdOrderByIdAsc(int vulnerabilidadId);
}
