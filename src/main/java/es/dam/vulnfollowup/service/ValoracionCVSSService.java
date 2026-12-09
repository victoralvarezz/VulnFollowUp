package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.repository.ValoracionCVSSRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.math.BigDecimal;

@Service
public class ValoracionCVSSService {
    private static final BigDecimal MIN_PUNTUACION = BigDecimal.ZERO;
    private static final BigDecimal MAX_PUNTUACION = BigDecimal.TEN;
    private static final int MAX_VECTOR = 255;
    private static final BigDecimal MIN_MEDIA = new BigDecimal("4.0");
    private static final BigDecimal MIN_ALTA = new BigDecimal("7.0");
    private static final BigDecimal MIN_CRITICA = new BigDecimal("9.0");
    private static final int MAX_DECIMALES = 1;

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
        validarDatos(valoracion);
        comprobarVulnerabilidad(valoracion);
        valoracion.setId(0);
        return repository.save(valoracion);
    }

    public ValoracionCVSS actualizar(int id, ValoracionCVSS valoracion) {
        if (repository.existsById(id)) {
            validarDatos(valoracion);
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
    private void validarDatos(ValoracionCVSS valoracion) {

        if (valoracion == null) {
            throw new IllegalArgumentException("La valoracion es obligatoria");
        }

        if (!"3.1".equals(valoracion.getVersion()) &&
                !"4.0".equals(valoracion.getVersion())) {
            throw new IllegalArgumentException("Version CVSS incorrecta");
        }

        if (valoracion.getVector() == null ||
                valoracion.getVector().isBlank()) {
            throw new IllegalArgumentException("El vector es obligatorio");
        }

        if (valoracion.getVector().length() > MAX_VECTOR) {
            throw new IllegalArgumentException("El vector es demasiado largo");
        }

        if (!valoracion.getVector().startsWith(
                "CVSS:" + valoracion.getVersion() + "/")) {
            throw new IllegalArgumentException("El vector no coincide con la version");
        }

        if (valoracion.getPuntuacion() == null ||
                valoracion.getPuntuacion().compareTo(MIN_PUNTUACION) < 0 ||
                valoracion.getPuntuacion().compareTo(MAX_PUNTUACION) > 0) {
            throw new IllegalArgumentException("Puntuacion CVSS incorrecta");
        }

        if (valoracion.getPuntuacion().stripTrailingZeros().scale() > MAX_DECIMALES) {
            throw new IllegalArgumentException("La puntuacion admite un decimal");
        }

        String severidad;
        BigDecimal puntuacion = valoracion.getPuntuacion();

        if (puntuacion.compareTo(MIN_CRITICA) >= 0) {
            severidad = "CRITICA";
        } else if (puntuacion.compareTo(MIN_ALTA) >= 0) {
            severidad = "ALTA";
        } else if (puntuacion.compareTo(MIN_MEDIA) >= 0) {
            severidad = "MEDIA";
        } else if (puntuacion.compareTo(MIN_PUNTUACION) > 0) {
            severidad = "BAJA";
        } else {
            severidad = "NINGUNA";
        }

        if (!severidad.equals(valoracion.getSeveridad())) {
            throw new IllegalArgumentException("La severidad no coincide con la puntuacion");
        }

        if (valoracion.getFechaValoracion() == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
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