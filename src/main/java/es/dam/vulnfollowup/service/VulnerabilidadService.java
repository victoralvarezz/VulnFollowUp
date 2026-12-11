package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.model.Activo;
import es.dam.vulnfollowup.model.Remediacion;
import es.dam.vulnfollowup.model.ValoracionCVSS;
import es.dam.vulnfollowup.model.Vulnerabilidad;
import es.dam.vulnfollowup.repository.ActivoRepository;
import es.dam.vulnfollowup.repository.RemediacionRepository;
import es.dam.vulnfollowup.repository.VulnerabilidadRepository;
import es.dam.vulnfollowup.dto.VulnerabilidadDTO;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;

@Service
public class VulnerabilidadService {
    private static final int MAX_CODIGO = 30;
    private static final int MAX_TITULO = 100;
    private static final int MAX_RESPONSABLE = 100;
    private static final String ABIERTA = "ABIERTA";
    private static final String PENDIENTE = "PENDIENTE_REMEDIACION";
    private static final String RESUELTA = "RESUELTA";
    private static final String CERRADA = "CERRADA";
    private static final String EN_PROCESO = "EN_PROCESO";
    public static final List<String> ESTADOS = List.of(ABIERTA, PENDIENTE, RESUELTA, CERRADA);
    public static final Set<String> ESTADOS_PENDIENTES = Set.of(ABIERTA, PENDIENTE, EN_PROCESO);
    private static final Set<String> SEVERIDADES = Set.of("NINGUNA", "BAJA", "MEDIA", "ALTA", "CRITICA");

    private final VulnerabilidadRepository vulnerabilidadRepository;
    private final ActivoRepository activoRepository;
    private final RemediacionRepository remediacionRepository;
    private final ValoracionCVSSService valoraciones;

    public VulnerabilidadService(
            VulnerabilidadRepository vulnerabilidadRepository,
            ActivoRepository activoRepository,
            RemediacionRepository remediacionRepository,
            ValoracionCVSSService valoraciones) {

        this.vulnerabilidadRepository = vulnerabilidadRepository;
        this.activoRepository = activoRepository;
        this.remediacionRepository = remediacionRepository;
        this.valoraciones = valoraciones;
    }

    public List<Vulnerabilidad> listar() {
        return vulnerabilidadRepository.findAll();
    }

