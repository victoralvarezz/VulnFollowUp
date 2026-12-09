package es.dam.vulnfollowup.repository;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ValoracionCVSSRepository
        extends JpaRepository<ValoracionCVSS, Integer> {
}