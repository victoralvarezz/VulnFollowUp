# Documentación técnica de VulnFollowUp

## Funcionalidades

La API registra vulnerabilidades, activos, proveedores y valoraciones CVSS. Convive con los ejemplos JDBC iniciales (`ConexionBD`, `ProveedorDAO`, `VulnerabilidadDAO` y `PruebaConexion`).

| Ruta | Operaciones declaradas |
| --- | --- |
| `/api/proveedores` | Listar y crear. Actualizar y eliminar con `/{id}`. |
| `/api/activos` | Listar y crear. Actualizar y eliminar con `/{id}`. El proveedor es opcional. |
| `/api/vulnerabilidades` | Listar con filtros opcionales y crear. Consultar, actualizar y eliminar con `/{id}`. El código debe ser único. |
| `/api/vulnerabilidades/{id}/activos` | Sustituir mediante `PUT` los activos vinculados. |
| `/api/vulnerabilidades/{id}/estado`, `/api/vulnerabilidades/{id}/remediacion` | Cambiar estado con PATCH y consultar o añadir anotaciones mediante GET o POST. |
| `/api/vulnerabilidades/{id}/valoraciones` | Consultar o crear las valoraciones de un detalle. |
| `/api/vulnerabilidades/importar` | Importar una lista JSON mediante `POST`. Devuelve la cantidad importada. |
| `/api/valoraciones` | Listar y crear. Actualizar y eliminar con `/{id}`. |
| `/api/auth/login`, `/api/auth/csrf`, `/api/auth/logout` | Consultar la identidad, iniciar o cerrar sesión y obtener CSRF. |
| `/api/informes` | Solicitar un resumen CSV en segundo plano mediante `POST`. Consultar estado y resultado en `GET /api/informes/{id}`. |
| `/api/dashboard/resumen`, `/api/proveedores/{id}/informe` | Consultar recuentos generales y vulnerabilidades pendientes por proveedor mediante GET. |

Los listados usan `GET`, las altas `POST`, las actualizaciones `PUT` y las bajas `DELETE`. El servicio CVSS comprueba la versión, el prefijo del vector, el rango de puntuación de 0 a 10, la precisión de un decimal y la severidad correspondiente a la puntuación proporcionada.

La configuración admite HTTP Basic o sesión y consulta las cuentas de la tabla `usuarios` mediante JPA. BCrypt permite comprobar la contraseña con el hash. Los tres roles pueden consultar. `ADMIN` puede modificar todos los recursos de negocio. `ANALYST` puede modificar activos, vulnerabilidades y valoraciones. Las escrituras requieren el token CSRF y su cookie. El [contrato para clientes](integracion-alvaro.md) incluye el inicio de sesión.

## Autenticación para los clientes

1. Envía Basic Auth en cada petición HTTPS. `GET /api/auth/login` devuelve `username` y `rol`.
2. Llama a `GET /api/auth/csrf`. Conserva `XSRF-TOKEN` en el gestor de cookies y lee `token` y `headerName` de la respuesta JSON. El encabezado se llama `X-XSRF-TOKEN`.
3. Envía el valor enmascarado del JSON en ese encabezado al hacer POST, PUT o DELETE. El cliente enviará la cookie por separado. Repite el GET si cambias de host, caduca la cookie o la eliminas.

La cookie es `HttpOnly`, `Secure` por HTTPS y `SameSite=Strict`. La respuesta del token lleva `Cache-Control: no-store`. Un GET privado sin Basic Auth recibe 401. Una escritura con el par CSRF ausente o inválido recibe 403. Con el par válido, una operación fuera del rol también recibe 403.

## Filtros de vulnerabilidades

```http
GET /api/vulnerabilidades?estado=ABIERTA&responsable=Equipo%20de%20sistemas&activoId=1&severidad=CRITICA&puntuacionMin=9.0&puntuacionMax=10.0
```

| Parámetro | Valores |
| --- | --- |
| `estado` | `ABIERTA`, `PENDIENTE_REMEDIACION`, `RESUELTA`, `CERRADA`. Se acepta `EN_PROCESO` como alias de filtro. |
| `responsable` | Nombre completo obtenido de los datos. |
| `activoId` | Entero positivo. |
| `severidad` | `NINGUNA`, `BAJA`, `MEDIA`, `ALTA`, `CRITICA`. |
| `puntuacionMin`, `puntuacionMax` | Decimales de 0 a 10, con extremos inclusivos. Cada uno se puede enviar por separado. |

Se aplican todos los filtros recibidos. Una misma valoración debe cumplir todos los criterios CVSS. La respuesta es una lista JSON. Si el filtro es válido y no hay coincidencias, devuelve 200 con `[]`. Los valores inválidos reciben 400.

