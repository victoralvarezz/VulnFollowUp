# Avance de VulnFollowUp · 10 de diciembre de 2026

Trabajo guardado en la rama `Víctor`. Las escrituras de verificación usaron MariaDB 10.4.32 en loopback, puerto 34927, con directorio de datos propio dentro de `target/`. La API de pruebas atendió en HTTPS en el puerto 18443. Se verificó el directorio de MariaDB antes de cargar datos. Se usaron cuentas sintéticas y confianza TLS en el certificado público de pruebas.

## Archivos y cambios

| Archivos | Cambio |
| --- | --- |
| `config/SecurityConfig.java`, `controller/AuthController.java`, `application.properties` | La cookie CSRF sigue vigente entre peticiones Basic. El GET entrega el token enmascarado con `Cache-Control: no-store`. Cookie HttpOnly, Secure en HTTPS y SameSite Strict. Se retiró el DEBUG temporal de Spring Security. |
| `controller/VulnerabilidadController.java`, `service/VulnerabilidadService.java`, `repository/VulnerabilidadRepository.java` | Filtros opcionales por estado, responsable, activo, severidad y rango de puntuación. La misma valoración tiene que cumplir todos los filtros CVSS. Se añadió el GET de detalle y la comprobación de la versión recibida en el PUT. |
| `model/Vulnerabilidad.java`, `sql/schema.sql`, `sql/migracion-version-vulnerabilidades.sql` | JPA incrementa la versión de una vulnerabilidad al modificarla. La migración aditiva da la versión 0 a las filas existentes. Hay que aplicarla antes de arrancar la API nueva sobre un esquema anterior. |
| `exception/GestorErrores.java` | Devuelve 400 para cuerpos o parámetros mal formados y 409 para versiones obsoletas o conflictos de integridad. |
| `controller/InformeController.java`, `service/InformeService.java`, `dto/InformeDTO.java` | El POST acepta informes y devuelve 202. Dos trabajadores consultan los datos en segundo plano. El cliente consulta el progreso y el CSV con la misma cuenta. La cola, el número de resultados y su tiempo de conservación tienen límites. |
| `InformeCsv.java`, `VulnFollowUpApplication.java` | El trabajador lanza un proceso Java con dos recuentos, recoge el CSV de la salida estándar y comprueba el código de retorno y el tiempo de ejecución. |
| `scripts/verificar-api.py` | Guion HTTPS con cuentas de prueba, casos positivos y negativos, filtros, dos ediciones concurrentes, rollback e informes. |
| `docs/tecnica.md`, `docs/VulnFollowUp.postman_collection.json`, este informe | Contrato REST para la integración, colección con variables vacías para secretos y registro del avance. |

Las rutas de los archivos Java de la tabla son relativas a `src/main/java/es/dam/vulnfollowup/`. `application.properties` está en `src/main/resources/`.

## CSRF y concurrencia

