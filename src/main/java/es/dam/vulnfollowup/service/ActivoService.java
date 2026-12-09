package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Activo;
import es.dam.vulnfollowup.model.Proveedor;
import es.dam.vulnfollowup.repository.ActivoRepository;
import es.dam.vulnfollowup.repository.ProveedorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivoService {

    private final ActivoRepository activoRepository;
    private final ProveedorRepository proveedorRepository;

    public ActivoService(ActivoRepository activoRepository,
                         ProveedorRepository proveedorRepository) {
        this.activoRepository = activoRepository;
        this.proveedorRepository = proveedorRepository;
    }

    public List<Activo> listar() {
        return activoRepository.findAll();
    }

    public Activo crear(Activo activo) {
        comprobarProveedor(activo);
        activo.setId(0);
        return activoRepository.save(activo);
    }

    public Activo actualizar(int id, Activo activo) {
        if (activoRepository.existsById(id)) {
            comprobarProveedor(activo);
            activo.setId(id);
            return activoRepository.save(activo);
        }
        return null;
    }

    public boolean eliminar(int id) {
        if (activoRepository.existsById(id)) {
            activoRepository.deleteById(id);
            return true;
        }
        return false;
    }

    private void comprobarProveedor(Activo activo) {
        if (activo.getProveedor() != null) {
            Proveedor proveedor = proveedorRepository
                    .findById(activo.getProveedor().getId())
                    .orElse(null);

            if (proveedor == null) {
                throw new IllegalArgumentException("El proveedor no existe");
            }

            activo.setProveedor(proveedor);
        }
    }
}