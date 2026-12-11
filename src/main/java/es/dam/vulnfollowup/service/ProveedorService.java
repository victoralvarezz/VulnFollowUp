package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Proveedor;
import es.dam.vulnfollowup.repository.ProveedorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }
    public List<Proveedor> listar() {
        return proveedorRepository.findAll();
    }

    public Proveedor crear(Proveedor proveedor) {
        validar(proveedor);
        proveedor.setId(0);
        return proveedorRepository.save(proveedor);
    }
    public Proveedor actualizar(int id, Proveedor proveedor) {
        if (proveedorRepository.existsById(id)) {
            validar(proveedor);
            proveedor.setId(id);
            return proveedorRepository.save(proveedor);
        }
        return null;
    }
    public boolean eliminar(int id) {
        if (proveedorRepository.existsById(id)) {
            proveedorRepository.deleteById(id);
            return true;
        }
        return false;
    }

    private void validar(Proveedor proveedor) {
        if (proveedor.getNombre() == null || proveedor.getNombre().isBlank()
                || proveedor.getServicio() == null || proveedor.getServicio().isBlank()
                || proveedor.getCriticidad() == null || proveedor.getCriticidad().isBlank()) {
            throw new IllegalArgumentException("Nombre, servicio y criticidad son obligatorios");
        }
        if (proveedor.getNombre().length() > 100 || proveedor.getServicio().length() > 100
                || proveedor.getCriticidad().length() > 20
                || proveedor.getContrato() != null && proveedor.getContrato().length() > 150
                || proveedor.getContacto() != null && proveedor.getContacto().length() > 150) {
            throw new IllegalArgumentException("Uno de los campos del proveedor supera la longitud admitida");
        }
    }
}