    public Vulnerabilidad consultar(int id) {
        return vulnerabilidadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResumenPendientes resumirPendientes() {
        return new ResumenPendientes(vulnerabilidadRepository.countByEstadoIn(ESTADOS_PENDIENTES),
                vulnerabilidadRepository.contarCriticas(ESTADOS_PENDIENTES));
    }

    public record ResumenPendientes(long pendientes, long criticasPendientes) {
    }

    public List<Vulnerabilidad> filtrar(String estado, String responsable, Integer activoId,
                                       String severidad, BigDecimal minimo, BigDecimal maximo) {
        estado = estado == null ? null : exigirEstado(estado);
        severidad = validarFiltro(severidad, SEVERIDADES, "Severidad incorrecta");
        if (responsable != null) {
            responsable = responsable.strip();
            if (responsable.isEmpty() || responsable.length() > MAX_RESPONSABLE) {
                throw new IllegalArgumentException("Responsable incorrecto");
            }
        }
        if (activoId != null && activoId <= 0) {
            throw new IllegalArgumentException("Identificador de activo incorrecto");
        }
        validarLimitePuntuacion(minimo);
        validarLimitePuntuacion(maximo);
        if (minimo != null && maximo != null && minimo.compareTo(maximo) > 0) {
            throw new IllegalArgumentException("La puntuacion minima supera la maxima");
        }
        if (estado == null && responsable == null && activoId == null
                && severidad == null && minimo == null && maximo == null) {
            return listar();
        }
        return vulnerabilidadRepository.filtrar(estado, responsable, activoId, severidad, minimo, maximo);
    }

    public static String estadoCanonico(String estado) {
        if (estado == null) {
            return null;
        }
        String normalizado = estado.strip().toUpperCase(Locale.ROOT);
        return EN_PROCESO.equals(normalizado) || "PENDIENTE DE REMEDIACIÓN".equals(normalizado)
                ? PENDIENTE : normalizado;
    }

    private String exigirEstado(String estado) {
        String normalizado = estadoCanonico(estado);
        if (normalizado == null || !ESTADOS.contains(normalizado)) {
            throw new IllegalArgumentException("Estado incorrecto");
        }
        return normalizado;
    }

    private String validarFiltro(String valor, Set<String> permitidos, String mensaje) {
        if (valor == null) {
            return null;
        }
        String normalizado = valor.strip().toUpperCase(Locale.ROOT);
        if (!permitidos.contains(normalizado)) {
            throw new IllegalArgumentException(mensaje);
        }
        return normalizado;
    }

    private void validarLimitePuntuacion(BigDecimal limite) {
        if (limite != null && (limite.signum() < 0 || limite.compareTo(BigDecimal.TEN) > 0)) {
            throw new IllegalArgumentException("La puntuacion debe estar entre 0 y 10");
        }
    }


    @Transactional
    public Vulnerabilidad crear(Vulnerabilidad vulnerabilidad) {
        validarDatos(vulnerabilidad);

        if (vulnerabilidadRepository.existsByCodigo(vulnerabilidad.getCodigo())) {
            throw new IllegalArgumentException("El codigo ya existe");
        }

        comprobarActivos(vulnerabilidad);
        vulnerabilidad.setId(0);
        vulnerabilidad.setVersion(null);
        return vulnerabilidadRepository.save(vulnerabilidad);
    }

    @Transactional
    public Vulnerabilidad actualizar(int id, Vulnerabilidad vulnerabilidad, String usuario) {
        Vulnerabilidad existente = consultar(id);
        comprobarVersion(existente, vulnerabilidad.getVersion());
        validarDatos(vulnerabilidad);
        if (vulnerabilidadRepository.existsByCodigoAndIdNot(vulnerabilidad.getCodigo(), id)) {
            throw new IllegalArgumentException("El codigo ya existe");
        }
        existente.setCodigo(vulnerabilidad.getCodigo());
        existente.setTitulo(vulnerabilidad.getTitulo());
        existente.setDescripcion(vulnerabilidad.getDescripcion());
        existente.setFechaDeteccion(vulnerabilidad.getFechaDeteccion());
        existente.setResponsable(vulnerabilidad.getResponsable());
        existente.setFechaObjetivo(vulnerabilidad.getFechaObjetivo());
        existente.setReferencias(vulnerabilidad.getReferencias());
        registrarCambioEstado(existente, vulnerabilidad.getEstado(), usuario, null, null);
        return vulnerabilidadRepository.save(existente);
    }

    @Transactional
    public Vulnerabilidad cambiarEstado(int id, Long version, String estado, String usuario,
                                        String comentario, String evidencia) {
        Vulnerabilidad existente = consultar(id);
        comprobarVersion(existente, version);
        registrarCambioEstado(existente, exigirEstado(estado), usuario, comentario, evidencia);
        return existente;
    }

    private void comprobarVersion(Vulnerabilidad existente, Long version) {
        if (version == null || version < 0) {
            throw new IllegalArgumentException("La version es obligatoria y debe ser positiva o cero");
        }
        if (!existente.getVersion().equals(version)) {
            throw new OptimisticLockingFailureException("Version anterior");
        }
    }

    private void registrarCambioEstado(Vulnerabilidad vulnerabilidad, String nuevo, String usuario,
                                       String comentario, String evidencia) {
        String anterior = estadoCanonico(vulnerabilidad.getEstado());
        comentario = limpiarTexto(comentario, "Comentario");
        evidencia = limpiarTexto(evidencia, "Evidencia");
        if (nuevo.equals(anterior)) {
            if (comentario != null || evidencia != null) {
                remediacionRepository.save(new Remediacion(vulnerabilidad.getId(), usuario,
                        null, null, comentario, evidencia));
            }
            return;
        }
        boolean permitido = switch (anterior) {
            case ABIERTA -> PENDIENTE.equals(nuevo);
            case PENDIENTE -> RESUELTA.equals(nuevo);
            case RESUELTA -> CERRADA.equals(nuevo) || PENDIENTE.equals(nuevo);
            default -> false;
        };
        if (!permitido) {
            throw new IllegalArgumentException("Transicion de estado no permitida");
        }
        vulnerabilidad.setEstado(nuevo);
        remediacionRepository.save(new Remediacion(vulnerabilidad.getId(), usuario,
                anterior, nuevo, comentario, evidencia));
    }

    @Transactional
    public Remediacion anotar(int id, String usuario, String comentario, String evidencia) {
        consultar(id);
        comentario = limpiarTexto(comentario, "Comentario");
        evidencia = limpiarTexto(evidencia, "Evidencia");
        if (comentario == null && evidencia == null) {
            throw new IllegalArgumentException("Indica un comentario o una evidencia");
        }
        return remediacionRepository.save(new Remediacion(id, usuario, null, null, comentario, evidencia));
    }

    public List<Remediacion> historial(int id) {
        consultar(id);
        return remediacionRepository.findByVulnerabilidadIdOrderByIdAsc(id);
    }

    private String limpiarTexto(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.strip();
        if (limpio.length() > 500) {
            throw new IllegalArgumentException(campo + " admite hasta 500 caracteres");
        }
        return limpio;
    }

    public boolean eliminar(int id) {
        if (vulnerabilidadRepository.existsById(id)) {
            vulnerabilidadRepository.deleteById(id);
            return true;
        }

        return false;
    }
    @Transactional
    public Vulnerabilidad actualizarActivos(int id, List<Activo> activos, Long version) {
        Vulnerabilidad existente = consultar(id);
        if (version != null) {
            comprobarVersion(existente, version);
        }
        existente.setActivos(activos);
        comprobarActivos(existente);
        return existente;
    }
    @Transactional
    public Vulnerabilidad crearDesdeDTO(VulnerabilidadDTO dto) {
        return guardarDTO(dto, false);
    }

    @Transactional
    public int importar(List<VulnerabilidadDTO> vulnerabilidades) {

        int contador = 0;

        for (VulnerabilidadDTO dto : vulnerabilidades) {
            try {
                guardarDTO(dto, true);
                contador++;
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "Error en el registro " + (contador + 1)
                                + ": " + e.getMessage());
            }
        }

        return contador;
    }
    private Vulnerabilidad guardarDTO(VulnerabilidadDTO dto, boolean importacion) {
        Vulnerabilidad vulnerabilidad = convertirDTO(dto);
        if (!importacion && !ABIERTA.equals(estadoCanonico(vulnerabilidad.getEstado()))) {
            throw new IllegalArgumentException("Las nuevas vulnerabilidades deben empezar ABIERTA");
        }
        Vulnerabilidad guardada = crear(vulnerabilidad);
        ValoracionCVSS valoracion = dto.getValoracion();
        if (valoracion != null) {
            valoracion.setVulnerabilidad(guardada);
            valoraciones.crear(valoracion);
        }
        return guardada;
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

        vulnerabilidad.setEstado(dto.getEstado() == null ? ABIERTA : dto.getEstado());
        vulnerabilidad.setFechaObjetivo(dto.getFechaObjetivo());
        vulnerabilidad.setReferencias(dto.getReferencias());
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

        vulnerabilidad.setEstado(exigirEstado(vulnerabilidad.getEstado()));
        vulnerabilidad.setReferencias(limpiarTexto(vulnerabilidad.getReferencias(), "Referencias"));
        if (vulnerabilidad.getFechaObjetivo() != null
                && vulnerabilidad.getFechaObjetivo().isBefore(vulnerabilidad.getFechaDeteccion().toLocalDate())) {
            throw new IllegalArgumentException("La fecha objetivo es anterior a la deteccion");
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

        if (activos.isEmpty()) {
            throw new IllegalArgumentException("Indica al menos un activo afectado");
        }
        vulnerabilidad.setActivos(activos);
    }
}
