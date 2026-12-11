# Plan de implementación de VulnFollowUp

Propuestas para la rama `Víctor`, a partir del [informe de revisión](informe-revision-2026-12-10.md). Los comandos, rutas nuevas y resultados esperados de este documento quedan pendientes de ejecución.

## 1. HTTPS y certificado de desarrollo

La práctica de HTTPS usa un certificado autofirmado para `localhost`, un almacén PKCS12 y el certificado público como confianza local de Postman. Mantener el servicio en loopback. Crear los archivos en una carpeta de desarrollo fuera del repositorio. Antes de ejecutar, situarse en esa carpeta y usar OpenSSL disponible en el entorno de clase.

```powershell
openssl req -x509 -newkey rsa:2048 -sha256 -days 365 -nodes -keyout localhost.key -out localhost.crt -subj "/CN=localhost" -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"
openssl pkcs12 -export -in localhost.crt -inkey localhost.key -out localhost.p12 -name springboot
openssl x509 -in localhost.crt -noout -subject -dates -ext subjectAltName
```

OpenSSL pide la contraseña del almacén al exportar. `localhost.key` y `localhost.p12` contienen material privado. `localhost.crt` es el archivo público que se añade en **CA certificates** de Postman, con la verificación SSL activada. La contraseña se define en el entorno de arranque y se omite de capturas y exportaciones.

**Archivo previsto** — `src/main/resources/application.properties`. Para el primer arranque local, aplicar estas propiedades. Dar a `VULNFOLLOWUP_SSL_KEYSTORE` una URL de archivo absoluta, por ejemplo `file:/C:/ruta-local/localhost.p12`.

```properties
server.address=127.0.0.1
server.port=8443
server.ssl.enabled=true
server.ssl.key-store=${VULNFOLLOWUP_SSL_KEYSTORE}
server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}
server.ssl.key-store-type=PKCS12
server.ssl.key-alias=springboot
server.ssl.protocol=TLS
```

La memoria de clase externaliza estos mismos valores mediante `infraestructura.xml`, su XSD, `XMLConfigurationLoader` y `XMLEnvironmentPostProcessor` registrado en `META-INF/spring.factories`. Si la entrega exige reproducir esa variante, trasladar los valores al XML externo y reutilizar el cargador de clase validando primero el XSD. Conservar los secretos en los archivos externos que lea el cargador. El paso anterior permite verificar TLS con las propiedades del dossier y la configuración externa por variables que ya usa el proyecto.

**Comprobación prevista** — Solicitar `https://localhost:8443/api/proveedores` con una cuenta de prueba y el certificado público de confianza. Comprobar el nombre, las fechas, el arranque en el puerto HTTPS y el rechazo de la conexión a `http://localhost:8080` si ningún otro servicio ocupa ese puerto. `SecurityConfig.java` puede mantenerse para este paso. TLS protege el transporte. Spring Security sigue controlando identidad, roles y CSRF.

## 2. Colección de Postman por rol y CSRF

Crear una colección local con las carpetas `Identidad`, `Permisos` y `CSRF`. Configurar `baseUrl` como `https://localhost:8443`. Usar tres cuentas de una base de pruebas aislada, con credenciales en variables locales de Postman. No exportar credenciales, cookies ni tokens. Para las rutas privadas elegir **Basic Auth** en cada petición o heredarlo de la carpeta del rol. Para la prueba pública seleccionar expresamente **No Auth**.

1. Por cada rol, abrir `GET {{baseUrl}}/api/auth/login` y comprobar que el JSON devuelve la identidad y el rol esperados. Ese GET consulta la identidad de la autenticación Basic de la petición.
2. Obtener `GET {{baseUrl}}/api/auth/csrf` con ese mismo rol y ese mismo host. Conservar la cookie `XSRF-TOKEN` en el gestor de cookies de Postman. Copiar el valor `token` del JSON al encabezado cuyo nombre devuelve `headerName`, normalmente `X-XSRF-TOKEN`. El valor que se envía en el encabezado sale del JSON. La cookie se envía automáticamente. Obtener otro par si se limpia la cookie o cambia el host.
3. Reutilizar el par en el `POST`, `PUT` o `DELETE` que se quiera probar. Usar `Content-Type: application/json` cuando haya cuerpo. Para distinguir autorización de CSRF, mantener válido el par en toda prueba de rol.

| Petición | ADMIN | ANALYST | VIEWER |
| --- | --- | --- | --- |
| `GET /api/proveedores`, `/api/activos`, `/api/vulnerabilidades`, `/api/valoraciones` | 200 | 200 | 200 |
| `POST /api/proveedores`, con cookie y token válidos | 200 | 403 | 403 |
| `POST /api/vulnerabilidades`, con cookie y token válidos | 200 | 200 | 403 |
| `PUT /api/vulnerabilidades/{id}/activos`, con ID propio y par válido | 200 | 200 | 403 |
| `POST /api/vulnerabilidades`, con cookie pero sin encabezado, o con encabezado incorrecto | 403 | 403 | 403 |

