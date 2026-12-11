package es.dam.vulnfollowup.service;

import es.dam.vulnfollowup.InformeCsv;
import es.dam.vulnfollowup.dto.InformeDTO;
import es.dam.vulnfollowup.dto.InformeDTO.Estado;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Service
public class InformeService {
    private static final Logger LOG = LoggerFactory.getLogger(InformeService.class);
    private static final int TRABAJADORES = 2;
    private static final int CAPACIDAD_COLA = 8;
    private static final int MAX_INFORMES = 100;
    private static final Duration RETENCION = Duration.ofMinutes(15);

    private final VulnerabilidadService vulnerabilidades;
    private final ConcurrentHashMap<UUID, Trabajo> trabajos = new ConcurrentHashMap<>();
    private final ExecutorService executor = new ThreadPoolExecutor(
            TRABAJADORES, TRABAJADORES, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(CAPACIDAD_COLA));

    public InformeService(VulnerabilidadService vulnerabilidades) {
        this.vulnerabilidades = vulnerabilidades;
    }

    public synchronized InformeDTO solicitar(String usuario) {
        Instant ahora = Instant.now();
        trabajos.entrySet().removeIf(entrada -> entrada.getValue().caducado(ahora));
        if (trabajos.size() >= MAX_INFORMES) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Limite de informes alcanzado");
        }

        UUID id = UUID.randomUUID();
        InformeDTO informe = new InformeDTO(id, Estado.EN_COLA, null, null);
        trabajos.put(id, new Trabajo(usuario, informe, null));
        try {
            executor.execute(() -> generar(id, usuario));
        } catch (RejectedExecutionException e) {
            trabajos.remove(id);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cola de informes llena");
        }
        return informe;
    }

    public InformeDTO consultar(UUID id, String usuario) {
        Trabajo trabajo = trabajos.get(id);
        if (trabajo == null || !trabajo.usuario().equals(usuario) || trabajo.caducado(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return trabajo.informe();
    }

    private void generar(UUID id, String usuario) {
        trabajos.put(id, new Trabajo(usuario, new InformeDTO(id, Estado.PROCESANDO, null, null), null));
        try {
            VulnerabilidadService.ResumenPendientes resumen = vulnerabilidades.resumirPendientes();
            String csv = InformeCsv.generar(resumen.pendientes(), resumen.criticasPendientes());
            terminar(id, usuario, Estado.LISTO, csv, null);
            LOG.info("Informe {} generado. Proceso CSV terminado con codigo 0", id);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            terminar(id, usuario, Estado.ERROR, null, "Generacion interrumpida");
            LOG.warn("Informe {} interrumpido", id);
        } catch (IOException e) {
            terminar(id, usuario, Estado.ERROR, null, "No se pudo generar el CSV");
            LOG.warn("Informe {}: {}", id, e.getMessage());
        } catch (RuntimeException e) {
            terminar(id, usuario, Estado.ERROR, null, "No se pudieron consultar las vulnerabilidades");
            LOG.warn("No se pudieron consultar las vulnerabilidades del informe {}", id, e);
        }
    }

    private void terminar(UUID id, String usuario, Estado estado, String csv, String error) {
        trabajos.put(id, new Trabajo(usuario, new InformeDTO(id, estado, csv, error), Instant.now().plus(RETENCION)));
    }

    @PreDestroy
    public void cerrar() {
        executor.shutdownNow();
    }

    private record Trabajo(String usuario, InformeDTO informe, Instant caducidad) {
        boolean caducado(Instant ahora) {
            return caducidad != null && !caducidad.isAfter(ahora);
        }
    }
}