## Editar una vulnerabilidad

Obtén la fila con `GET /api/vulnerabilidades/{id}` o del listado. Usa su `version` en `PUT /api/vulnerabilidades/{id}` junto con los demás campos editables.

```json
{
  "id": 1,
  "codigo": "VUL-001",
  "titulo": "Software desactualizado",
  "descripcion": "Actualización pendiente",
  "fechaDeteccion": "2026-11-11",
  "estado": "PENDIENTE_REMEDIACION",
  "responsable": "Equipo de sistemas",
  "version": 0
}
```

El PUT devuelve 200 con la fila y su versión actual. La omisión de `version` devuelve 400. La consulta o actualización de una fila inexistente devuelve 404. Si otra petición ha modificado la fila, el PUT devuelve 409. Vuelve a leerla y aplica el cambio a esa copia tras comprobar qué cambió. El POST y el JSON de importación se siguen enviando sin versión. El PUT de activos sigue recibiendo una lista de objetos con `id`.

Las bases instaladas antes del cierre necesitan [la migración de entrega](../sql/migracion-entrega-backend.sql). Esta presupone que ya se aplicó [la migración de versión](../sql/migracion-version-vulnerabilidades.sql). Las instalaciones nuevas incluyen todas las columnas en `schema.sql`.

## Informes CSV

`POST /api/informes` requiere ADMIN o ANALYST y CSRF. Devuelve 202 con `Location: /api/informes/{id}` y un cuerpo como este.

```json
{"id":"351d1092-7f38-47f0-bddf-400bbc40726d","estado":"EN_COLA","csv":null,"error":null}
```

Consulta la ruta de `Location` con el mismo usuario. El estado pasa por `EN_COLA`, `PROCESANDO` y `LISTO` o `ERROR`. En `LISTO`, el campo `csv` contiene las columnas `indicador,total` y las filas `pendientes` y `criticas_pendientes`. Se considera pendiente una vulnerabilidad `ABIERTA` o `PENDIENTE_REMEDIACION`. Una vulnerabilidad se cuenta una sola vez aunque tenga varias valoraciones críticas. En `ERROR`, el campo `error` explica el fallo.

Los informes se guardan en memoria durante 15 minutos después de finalizar. Un ID inexistente, caducado o de otro usuario devuelve 404. El POST devuelve 503 si la cola o la capacidad de informes está llena.

## Colección Postman y comprobación con HTTPS

Importa [la colección](VulnFollowUp.postman_collection.json), activa un entorno local y configura `baseUrl` y las variables `adminUsuario`, `adminPassword`, `analystUsuario`, `analystPassword`, `viewerUsuario` y `viewerPassword` con las cuentas de prueba. Confía en el certificado **público** local en Postman y mantén la verificación TLS activada.

Ejecuta **Identidad** antes de las escrituras. Cada GET de CSRF guarda el valor en el entorno activo. Para **Importación**, pega el último objeto del lote de error en `registroDuplicadoJson` y los contenidos completos de ambos archivos en `loteErrorJson` y `loteJson`. Termina ejecutando las peticiones de esa carpeta en orden sobre una base de pruebas recién sembrada. Los valores del entorno son locales y la colección se entrega con los campos de credenciales y tokens vacíos.

El alta de proveedor usa un cuerpo como `{"id":0,"nombre":"Proveedor Postman","servicio":"Soporte","criticidad":"ALTA"}`. El servidor asigna el ID definitivo. ADMIN puede crear y editar proveedores. Los otros dos roles pueden consultarlos.

## Arquitectura

```mermaid
flowchart LR
    Cliente["Cliente HTTP"] --> Seguridad["Spring Security"]
    Seguridad --> Controlador["Controladores REST"]
    Seguridad --> Usuario["UsuarioService"]
    Usuario --> Repositorio["Repositorios Spring Data JPA"]
    Controlador --> Servicio["Servicios de negocio"]
    Servicio --> Repositorio
    Repositorio --> Base[("MariaDB")]
    JDBC["Ejemplos y DAO JDBC"] --> Base
```

El controlador recibe la petición. El servicio aplica las reglas de negocio y llama a los repositorios. JPA traduce las operaciones de las entidades a la base de datos. Para el alta y la importación de vulnerabilidades, el DTO recibe los identificadores de activos y el servicio los convierte en relaciones con activos existentes.

## Entidades