En Spring Security 7.1.2 la configuración anterior aplicaba la estrategia de sesión después de Basic Auth y volvía a emitir la cookie. En la reproducción aislada, el primer POST con un par recién obtenido llegó a las validaciones del cuerpo y devolvió 400. La respuesta renovó la cookie. Un segundo POST con el token anterior y la cookie renovada devolvió 403. La corrección usa una estrategia de sesión vacía para la renovación asociada a Basic y mantiene el filtro CSRF y el enmascaramiento XOR por defecto. El valor del JSON se envía en el encabezado y la cookie se presenta por separado. [Referencia de Spring Security](https://docs.spring.io/spring-security/reference/7.1/servlet/exploits/csrf.html).

La edición completa lleva la versión que vio el cliente. El servicio rechaza una copia anterior y JPA compara la versión otra vez al ejecutar el cambio en la base. El guion primero reproduce en memoria dos copias que se sobrescriben. Después envía dos PUT simultáneos con la misma versión y comprueba que la petición rechazada puede reaplicar su cambio tras releer la fila.

El informe usa un `ThreadPoolExecutor` de dos hilos con cola de ocho, `ConcurrentHashMap` para el estado y `synchronized` en la aceptación para coordinar el límite y el encolado. Los dos recuentos se leen en una misma transacción. El proceso hijo escribe tres líneas de tamaño fijo. Los informes finalizados se conservan quince minutos en memoria.

## Resultados confirmados

| Comprobación | Resultado |
| --- | --- |
| CSRF y autenticación por HTTPS | Login y obtención de CSRF 200 con los tres roles. Lectura anónima 401. Alta ADMIN y ANALYST 200, VIEWER 403 con su par válido. Sin encabezado, con encabezado incorrecto y sin cookie, 403. La prueba de duplicado con el token de ADMIN reutilizado llegó al servicio y devolvió 400. |
| Errores de alta | Fecha vacía, cuerpo JSON mal formado y código duplicado devolvieron 400. |
| Proveedores | GET 200 para los tres roles. Con CSRF válido, POST y PUT del ADMIN 200, y de ANALYST y VIEWER 403. El primer POST de prueba omitió el `id` y obtuvo 400. El guion y Postman incluyen `id: 0` para el alta, que el servicio sustituye por el ID generado. |
| Filtros | VIEWER obtuvo los resultados esperados por estado, responsable, activo, severidad y por cada límite de puntuación. La combinación de los cinco criterios devolvió `VUL-001`. Severidad crítica y máximo 5 devolvieron `[]` aunque la misma vulnerabilidad tenía una segunda valoración de 4,5. Los parámetros no válidos devolvieron 400. |
| Edición concurrente | La simulación sin versión perdió uno de los dos cambios. Dos PUT simultáneos con la misma versión devolvieron 200 y 409. Al releer y reaplicar, se conservaron ambos cambios y la versión subió dos veces. El PUT sin versión devolvió 400 y el GET de un ID inexistente devolvió 404. |
| Importación y rollback | El lote erróneo devolvió 400 en el registro 20. El listado y sus vínculos coincidieron con los de antes del lote. La importación válida devolvió 200 con 20 y se comprobaron las 20 vulnerabilidades nuevas y su vínculo al activo 1. La consulta SQL final confirmó 24 vulnerabilidades y 24 vínculos, contando los datos iniciales y las altas individuales de prueba. |
| Informes simultáneos | ADMIN y ANALYST obtuvieron 202. VIEWER recibió 403 al solicitar y ANALYST obtuvo 404 al consultar el informe de ADMIN. Ambos informes llegaron a `LISTO` con 24 pendientes y 1 crítica pendiente. |
| DDL | Se aplicó la migración en el esquema inicial aislado y se arrancó Spring. Se crearon otros esquemas de prueba con la columna incluida en `schema.sql`. |
| Proceso hijo, modo CSV | Al invocarlo directamente, recuentos 3 y 1 produjeron las tres líneas esperadas y retorno 0. Un recuento crítico superior al total produjo retorno 2. |
| Colección Postman | JSON analizado correctamente. La ejecución HTTP se hizo con Python. |
| Maven | La caché original rechazó varias dependencias en modo offline. Con una copia local de la caché, Maven procesó 33 fuentes y generó las clases usadas para arrancar Spring. La compilación limpia informó `AccessDeniedException` al cerrar un JAR con JDK 27 y también con JDK 21. Queda por obtener `BUILD SUCCESS` de una compilación limpia. |

Extracto del registro de los trabajos simultáneos con los identificadores omitidos.

```text
19:49:11.855 INFO [pool-2-thread-2] Informe generado. Proceso CSV terminado con codigo 0
19:49:11.855 INFO [pool-2-thread-1] Informe generado. Proceso CSV terminado con codigo 0
```

La suite HTTPS terminó con código 0. La instancia aislada se detuvo al finalizar y el esquema de pruebas conserva sus filas.

## Verificación

Desde PowerShell, usa JDK 27 con el Maven del proyecto o el incorporado en IntelliJ. Comprueba las versiones antes de compilar.

```powershell
java -version
mvn -v
mvn compile
```

Para verificar la API, inicia una instancia MariaDB aislada y carga en ella `sql/schema.sql` y `sql/data.sql`. Crea tres cuentas BCrypt de prueba en ese esquema, una por rol. En el entorno de arranque de Spring, apunta `SPRING_DATASOURCE_URL` a esa instancia y ajusta `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD`. Conserva las variables existentes del PKCS12 externo y usa un puerto alternativo.

```powershell
$env:SERVER_PORT = '18443'
mvn spring-boot:run
```

En otra consola, define `PRUEBA_ADMIN_USER`, `PRUEBA_ADMIN_PASSWORD`, `PRUEBA_ANALYST_USER`, `PRUEBA_ANALYST_PASSWORD`, `PRUEBA_VIEWER_USER` y `PRUEBA_VIEWER_PASSWORD` con las cuentas de prueba. Define `PRUEBA_CA` con la ruta del certificado público PEM. El guion usa Python 3.9 o posterior y su biblioteca estándar. Arranca cada ejecución con una base recién sembrada.

```powershell
$env:PRUEBA_BASE_URL = 'https://localhost:18443'
$env:PRUEBA_CA = 'C:/ruta-local/localhost.crt'
python -u scripts/verificar-api.py
python -m json.tool docs/VulnFollowUp.postman_collection.json > $null
```

## Técnicas empleadas

- JPQL parametrizada, `@RequestParam`, transacciones, bloqueo optimista, ejecutores, colas, sincronización y `ProcessBuilder` figuran en el plan y sus referencias de aula.
- El ajuste específico de Spring Security con `NullAuthenticatedSessionStrategy`, las opciones de cookie y `Cache-Control` amplía el ejemplo de seguridad ya implementado.
- Los `record` de Java se usan como objetos de datos inmutables y las UUID como identificadores de informe. El guion usa una barrera de Python para coordinar el inicio de los dos clientes. Son recursos adicionales frente a los enumerados en el plan.

## Revisión personal al volver

1. Repite `mvn compile` con JDK 27 en tu consola habitual y prueba la colección con tu entorno de Postman.
2. Selecciona tu esquema y aplica la migración antes de arrancar sobre una base existente. Una instalación nueva solo necesita `schema.sql`.
3. Coordina con Álvaro el envío de `version` en el PUT y la relectura tras un 409. El filtro `estado` usa el catálogo que ya acepta la API. El ciclo de remediación del enunciado incluye otros estados que requieren acuerdo sobre el catálogo y su migración.
4. Quedan fuera de la comprobación ejecutada las bajas protegidas por claves foráneas, la saturación y caducidad de la cola y la ejecución del informe desde un JAR empaquetado. El guion ejecutó el servidor desde las clases compiladas.