- **Sin autenticación** — Ejecutar un `GET /api/vulnerabilidades` con **No Auth**. Esperar 401. Al usar un GET se comprueba la autenticación sin que intervenga la validación CSRF.
- **CSRF aislado** — Con ADMIN, usar el mismo POST válido primero sin encabezado y después con el par correcto. Esperar 403 y 200, respectivamente. Añadir un caso con encabezado y sin cookie. Al cambiar una sola condición se puede explicar por qué falla cada petición.
- **Datos de prueba** — Para proveedores usar `{"nombre":"Proveedor Postman","servicio":"Soporte","criticidad":"ALTA"}`. Para vulnerabilidades usar `{"codigo":"VUL-POSTMAN-ADMIN","titulo":"Prueba de permisos","descripcion":"Registro de la base aislada","fechaDeteccion":"2026-12-10","estado":"ABIERTA","activosIds":[1]}`. Usar un código distinto para ANALYST y comprobar antes que el activo 1 existe. Para el PUT de activos usar `[{"id":1}]`. Comprobar por GET que las altas autorizadas aparecen una sola vez y que las denegadas no dejan filas. Los POST actuales devuelven directamente una entidad, por lo que se espera 200 con el código actual.
- **Artefactos previstos** — Colección de Postman sin secretos y tabla de evidencias con rol, ruta, petición, resultado esperado y observado. Solo corregir `SecurityConfig.java` o `AuthController.java` si la ejecución identifica un desajuste. Documentar la política actual de CSRF, que permanece activa en VulnFollowUp.

## 3. Concurrencia en dos partes

**Informe en segundo plano con `ExecutorService`.** Adaptar la práctica de informes asíncronos a un resumen de vulnerabilidades críticas y pendientes. El POST propuesto `/api/informes` devuelve `202` con un ID y el GET `/api/informes/{id}` permite consultar estado o resultado. Reutilizar la cola acotada, el despachador y el pool de la práctica. El pool se declara como `ExecutorService` y se construye con `ThreadPoolExecutor`, dos trabajadores y una cola acotada. Los tamaños serán constantes con nombre. El despachador hace `take()` y luego `workers.submit(...)`. Mantener `CallerRunsPolicy` en el pool detrás del despachador para que la saturación no ejecute el informe en el hilo HTTP. La cola de entrada admite espera según la práctica. El endpoint confirma la aceptación cuando se ha encolado la solicitud.

- **Archivos previstos** — Crear `InformeController.java` para las dos rutas, `InformeService.java` para el ciclo de vida de cola y pool, y un DTO sencillo para el resultado. Usar un `ConcurrentHashMap` de ID a estado y resultado, con estados `EN_COLA`, `PROCESANDO`, `LISTO` y `ERROR`. El trabajador consulta la base a través de un servicio con su propio límite transaccional y registra el fallo con un mensaje comprensible. Detener despachador y pool al cerrar la aplicación con el mecanismo de cierre del ejemplo de clase. Autorizar la generación en `SecurityConfig.java` para ADMIN y ANALYST con una regla específica situada antes de cualquier regla más general. Verificar el permiso de consulta de los resultados según el contrato de informes.
- **Prueba prevista** — Lanzar varias solicitudes en paralelo sobre datos sintéticos. Registrar el ID de cada una, el hilo de trabajo, la secuencia de estados y los recuentos finales. Confirmar que cada ID aceptado llega a `LISTO` o `ERROR`. La entrega también pide un proceso hijo controlado mediante `ProcessBuilder`, con salida y código de retorno registrados. Tratarlo como tarea adicional de PSP y reutilizar el ejemplo de aula cuando esté identificado.

**Evitar actualizaciones perdidas.** El pool ejecuta tareas en paralelo. La protección de una fila la aporta el bloqueo optimista de la práctica de PSP. Proponer a futuro `@Version private Long version;` en `Vulnerabilidad.java` y una columna `version` en el esquema y en la migración de la base de pruebas. Incluir la versión leída en el DTO de actualización. En `VulnerabilidadService.java`, leer y comparar la versión recibida dentro de `@Transactional` antes de cambiar campos. JPA compara la versión otra vez al guardar. Traducir la versión obsoleta y el conflicto optimista a HTTP 409 en el servicio y `GestorErrores.java`.

**Prueba de defensa** — Con dos clientes que han leído la misma versión, lanzar dos modificaciones sobre el mismo ID. Esperar un éxito y un 409. Leer la versión nueva, reaplicar la segunda intención y comprobar el estado final. Mostrar con un guion repetible cómo se detecta el intento obsoleto y cómo se incorporan ambos cambios sin sobrescribir el primero.

