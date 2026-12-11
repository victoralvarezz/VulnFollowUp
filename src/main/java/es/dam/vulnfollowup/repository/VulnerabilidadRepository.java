package es.dam.vulnfollowup.repository;

import es.dam.vulnfollowup.model.Vulnerabilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface VulnerabilidadRepository extends JpaRepository<Vulnerabilidad, Integer> {
    boolean existsByCodigoAndIdNot(String codigo, int id);
    boolean existsByCodigo(String codigo);

    long countByEstadoIn(Collection<String> estados);

    @Query("""
            SELECT COUNT(v) FROM Vulnerabilidad v
            WHERE v.estado IN :estados
              AND EXISTS (SELECT cv.id FROM ValoracionCVSS cv
                          WHERE cv.vulnerabilidad = v AND cv.severidad = 'CRITICA')
            """)
    long contarCriticas(@Param("estados") Collection<String> estados);

    interface FilaResumen {
        int getId();
        String getCodigo();
        String getTitulo();
        String getEstado();
        String getResponsable();
        LocalDate getFechaObjetivo();
        BigDecimal getPuntuacion();
    }

    @Query("""
            SELECT v.id AS id, v.codigo AS codigo, v.titulo AS titulo, v.estado AS estado,
                   v.responsable AS responsable, v.fechaObjetivo AS fechaObjetivo,
                   MAX(cv.puntuacion) AS puntuacion
            FROM Vulnerabilidad v LEFT JOIN ValoracionCVSS cv ON cv.vulnerabilidad = v
            WHERE (:proveedorId IS NULL OR EXISTS (
                       SELECT va.id FROM Vulnerabilidad va JOIN va.activos a
                       WHERE va.id = v.id AND a.proveedor.id = :proveedorId))
              AND (:soloPendientes = false OR v.estado IN :pendientes)
            GROUP BY v.id, v.codigo, v.titulo, v.estado, v.responsable, v.fechaObjetivo
            ORDER BY MAX(cv.puntuacion) DESC, v.id
            """)
    List<FilaResumen> resumen(@Param("proveedorId") Integer proveedorId,
                              @Param("soloPendientes") boolean soloPendientes,
                              @Param("pendientes") Collection<String> pendientes);

    @Query("""
            SELECT v FROM Vulnerabilidad v
            WHERE (:estado IS NULL OR v.estado = :estado
                   OR (:estado = 'PENDIENTE_REMEDIACION' AND v.estado = 'EN_PROCESO'))
              AND (:responsable IS NULL OR v.responsable = :responsable)
              AND (:activoId IS NULL OR EXISTS (
                  SELECT va.id FROM Vulnerabilidad va JOIN va.activos a
                  WHERE va.id = v.id AND a.id = :activoId))
              AND ((:severidad IS NULL AND :minimo IS NULL AND :maximo IS NULL)
                   OR EXISTS (
                       SELECT cv.id FROM ValoracionCVSS cv
                       WHERE cv.vulnerabilidad = v
                         AND (:severidad IS NULL OR cv.severidad = :severidad)
                         AND (:minimo IS NULL OR cv.puntuacion >= :minimo)
                         AND (:maximo IS NULL OR cv.puntuacion <= :maximo)))
            ORDER BY v.id
            """)
    List<Vulnerabilidad> filtrar(
            @Param("estado") String estado,
            @Param("responsable") String responsable,
            @Param("activoId") Integer activoId,
            @Param("severidad") String severidad,
            @Param("minimo") BigDecimal minimo,
            @Param("maximo") BigDecimal maximo);
}
