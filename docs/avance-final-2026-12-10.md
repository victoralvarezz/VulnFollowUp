# Avance final de VulnFollowUp · 10 de diciembre de 2026

La rama `Víctor` conserva la API de la primera sesión y las pruebas ya registradas. En esta revisión se verificó la migración con datos previos, se añadieron pruebas sobre esos datos, se aisló el fallo de Maven y se comparó la implementación con el enunciado. Los resultados nuevos y la evidencia anterior se indican por separado.

## Resultados de esta sesión

| Comprobación | Resultado observado |
| --- | --- |
| Compilación desde cero con Maven y JDK 27 | Ejecuté `compile` en una copia sin clases previas, con OpenJDK 27 y una copia local de la caché. Maven procesó 33 fuentes y generó las clases. El comando acabó con error al cerrar un JAR en `javac`, por lo que la compilación limpia sigue abierta. |
| Diagnóstico del fallo | Una prueba Java mínima confirmó que el JAR y una copia eran legibles. `Path.toRealPath()` lanzó `AccessDeniedException` en el JAR de la caché, la copia del proyecto, una copia nueva bajo el directorio temporal y la propia carpeta de pruebas. El JDK usa esa operación al cerrar el sistema de archivos ZIP del JAR. |
| Empaquetado | Los objetivos `jar:jar spring-boot:repackage` se detuvieron en `jar:jar` porque la caché offline carecía de dependencias del complemento. La ejecución de informes desde un JAR ejecutable sigue sin verificar. |
| Migración de un esquema anterior | En MariaDB 10.4.32 en loopback y puerto 34927, creé un esquema nuevo con el DDL anterior a la columna `version` y la carga inicial. Apliqué el SQL exacto de la migración. La vulnerabilidad, su vínculo con el activo y su valoración conservaron los mismos datos. La columna quedó como `BIGINT NOT NULL DEFAULT 0`. La fila previa y un alta SQL posterior obtuvieron versión 0. |
| Uso de la fila migrada desde la API | Con las clases generadas por JDK 27, Spring arrancó por HTTPS en el puerto aislado 18443. El GET devolvió la fila previa con versión 0 y su activo. El PUT con ANALYST devolvió 200, cambió el responsable e incrementó `version` a 1. Confirmé el valor con SQL. |
| Permisos adicionales | ANALYST obtuvo 200 al crear un activo vinculado a un proveedor y al añadir una valoración CVSS. VIEWER obtuvo 403 en las dos escrituras con CSRF. |
| Integridad referencial | La baja del proveedor referenciado, intentada con ADMIN y CSRF válido, devolvió 409. Confirmé con SQL que el proveedor seguía presente. |

