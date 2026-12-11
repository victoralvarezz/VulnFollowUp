# Checklist de entrega del backend de VulnFollowUp

**11 de diciembre de 2026 · Rama Víctor**

El backend de esta entrega está implementado y pasó la suite de verificación HTTPS en una base aislada. El cierre de entrega requiere repetir la compilación limpia del código final desde la consola habitual, aplicar la nueva migración en el entorno de integración y probar ambos clientes con Álvaro. Las 25 vulnerabilidades del entorno habitual y el `BUILD SUCCESS` anterior fueron confirmados por Víctor antes de esta sesión. Las cifras de abajo corresponden a esquemas de pruebas.

## Alcance revisado

Las dos copias locales del enunciado coinciden en el informe por proveedor, el ciclo completo de remediación y el dashboard. Revisé los apartados 3–5, 8–11, 12–14 y los bloques de memoria, archivos y defensa. No encontré una ficha separada del hito de VulnFollowUp en los archivos consultados. Usé el alcance obligatorio común para decidir qué implementar. El [guion de memoria](memoria-guion.md) organiza las evidencias de los tres bloques.

| Requisito | Estado y evidencia |
| --- | --- |
| Remediación (§4, §5 y §8) | **Cumplido en el backend.** Alta abierta con activos, fecha objetivo, referencias y responsable. PATCH de estado, comentarios, evidencia textual e historial con autor y fecha. Transiciones comprobadas hasta CERRADA. |
| Dashboard (§4 y §11.1) | **Cumplido en la API.** `GET /api/dashboard/resumen` devuelve recuentos por estado y severidad. Se probó con los tres roles y se comprobó que la transición a CERRADA cambia el recuento. La interfaz queda para la integración. |
| Proveedores TIC (§8 y §11.5) | **Cumplido en el backend.** Contrato, fecha de revisión y contacto. Informe de pendientes con severidad y fecha objetivo. Regla de revisión, fichero sintético y diagrama del proceso. GET con los tres roles y escritura de proveedores reservada a ADMIN. |
| Carga inicial y filtros (§4.2 y §11.1) | **Cumplido en las pruebas del backend.** Los ficheros permiten cargar proveedores, activos y veinte vulnerabilidades con valoraciones. El lote erróneo revirtió las altas, vínculos y valoraciones. Se verificaron los cinco filtros por separado y combinados. |
| CVSS Base (§3 y §11.1) | **Implementado.** Valida métricas y forma del vector 3.1 y 4.0, rango, precisión y severidad. Ejemplos y casos inválidos comprobados. El valor Base se toma de la calculadora oficial y lo aporta el usuario. [FIRST CVSS 3.1](https://www.first.org/cvss/v3.1/specification-document) y [FIRST CVSS 4.0](https://www.first.org/cvss/v4.0/specification-document). |
| Seguridad y PSP (§9, §10 y §11.2) | **Cumplido en ejecución aislada.** HTTPS y BCrypt, tres roles, Basic o sesión, CSRF, bloqueo optimista, tarea asíncrona y proceso hijo. El guion demostró pérdida de cambios sin control y recuperación tras 409. El modo JAR empaquetado queda sin verificar. |
| Entrega común (§12–14) | **En integración.** La API, los guiones y el contrato están preparados. Faltan la ejecución con ambos clientes, evidencias visuales, memoria conjunta, entregables del equipo y publicación final. |

## Pruebas ejecutadas esta sesión

| Comprobación | Resultado observado |
| --- | --- |
| Compilación con OpenJDK 27 | Maven procesó 37 fuentes en una copia limpia y generó las clases Java 27, con versión de clase 71. La ejecución local terminó con `Cannot close compiler resources` al cerrar un JAR, el mismo problema del entorno diagnosticado antes. La API y las pruebas arrancaron con las clases de la última compilación. El `BUILD SUCCESS` previo de 33 fuentes corresponde al código anterior. |
| Migración de entrega | MariaDB aislada en el puerto 34927. Una fila de versión 3 y estado `EN_PROCESO` pasó a `PENDIENTE_REMEDIACION` con versión 4. Conservó el código, el vínculo y la valoración. La tabla de auditoría empezó vacía. |
| Seguridad bajo HTTPS | Suite en `https://127.0.0.1:18443` con confianza en certificado público de prueba. Basic devolvió 200 para los tres roles. Se comprobaron 401 sin identidad y 403 por CSRF o permiso insuficiente. La sesión dio 204 al abrir y cerrar, 200 al consultar identidad y escribir con sus cookies, 403 al reutilizar CSRF anterior al login y 401 al consultar tras salir. |
| Concurrencia y CSV | Dos PUT simultáneos de la misma versión devolvieron 200 y 409. Releer y reaplicar conservó ambos cambios. Dos informes dieron 202 y terminaron `LISTO`. Los dos procesos CSV devolvieron código 0. |
| Importación y rollback | El duplicado en el registro 20 dio 400 y se conservaron los recuentos. El lote válido añadió 20 vulnerabilidades, 20 vínculos y 20 valoraciones. En la base de regresión quedaron 25 vulnerabilidades, 26 vínculos, 25 valoraciones y 5 entradas de historial al final de todas las pruebas. |
| Carga inicial desde vacío | En otro esquema, el modo `--cargar-inicial` obtuvo 200 en las altas y la importación. SQL confirmó 2 proveedores, 3 activos, 20 vulnerabilidades, 20 vínculos y 20 valoraciones. |
| Dashboard, proveedores y remediación | Los tres roles obtuvieron 200 en ambos resúmenes. Un proveedor inexistente devolvió 404. Una vulnerabilidad con dos activos del mismo proveedor apareció una sola vez. Tras el cierre desapareció del informe de pendientes. El historial mostró el comentario, la evidencia y las transiciones. Se comprobaron 400 por transición y fecha incorrectas, 403 de VIEWER y 409 por versión obsoleta en estado y vínculos. |
| CVSS y colección | CVSS 3.1 incompleto y CVSS 4.0 desordenado dieron 400. La valoración 4.0 válida dio 200. La colección actualizada es JSON válido y los campos de secretos están vacíos. Las peticiones se ejecutaron con el guion HTTPS. |

Los dos guiones HTTPS acabaron con código 0. El [guion reproducible](../scripts/verificar-api.py), la [guía de Álvaro](integracion-alvaro.md) y el [contrato técnico](tecnica.md) recogen preparación y ejemplos.

## Archivos de esta sesión

| Área | Archivos |
| --- | --- |
| API de consulta, remediación y roles | `SecurityConfig.java`, `application.properties`, `ActivoController.java`, `DashboardController.java`, `ProveedorController.java`, `VulnerabilidadController.java`. |
| Servicios y datos de la API | `ActivoService.java`, `ConsultaResumenService.java`, `ProveedorService.java`, `ValoracionCVSSService.java`, `VulnerabilidadService.java`, `VulnerabilidadDTO.java`. |
| Persistencia | `ActivoRepository.java`, `RemediacionRepository.java`, `ValoracionCVSSRepository.java`, `VulnerabilidadRepository.java`, `Proveedor.java`, `Remediacion.java` y `Vulnerabilidad.java`. |
| Base y datos | `sql/schema.sql`, `sql/migracion-entrega-backend.sql`, `data/activos-iniciales.json`, `data/proveedores-iniciales.json` y ambos JSON de veinte vulnerabilidades. |
| Pruebas y documentación | `scripts/verificar-api.py`, colección Postman, `README.md`, `docs/integracion-alvaro.md`, `docs/tecnica.md`, `docs/memoria-guion.md` y este checklist. |

Las técnicas principales siguen la separación Controller, Service y Repository de las prácticas. La migración y el 409 reutilizan `@Version`. El historial se guarda con la edición en la misma transacción. La proyección por interfaz de Spring Data devuelve solo las columnas del resumen y está usada en una única consulta compartida. La configuración de `formLogin` añade una sesión gestionada por Spring Security y renueva CSRF al autenticarse. Son los dos detalles añadidos que conviene explicar aparte en la defensa. [Persistencia de autenticación en Spring Security](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html).

## Qué hacer al volver

1. Compila el código final con Java 27 en la consola donde funcionó la compilación anterior. Comprueba módulo, número de ficheros y salida de Maven antes de capturar la evidencia. Hazlo en una copia limpia si tu `target/` guarda pruebas que quieras conservar.
2. En un esquema de integración, verifica que `version` existe y aplica una vez `sql/migracion-entrega-backend.sql`. Comprueba los recuentos antes y después y reinicia la API con la versión nueva. En una instalación vacía usa `sql/schema.sql`.
3. Integra los clientes según [el contrato para Álvaro](integracion-alvaro.md). Desde ambos clientes verifica HTTPS, sesión o Basic, recuperación ante 409 y carga del dashboard, el detalle y el informe de proveedor.
4. Completa las capturas, la atribución individual y la declaración de IA con el [guion de memoria](memoria-guion.md). Contrasta cualquier requisito particular del hito facilitado por el centro antes de la entrega.

## Cierre de la sesión

Se verificaron cero transacciones activas en la instancia aislada antes de detener MariaDB. El backend de prueba también se detuvo y los puertos de ambas instancias de prueba quedaron cerrados. No había una operación de Git en curso. Los cambios quedaron guardados en la rama `Víctor`. La revisión estática del árbol de trabajo y del índice no detectó secretos con los patrones comprobados.

El equipo quedó encendido. La sesión de Windows seguía activa con IntelliJ, Word y el Bloc de notas abiertos y no pude confirmar el estado de guardado de esos documentos.