## 4. Filtros combinados de vulnerabilidades

El enunciado pide **estado, responsable, activo, severidad y rango de puntuación**, todos combinables. Propuesta de contrato sobre la ruta existente:

```text
GET /api/vulnerabilidades?estado=ABIERTA&responsable=Equipo%20de%20sistemas&activoId=1&severidad=CRITICA&puntuacionMin=9.0&puntuacionMax=10.0
```

- **`VulnerabilidadController.java`** — Añadir seis `@RequestParam(required = false)` al GET. Usar `Integer` para `activoId` y `BigDecimal` para los límites. Mantener el listado actual cuando falten los filtros y devolver `[]` si la combinación no encuentra coincidencias.
- **`VulnerabilidadService.java`** — Normalizar espacios, validar un ID positivo, el catálogo de estados y severidades y los límites inclusivos de 0 a 10. Permitir un solo extremo del rango y devolver 400 si el mínimo supera al máximo. Usar el catálogo vigente hasta resolver la diferencia de estados con el enunciado.
- **`VulnerabilidadRepository.java`** — Añadir una consulta JPQL con `@Query` y `@Param`. Usar todas las condiciones presentes mediante `AND`. Comprobar la pertenencia al activo con una subconsulta sobre `Vulnerabilidad.activos`. Para severidad y puntuación, comprobar que **una misma valoración** cumpla los predicados. Así una valoración nunca aporta la severidad y otra la nota. La propuesta incluye una vulnerabilidad si alguna valoración cumple todos los filtros CVSS indicados. Sin filtros CVSS también aparecen las vulnerabilidades sin valoración.

```sql
SELECT v FROM Vulnerabilidad v
WHERE (:estado IS NULL OR v.estado = :estado)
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
```

**Pruebas previstas** — Listado sin parámetros, cada filtro individual y una combinación con los cinco criterios. Añadir un rango invertido, un ID no positivo, una búsqueda vacía de resultados y una vulnerabilidad con dos valoraciones que solo cumplan los filtros por separado. Acceder con VIEWER para demostrar el caso de uso de consulta.

## 5. Orden propuesto para la entrega

| Prioridad | Pendiente y criterio de cierre |
| --- | --- |
| 1 · Entorno y seguridad | Compilación limpia, instalación aislada con un único esquema de pruebas, carga inicial reproducible, HTTPS, tres roles y matriz CSRF. Guardar evidencias sin secretos. |
| 2 · Contrato REST y datos | Confirmar con el equipo las rutas del enunciado frente a las rutas actuales en español. Completar filtros, detalle y cambio de estado, fechas objetivo, comentarios y evidencias de remediación. Verificar el lote válido y el rollback tardío del lote erróneo. Documentar errores y respuestas. |
| 3 · PSP | Terminar informe en segundo plano, prueba reproducible de dos modificaciones simultáneas y proceso externo controlado. Guardar el guion y los logs de ejemplo. |
| 4 · Clientes y gestión | Cliente de escritorio o SPA, cliente Android, dashboard por severidad y estado, carga de proveedores TIC y consulta de pendientes por proveedor. Arrancar con un contrato REST acordado y demostrar ambos clientes consumiendo la misma API. Preparar instalador y APK según el enunciado. |
| 5 · Evidencias y defensa | Preparar memoria común PDF, diagramas, documentación API, pruebas y capturas sanitizadas, entregables de Inglés y del resto de módulos según la lista final. Ensayar los casos de uso antes de grabar o exponer. |

Por coordinar con la copia de entrega del equipo. Las dos copias locales del enunciado coinciden en los filtros y las pruebas de concurrencia. Una contiene una nota sobre CSV/PDF. Conviene fijar ese formato con la versión final antes de ampliar las exportaciones. Usar la tabla de los apartados 13 a 15 del enunciado para cerrar los entregables propios de cada módulo.

## Referencias de aula consultadas

- `Proyecto_Intermodular_2DAM_VulnFollowUp (1).pdf`, apartados 4, 8, 9 y 11, para alcance, filtros, proceso hijo y evidencias. Se contrastaron los puntos centrales con la otra copia local del enunciado.
- Acceso a Datos, `Dossier_HTTPS_Spring_Boot.pdf`, `DAM2_api_https_xml_victor_alvarez_revisado.docx`, `06_APIs_REST_con_Spring_Boot.pdf` y práctica de Spring Security. Certificado, PKCS12, Postman, configuración externa, `@RequestParam` y consultas de repositorio.
- PSP, `Concurrencia y Productor-Consumidor en Spring Boot.pdf` y `06_Manual_Tecnico_Concurrencia_HTTP_SpringBoot.pdf`. Pool, cola, JPQL parametrizada y bloqueo optimista. La práctica `DAM2_api_informesAsync_victor_alvarez_actualizado.docx` muestra el despacho de trabajos y la respuesta 202.