La verificación HTTPS nueva terminó con código 0, con cuentas sintéticas y TLS verificado contra el certificado público temporal. La instancia aislada se detuvo y conservó los datos de prueba. El fallo de Maven quedó localizado en la resolución de rutas por el JDK en este entorno. El módulo ZIP que usa `javac` explica por qué las clases se generan y el comando finalmente falla. [Documentación del compilador de Java](https://docs.oracle.com/en/java/javase/26/docs/api/jdk.compiler/module-summary.html).

## Evidencia para la memoria

Estas pruebas corresponden a la ejecución anterior ya documentada. [Informe con resultados y registro de los trabajos](avance-codex-2026-12-10.md).

| Tema | Evidencia medida |
| --- | --- |
| HTTPS, roles y CSRF | Login y obtención de CSRF 200 con ADMIN, ANALYST y VIEWER. Lectura anónima 401. Alta ADMIN y ANALYST 200. VIEWER con par válido, encabezado ausente, encabezado incorrecto y cookie ausente devolvieron 403 en sus casos. En proveedores, GET 200 para los tres roles, POST y PUT 200 para ADMIN y 403 para los otros dos. |
| Filtros | Funcionaron estado, responsable, activo, severidad y ambos límites de puntuación por separado y combinados. Crítica con máximo 5 devolvió una lista vacía aunque la vulnerabilidad tenía una segunda valoración de 4,5. Rango invertido y otros valores inválidos devolvieron 400. |
| Edición simultánea | La simulación sin control de versión perdió un cambio. En la API real dos PUT con la misma versión devolvieron 200 y 409. La relectura y reaplicación conservaron las dos ediciones. El PUT sin versión devolvió 400. |
| Informe en segundo plano | Dos solicitudes aceptadas con 202 se completaron en dos hilos. Cada proceso hijo salió con código 0 y devolvió un CSV con 24 pendientes y 1 crítica pendiente. VIEWER recibió 403 al solicitar y otro usuario recibió 404 al consultar un informe ajeno. La invocación directa del hijo con recuentos incoherentes devolvió código 2. |
| Importación y validación | El lote erróneo devolvió 400 en el registro 20. Las filas y vínculos coincidieron con los de antes. El lote válido devolvió 20 y se comprobaron las veinte altas con sus vínculos. La base aislada acabó con 24 vulnerabilidades y 24 vínculos. Fecha vacía, JSON mal formado, código duplicado y severidad incoherente devolvieron 400 en sus casos. |

## Cobertura del enunciado y pendientes

Revisé los apartados 3, 4, 5, 8–11, 12 y 13 de `Proyecto_Intermodular_2DAM_VulnFollowUp (1).pdf`. El inventario se refiere a esta rama. Los entregables del equipo que estén en otras ramas o fuera del repositorio quedan por contrastar.

| Área | Cubierto en esta rama | Pendiente o parcial |
| --- | --- | --- |
| Filtros y consulta (§4, §8, §11.1) | Cinco filtros combinados, función de listado y detalle, y valoraciones consultables. | Agregaciones y endpoint del dashboard por estado y severidad. El detalle de la vulnerabilidad y la valoración se consultan por separado. Faltan referencias en el detalle y verificar qué filtros necesita el listado de activos. |
| Remediación (§4, §4.1, §5, §8, §11.1) | Edición y asignación de responsable con control de versión. Asociación N:M con activos. | Ajustar el catálogo al ciclo `ABIERTA`, `PENDIENTE DE REMEDIACIÓN`, `RESUELTA`, `CERRADA`. La API actual usa `EN_PROCESO` y carece de `CERRADA`. Faltan cambio de estado limitado para el móvil, fecha objetivo, comentarios, evidencias, auditoría y priorización operativa. El alta permite omitir los activos y usar otros estados admitidos, mientras el caso de uso pide activo afectado y alta abierta. |
| CVSS y datos iniciales (§3, §4.2, §11.1) | Guarda valoraciones 3.1 y 4.0, valida el prefijo del vector, el rango, la precisión y la severidad de la nota. La carga de 20 vulnerabilidades es transaccional. | Los JSON de vulnerabilidades carecen de versión CVSS, vector y puntuación por registro. Falta integrar esos datos en la carga y preparar el fichero de varios activos. La comprobación de coherencia del vector va por prefijo y severidad. Falta acordar cómo validar los campos Base y la puntuación obtenida de la calculadora. El enunciado permite la calculadora oficial. |
| Concurrencia y procesos (§9, §11.2) | La vulnerabilidad es el recurso compartido. Hay prueba de pérdida de cambios y de edición protegida, informes CSV asíncronos, proceso hijo y gestión de errores. | El guion anterior cubre edición completa. El PUT separado de activos no recibe versión del cliente. Quedan por probar saturación, caducidad y ejecución desde JAR empaquetado. |
| Seguridad (§4, §8, §10, §11.2) | Tres roles verificados en el servidor. BCrypt, HTTPS, CSRF, validación de entradas y configuración externa. | El §11.2 pide autenticación por token o sesión. La API actual usa Basic en cada petición y `GET /api/auth/login`; el token CSRF protege escrituras. Confirmar con el profesorado si admite este flujo. Incorporar el modelo de amenazas a la memoria y comprobar el acceso seguro desde ambos clientes. |
| Proveedores TIC (§5, §8, §11.5) | CRUD con autorización, vinculación a activos y conflicto de clave foránea comprobado. | Contrato, fecha de revisión y contacto. Faltan regla de negocio, informe de pendientes por proveedor con severidad y fecha objetivo, fichero de prueba JSON/CSV y diagrama del proceso. |
| Clientes y entrega (§11.3–§11.10, §12–§13) | Backend, scripts, colección Postman, documentación técnica y guía de integración. | Confirmar SPA/escritorio y Android en la entrega común. Verificar dashboard y empaquetado del cliente principal, caché móvil, APK y pruebas desde emulador. Reunir memoria PDF, evidencias y vídeo, README inglés con autores, declaración de IA y entregables de Inglés, IPE II, Digitalización y Sostenibilidad. |

Para el modelo de amenazas, los datos protegidos son las vulnerabilidades, los activos, los proveedores y las cuentas. Los casos que se pueden explicar en la defensa son la lectura sin credenciales, la escritura de un rol de consulta, una escritura web sin el par CSRF y una actualización basada en una copia obsoleta. Las pruebas ejercitaron los controles correspondientes.

## Integración y verificación

La [guía para Álvaro](integracion-alvaro.md) incluye rutas, respuestas, ejemplos JSON y el flujo de relectura tras un 409. El [contrato técnico](tecnica.md) amplía la colección y la importación.

Para una instalación nueva usa `schema.sql`. En una instalación anterior, selecciona el esquema correspondiente y comprueba primero si tiene la columna. El SQL de migración se ejecuta una vez cuando esa consulta no devuelve filas. Antes de pasar de desarrollo a integración, selecciona una base separada de la habitual.

```sql
SHOW COLUMNS FROM vulnerabilidades LIKE 'version';
```

Para verificar la compilación normal en Windows, ejecuta desde la raíz con un JDK 27 configurado. Si utilizas Maven desde IntelliJ, puedes seleccionar el ejecutable Maven instalado por el IDE.

```powershell
$env:JAVA_HOME = 'C:/Users/HP/.jdks/openjdk-27'
$maven = 'C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.3/plugins/maven-plugin/lib/maven3/bin/mvn.cmd'
& $maven -v
& $maven compile
```

El guion `python -u scripts/verificar-api.py` requiere la base aislada recién sembrada, tres cuentas de prueba y el certificado público de confianza. Las variables y el procedimiento figuran en el [informe anterior](avance-codex-2026-12-10.md#verificación).

## Archivos y secretos

- `docs/integracion-alvaro.md` reúne el contrato de integración para los clientes. Este archivo recoge el estado de entrega y las pruebas.
- `README.md` corrige la URL de arranque, las variables TLS y la diferencia entre instalación nueva y migración.
- `.gitignore` añade formatos de material criptográfico que se guardan fuera del repositorio.
- Se revisaron los archivos actuales candidatos a Git, el índice y los 11 commits accesibles desde el `HEAD` local. El escaneo buscó claves privadas, almacenes sensibles, contraseñas literales, hashes BCrypt fijos y formatos habituales de token. También comprobó las variables de credenciales y CSRF de Postman. No aparecieron coincidencias. Fue una revisión estática del contenido local.
- La utilidad manual `GenerarUsuariosPrueba` imprime una contraseña temporal al ejecutarla. Se mantiene como código de aprovisionamiento local. Su salida debe quedar fuera de capturas, logs y Git.

## Técnicas y materiales de clase

- El **Manual Técnico de Concurrencia HTTP en Spring Boot**, apartados del DTO y bloqueo optimista, confirma el uso de `record`, `@Transactional` y `@Version`, el conflicto 409 y una migración `BIGINT NOT NULL DEFAULT 0` del mismo tipo. El **Dossier HTTPS Spring Boot** confirma TLS con OpenSSL y PKCS12. El enunciado de PSP pide `ExecutorService` o hilos y `ProcessBuilder`. El [plan de implementación](plan-implementacion.md#referencias-de-aula-consultadas) recoge las demás prácticas empleadas.
- **Sin referencia directa encontrada para este ajuste de CSRF.** `NullAuthenticatedSessionStrategy` evita que la autenticación Basic de cada petición renueve la cookie esperada por el cliente. Se mantiene el filtro y su token enmascarado. `SameSite=Strict` limita el envío de la cookie desde otros sitios y `Cache-Control: no-store` evita almacenar la respuesta con el token.
- **Decisiones de implementación.** UUID identifica cada informe. Guardar los resultados un tiempo limitado evita acumularlos. La transacción de lectura repetible mantiene los dos recuentos del CSV en una misma vista. En el guion, la barrera de Python hace que dos peticiones comiencen la edición desde la misma copia.
- Esta sesión añadió documentación y reglas de exclusión de archivos. Las comprobaciones auxiliares de Windows y MariaDB se quedaron en el área de trabajo temporal.
