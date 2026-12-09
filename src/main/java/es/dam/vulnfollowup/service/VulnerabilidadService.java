package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Activo;
import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.repository.ActivoRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import es.dam.vulnfollowup.dto.VulnerabilidadDTO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ArrayList;

@Service
public class VulnerabilidadService {
    private static final int MAX_CODIGO = 30;
    private static final int MAX_TITULO = 100;
    private static final int MAX_RESPONSABLE = 100;

    private final VulnerabilidadRepository vulnerabilidadRepository;
    private final ActivoRepository activoRepository;

    public VulnerabilidadService(
            VulnerabilidadRepository vulnerabilidadRepository,
            ActivoRepository activoRepository) {

        this.vulnerabilidadRepository = vulnerabilidadRepository;
        this.activoRepository = activoRepository;
    }

    public List<Vulnerabilidad> listar() {
        return vulnerabilidadRepository.findAll();
    }


    @Transactional
    public Vulnerabilidad crear(Vulnerabilidad vulnerabilidad) {
        validarDatos(vulnerabilidad);

        if (vulnerabilidadRepository.existsByCodigo(vulnerabilidad.getCodigo())) {
            throw new IllegalArgumentException("El codigo ya existe");
        }

        comprobarActivos(vulnerabilidad);
        vulnerabilidad.setId(0);
        return vulnerabilidadRepository.save(vulnerabilidad);
    }

    @Transactional
    public Vulnerabilidad actualizar(int id, Vulnerabilidad vulnerabilidad) {

        Vulnerabilidad existente = vulnerabilidadRepository
                .findById(id).orElse(null);

        if (existente != null) {
            validarDatos(vulnerabilidad);
            if (vulnerabilidadRepository.existsByCodigoAndIdNot(
                    vulnerabilidad.getCodigo(), id)) {
                throw new IllegalArgumentException("El codigo ya existe");
            }
            existente.setCodigo(vulnerabilidad.getCodigo());
            existente.setTitulo(vulnerabilidad.getTitulo());
            existente.setDescripcion(vulnerabilidad.getDescripcion());
            existente.setFechaDeteccion(vulnerabilidad.getFechaDeteccion());
            existente.setEstado(vulnerabilidad.getEstado());
            existente.setResponsable(vulnerabilidad.getResponsable());

            return vulnerabilidadRepository.save(existente);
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
    @Transactional
    public Vulnerabilidad actualizarActivos(int id, List<Activo> activos) {

        Vulnerabilidad existente = vulnerabilidadRepository
                .findById(id).orElse(null);

        if (existente != null) {
            existente.setActivos(activos);
            comprobarActivos(existente);
            return vulnerabilidadRepository.save(existente);
        }

        return null;
    }
    @Transactional
    public Vulnerabilidad crearDesdeDTO(VulnerabilidadDTO dto) {
        return crear(convertirDTO(dto));
    }

    @Transactional
    public int importar(List<VulnerabilidadDTO> vulnerabilidades) {

        int contador = 0;

        for (VulnerabilidadDTO dto : vulnerabilidades) {
            try {
                crearDesdeDTO(dto);
                contador++;
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "Error en el registro " + (contador + 1)
                                + ": " + e.getMessage());
            }
        }

        return contador;
    }
    private Vulnerabilidad convertirDTO(VulnerabilidadDTO dto) {

        if (dto == null) {
            throw new IllegalArgumentException("La vulnerabilidad no puede ser nula");
        }

        Vulnerabilidad vulnerabilidad = new Vulnerabilidad();

        vulnerabilidad.setCodigo(dto.getCodigo());
        vulnerabilidad.setTitulo(dto.getTitulo());
        vulnerabilidad.setDescripcion(dto.getDescripcion());

        if (dto.getFechaDeteccion() == null ||
                dto.getFechaDeteccion().isBlank()) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }

        try {
            LocalDate fecha = LocalDate.parse(dto.getFechaDeteccion());
            vulnerabilidad.setFechaDeteccion(Date.valueOf(fecha));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Fecha incorrecta. Usar AAAA-MM-DD");
        }

        vulnerabilidad.setEstado(dto.getEstado());
        vulnerabilidad.setResponsable(dto.getResponsable());

        List<Activo> activos = new ArrayList<>();

        if (dto.getActivosIds() != null) {
            for (Integer id : dto.getActivosIds()) {

                if (id == null || id <= 0) {
                    throw new IllegalArgumentException("Identificador de activo incorrecto");
                }

                Activo activo = new Activo();
                activo.setId(id);
                activos.add(activo);
            }
        }

        vulnerabilidad.setActivos(activos);

        return vulnerabilidad;
    }
    private void validarDatos(Vulnerabilidad vulnerabilidad) {

        if (vulnerabilidad.getCodigo() == null ||
                vulnerabilidad.getCodigo().isBlank()) {
            throw new IllegalArgumentException("El codigo es obligatorio");
        }

        if (vulnerabilidad.getTitulo() == null ||
                vulnerabilidad.getTitulo().isBlank()) {
            throw new IllegalArgumentException("El titulo es obligatorio");
        }

        if (vulnerabilidad.getDescripcion() == null ||
                vulnerabilidad.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("La descripcion es obligatoria");
        }

        if (vulnerabilidad.getFechaDeteccion() == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }

        String estado = vulnerabilidad.getEstado();

        if (!"ABIERTA".equals(estado) &&
                !"EN_PROCESO".equals(estado) &&
                !"RESUELTA".equals(estado)) {
            throw new IllegalArgumentException("Estado incorrecto");
        }
        if (vulnerabilidad.getCodigo().length() > MAX_CODIGO) {
            throw new IllegalArgumentException("El codigo es demasiado largo");
        }

        if (vulnerabilidad.getTitulo().length() > MAX_TITULO) {
            throw new IllegalArgumentException("El titulo es demasiado largo");
        }

        if (vulnerabilidad.getResponsable() != null &&
                vulnerabilidad.getResponsable().length() > MAX_RESPONSABLE) {
            throw new IllegalArgumentException("El responsable es demasiado largo");
        }
    }
    private void comprobarActivos(Vulnerabilidad vulnerabilidad) {

        List<Activo> activos = new ArrayList<>();

        if (vulnerabilidad.getActivos() != null) {

            for (Activo activo : vulnerabilidad.getActivos()) {
                if (activo == null || activo.getId() <= 0) {
                    throw new IllegalArgumentException("Identificador de activo incorrecto");
                }

                Activo existente = activoRepository
                        .findById(activo.getId()).orElse(null);

                if (existente == null) {
                    throw new IllegalArgumentException("El activo no existe");
                }

                if (!activos.contains(existente)) {
                    activos.add(existente);
                }
            }
        }

        vulnerabilidad.setActivos(activos);
    }
}