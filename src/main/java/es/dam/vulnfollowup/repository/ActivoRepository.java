package es.dam.vulnfollowup.repository;

import es.dam.vulnfollowup.model.Activo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivoRepository extends JpaRepository<Activo, Integer> {
    List<Activo> findByProveedorId(int proveedorId);

}
