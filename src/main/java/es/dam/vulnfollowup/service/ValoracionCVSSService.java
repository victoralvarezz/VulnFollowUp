package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.ValoracionCVSS;
import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.repository.ValoracionCVSSRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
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
    private static final Map<String, String> METRICAS_31 = Map.of(
            "AV", "NALP", "AC", "LH", "PR", "NLH", "UI", "NR", "S", "UC",
            "C", "HLN", "I", "HLN", "A", "HLN");
    private static final String PATRON_40 = "CVSS:4\\.0/AV:[NALP]/AC:[LH]/AT:[NP]/PR:[NLH]/UI:[NPA]"
            + "/VC:[HLN]/VI:[HLN]/VA:[HLN]/SC:[HLN]/SI:[HLN]/SA:[HLN]";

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

    public List<ValoracionCVSS> listarDe(int id) {
        if (!vulnerabilidadRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return repository.findByVulnerabilidadIdOrderByIdAsc(id);
    }

    public ValoracionCVSS crearPara(int id, ValoracionCVSS valoracion) {
        Vulnerabilidad vulnerabilidad = vulnerabilidadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        valoracion.setVulnerabilidad(vulnerabilidad);
        return crear(valoracion);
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
        validarVectorBase(valoracion);

        if (valoracion.getPuntuacion() == null ||
                valoracion.getPuntuacion().compareTo(MIN_PUNTUACION) < 0 ||
                valoracion.getPuntuacion().compareTo(MAX_PUNTUACION) > 0) {
            throw new IllegalArgumentException("Puntuacion CVSS incorrecta");
        }

        if (valoracion.getPuntuacion().stripTrailingZeros().scale() > MAX_DECIMALES) {
            throw new IllegalArgumentException("La puntuacion admite un decimal");
        }

        if (!severidadDe(valoracion.getPuntuacion()).equals(valoracion.getSeveridad())) {
            throw new IllegalArgumentException("La severidad no coincide con la puntuacion");
        }

        if (valoracion.getFechaValoracion() == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
    }

    public static String severidadDe(BigDecimal puntuacion) {
        if (puntuacion == null) {
            return "SIN_VALORACION";
        }
        if (puntuacion.compareTo(MIN_CRITICA) >= 0) {
            return "CRITICA";
        }
        if (puntuacion.compareTo(MIN_ALTA) >= 0) {
            return "ALTA";
        }
        if (puntuacion.compareTo(MIN_MEDIA) >= 0) {
            return "MEDIA";
        }
        return puntuacion.signum() > 0 ? "BAJA" : "NINGUNA";
    }

    private void validarVectorBase(ValoracionCVSS valoracion) {
        String vector = valoracion.getVector();
        if ("4.0".equals(valoracion.getVersion())) {
            if (!vector.matches(PATRON_40)) {
                throw new IllegalArgumentException("Vector Base CVSS 4.0 incorrecto");
            }
            return;
        }
        String[] metricas = vector.substring("CVSS:3.1/".length()).split("/", -1);
        Set<String> leidas = new HashSet<>();
        for (String metrica : metricas) {
            String[] partes = metrica.split(":", -1);
            if (partes.length != 2 || partes[1].length() != 1
                    || !METRICAS_31.getOrDefault(partes[0], "").contains(partes[1])
                    || !leidas.add(partes[0])) {
                throw new IllegalArgumentException("Vector Base CVSS 3.1 incorrecto");
            }
        }
        if (leidas.size() != METRICAS_31.size()) {
            throw new IllegalArgumentException("El vector Base CVSS 3.1 esta incompleto");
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
