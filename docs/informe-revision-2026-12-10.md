# Informe de revisión de VulnFollowUp · 10 de diciembre de 2026

## Estado inicial y alcance

La rama activa era `Víctor`, con seguimiento de `origin/Víctor`. `pom.xml` tenía cambios sin preparar. `AuthController.java` estaba añadido al índice. `GenerarUsuariosPrueba.java`, `SecurityConfig.java`, `Usuario.java`, `UsuarioRepository.java` y `UsuarioService.java` tenían una versión añadida al índice y ediciones adicionales en el árbol de trabajo. Se trabajó sobre esa rama y se conservaron el índice y las ediciones previas.

## Archivos de esta revisión

| Archivo | Cambio |
| --- | --- |
| [sql/schema.sql](../sql/schema.sql) | Añadida `usuarios` con las columnas esperadas por la entidad `Usuario`. La clave primaria es autoincremental y `username` es único para la búsqueda de una sola cuenta. |
| [README.md](../README.md) | Actualizado en inglés sencillo con las funciones de la API, los requisitos del POM y los pasos para usar una instancia aislada. |
| [docs/tecnica.md](tecnica.md) | Creados el catálogo de rutas, el procedimiento de importación y los diagramas de arquitectura, entidades y casos de uso. |
| [docs/informe-revision-2026-12-10.md](informe-revision-2026-12-10.md) | Registrados el estado inicial, las verificaciones, los errores observados y los puntos para la defensa. |

La tabla sigue el DDL de las tablas existentes. `username` y `password_hash` usan una longitud de 255 y `rol` admite hasta 20 caracteres, suficiente para los roles actuales. La comparación de usuarios sigue la intercalación insensible a mayúsculas `utf8mb4_general_ci` del esquema. El script define columnas y restricciones y deja la tabla vacía. Una tabla `usuarios` existente no se adapta automáticamente con `CREATE TABLE IF NOT EXISTS`.

## Técnicas empleadas y referencias de clase

Se usaron las mismas sentencias DDL que ya contiene el proyecto, claves primaria y única y una transacción SQL para una prueba aislada. Se documentaron las capas controlador, servicio y repositorio, el DTO de entrada, la persistencia JPA y la transacción existente con `@Transactional`. Las referencias locales consultadas fueron las prácticas de Acceso a Datos de 2.º DAM `DAM2-AD-SpringBoot-APIRest-alvarez-victor.pdf.docx` y `DAM2-AD-SpringSecurity-alvarez-victor_con_diagrama.docx`, que describen las capas, los repositorios JPA, las transacciones y la persistencia de usuarios y roles. Los diagramas se escribieron en Markdown con Mermaid. La inspección de los datos de prueba se hizo con PowerShell.

## Pruebas ejecutadas

- MariaDB 10.4.32 en una instancia desechable iniciada en otro puerto, con un directorio de datos propio dentro de `target/`. Se verificó ese directorio en el servidor antes de ejecutar SQL. Se aplicó `schema.sql` dos veces y `data.sql` una vez. Se comprobaron seis tablas, la definición efectiva de `usuarios`, cero cuentas y el activo inicial. La base configurada para el proyecto quedó fuera de estas pruebas.
- Rollback en MariaDB mediante SQL directo. Se insertó una vulnerabilidad y su vínculo y se ejecutó `ROLLBACK`. Las dos tablas pasaron de una fila a dos durante la transacción y volvieron a una tras revertirla.
- Análisis de ambos JSON. Cada archivo se pudo leer, contiene 20 códigos únicos en su propio lote y enlaza al activo 1. Los registros cumplen las comprobaciones revisadas de campos de texto, longitud, estado y fecha. El último código del archivo de error es `VUL-IMPORT-001`, ausente de `data.sql`. El fallo previsto en la posición 20 depende de insertar ese código antes de ejecutar el lote y de mantener libres los 19 anteriores.
- Verificación de herramientas. `java` en la consola corresponde a Java 8. Con el JDK 27 instalado y Maven en caché, la primera ejecución sin conexión procesó 29 fuentes y terminó con `Cannot close compiler resources` sobre el JAR de `spring-context`. Una segunda ejecución devolvió `BUILD SUCCESS` de forma incremental porque encontró las clases ya generadas. La compilación limpia queda sin verificar. El complemento para obtener el classpath tampoco pudo resolver algunas de sus dependencias sin conexión.

## Errores y puntos de revisión

| Hallazgo | Evidencia e impacto |
| --- | --- |
| Instalación inicial apunta a dos bases distintas | `sql/schema.sql`, `sql/data.sql` y `sql/consultas.sql` usan `vulnfollowup`. La aplicación apunta por defecto a `vulnfollowup_pruebas` y tiene `ddl-auto=none`. En una instalación limpia, crea las tablas en el mismo esquema al que se conecta la aplicación. |
| El archivo de error depende del estado previo | El nombre del archivo no causa un fallo. Al ejecutar primero el lote correcto, los primeros 19 códigos ya existen y el lote de error se detiene en el registro 1. La documentación indica cómo reproducir un fallo tardío. |
| Los identificadores inexistentes no se traducen explícitamente a HTTP 404 | Los servicios devuelven `null` al actualizar y `false` al borrar y los controladores devuelven esos resultados directamente. Hallazgo por lectura del código. |
| Las bajas pueden chocar con claves foráneas | Un proveedor referenciado por un activo o una vulnerabilidad con valoraciones puede quedar bloqueado por la base. El gestor actual solo traduce `IllegalArgumentException` a HTTP 400. Falta comprobar la respuesta de estas bajas por HTTP. |
| La validación de CVSS admite vectores con prefijo correcto y métricas inconsistentes | `ValoracionCVSSService` comprueba el prefijo y la coherencia entre severidad y puntuación proporcionada. La revisión de código no encontró un cálculo de puntuación a partir del vector. |
| La utilidad de altas imprime credenciales | `GenerarUsuariosPrueba` imprime la contraseña temporal y una sentencia que contiene su hash. Conviene explicar su carácter manual y evitar trasladar su salida a Git. La utilidad no se ejecutó. |

## Pendiente

Verificar una compilación limpia con JDK 27, ejecutar la importación a través de Spring y comprobar persistencia y rollback antes y después del fallo del registro 20. Quedan por probar por HTTP los roles, CSRF y los códigos de respuesta. También queda por revisar el tratamiento de identificadores inexistentes y de bajas bloqueadas. HTTPS y concurrencia quedan para su fase posterior.

## Defensa ante Silvia

1. Recorre una alta desde el controlador hasta la base. El DTO recibe identificadores sencillos. El servicio valida datos, comprueba los activos y entrega la entidad a su repositorio.
2. Dibuja la relación de muchos a muchos y explica la clave primaria compuesta de `vulnerabilidad_activo`. Una valoración pertenece a una vulnerabilidad y un activo puede carecer de proveedor.
3. Explica que la transacción rodea el lote. Al fallar el registro 20, lo que debe demostrarse es que desaparecen las 19 altas previas y sus vínculos, conservando el duplicado preparado antes de la transacción.
4. Distingue la prueba SQL realizada de la comprobación pendiente de Spring y HTTP. El paso verificable es contar vulnerabilidades y vínculos antes y después de cada operación.
5. Presenta `usuarios` como una tabla independiente. El nombre único identifica la cuenta, el rol limita acciones y BCrypt permite comprobar la contraseña usando su hash.