```mermaid
erDiagram
    PROVEEDORES o|--o{ ACTIVOS : presta_servicio
    VULNERABILIDADES ||--o{ VULNERABILIDAD_ACTIVO : contiene
    ACTIVOS ||--o{ VULNERABILIDAD_ACTIVO : participa
    VULNERABILIDADES ||--o{ VALORACIONES_CVSS : recibe

    PROVEEDORES {
        int id PK
        string nombre
    }
    ACTIVOS {
        int id PK
        int proveedor_id FK
        string nombre
    }
    VULNERABILIDADES {
        int id PK
        string codigo UK
        string estado
    }
    VULNERABILIDAD_ACTIVO {
        int vulnerabilidad_id PK, FK
        int activo_id PK, FK
    }
    VALORACIONES_CVSS {
        int id PK
        int vulnerabilidad_id FK
        string version
        decimal puntuacion
    }
    USUARIOS {
        int id PK
        string username UK
        string password_hash
        string rol
    }
```

El diagrama muestra las claves y los campos principales. La tabla intermedia materializa la relación de muchos a muchos y su clave compuesta evita repetir una pareja. Un activo puede carecer de proveedor. Cada valoración pertenece a una vulnerabilidad. `usuarios` es independiente de las tablas de negocio.

## Casos de uso

```mermaid
flowchart LR
    Admin["ADMIN"]
    Analyst["ANALYST"]
    Viewer["VIEWER"]
    subgraph API["API VulnFollowUp"]
        Usuario(["Consultar identidad y token CSRF"])
        Lectura(["Consultar proveedores, activos, vulnerabilidades y CVSS"])
        Proveedores(["Gestionar proveedores"])
        Gestion(["Gestionar activos, vulnerabilidades y CVSS"])
        Vincular(["Vincular activos a una vulnerabilidad"])
        Importar(["Importar vulnerabilidades desde JSON"])
    end
    Admin --> Usuario
    Admin --> Lectura
    Admin --> Proveedores
    Admin --> Gestion
    Admin --> Vincular
    Admin --> Importar
    Analyst --> Usuario
    Analyst --> Lectura
    Analyst --> Gestion
    Analyst --> Vincular
    Analyst --> Importar
    Viewer --> Usuario
    Viewer --> Lectura
```

## Importación y rollback reproducibles

El endpoint recibe una lista de objetos con `codigo`, `titulo`, `descripcion`, `fechaDeteccion`, `estado`, `responsable` y `activosIds`. Cada fila requiere al menos un activo. La fecha usa el formato `AAAA-MM-DD`. La carga admite el catálogo completo para conservar estados históricos. Los objetos pueden incluir `fechaObjetivo`, `referencias` y `valoracion`.

Usa una instancia desechable y apunta la aplicación al mismo esquema donde cargas los scripts. Para HTTP, usa una cuenta `ADMIN` o `ANALYST`, conserva la cookie CSRF y presenta el token en el encabezado indicado por `/api/auth/csrf`.

1. Carga `schema.sql` y `data.sql`. Comprueba que existe el activo `1` y que todavía no hay códigos `VUL-LOTE-001` a `VUL-LOTE-020`.
2. Envía solo el último objeto de `data/vulnerabilidades_20_error.json` a `POST /api/vulnerabilidades`. Así se prepara el código `VUL-IMPORT-001` que causará el duplicado. Anota los totales de vulnerabilidades y de filas de `vulnerabilidad_activo` después del alta.
3. Envía el archivo de error completo a `POST /api/vulnerabilidades/importar` como `application/json`. Se espera un HTTP 400 con `Error en el registro 20: El codigo ya existe`.
4. Comprueba que siguen los mismos totales y que el registro previo `VUL-IMPORT-001` sigue presente. No debe aparecer ningún código `VUL-LOTE-001` a `VUL-LOTE-019`.
5. Envía `data/vulnerabilidades_20.json` a la misma ruta. Se espera HTTP 200 con `20`. Comprueba los veinte códigos y sus vínculos al activo `1`.
6. Si repites el archivo válido sobre el mismo estado, se espera un duplicado en el registro 1 y los mismos totales.

Para cargar los ficheros de proveedores, activos y vulnerabilidades de principio a fin, arranca la API aislada con solo `schema.sql` y tres cuentas de prueba preparadas. Ejecuta `python -u scripts/verificar-api.py --cargar-inicial` con las variables de entorno del guion. El modo de carga exige una base vacía de datos de negocio, en un puerto distinto de 8443, y enlaza las filas con los IDs que devuelve la API. Para ejecutar la suite de verificación sin ese argumento, prepara otra base con `schema.sql` y `data.sql`.

La transacción cubre la llamada a `VulnerabilidadService.importar`. Una `IllegalArgumentException` sale del servicio, provoca el rollback y después se convierte en HTTP 400 mediante `GestorErrores`. En una base limpia, el archivo de error también puede importarse correctamente. Si se prueba después del lote válido, fallará en el primer código común y se perderá la comprobación de rollback tras procesar 19 registros.
