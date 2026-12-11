# Integración de los clientes con VulnFollowUp

## Conexión y autenticación

Configura la URL base del backend. En el equipo donde se ejecuta Spring, el valor de desarrollo es `https://localhost:8443`. El cliente debe confiar en el certificado público de desarrollo y usar un nombre de servidor que figure en ese certificado. Para la SPA, usa el mismo origen HTTPS o un proxy del mismo origen.

El emulador Android puede alcanzar el loopback del equipo que lo ejecuta a través de `10.0.2.2`. Si usas `https://10.0.2.2:8443`, el certificado de desarrollo debe incluir esa IP como nombre alternativo y el cliente debe confiar en él. Para un dispositivo físico, prepara una URL HTTPS alcanzable desde la red de pruebas con un certificado válido para esa URL. Esta revisión verificó HTTPS desde el PC y dejó pendiente la comprobación en Android. [Red del emulador Android](https://developer.android.com/studio/run/emulator-networking-address).

1. Con HTTP Basic, envía la cuenta del usuario en cada petición. `GET /api/auth/login` comprueba la identidad y devuelve, por ejemplo, `{"username":"usuario_prueba","rol":"ANALYST"}`.
2. Antes de escribir, llama a `GET /api/auth/csrf` con esa misma configuración. Conserva la cookie `XSRF-TOKEN` con el gestor de cookies del cliente.
3. Usa el campo `token` del JSON en la cabecera indicada por `headerName`, habitualmente `X-XSRF-TOKEN`. El gestor envía la cookie automáticamente. Si la cookie se pierde, vuelve a obtener el par. Usa la misma URL base en los dos pasos.
4. Envía `Content-Type: application/json` cuando haya cuerpo. Mantén las credenciales de prueba y el certificado privado fuera de la configuración publicada del cliente.

Para iniciar sesión desde un cliente que conserva cookies, pide `GET /api/auth/csrf` sin autenticar. Envía `POST /api/auth/login` con `username` y `password` como campos `application/x-www-form-urlencoded`, más la cookie y el encabezado CSRF. Con 204, conserva `JSESSIONID` y repite el GET de CSRF porque el inicio de sesión invalida el par anterior. A partir de ahí el cliente usa la cookie de sesión para autenticarse. `POST /api/auth/logout` con CSRF válido cierra la sesión y responde 204. Las credenciales incorrectas devuelven 401 y un par CSRF inválido devuelve 403.

| Rol | Acceso actual |
| --- | --- |
| `VIEWER` | Consulta activos, vulnerabilidades, valoraciones y proveedores. |
| `ANALYST` | También crea y modifica activos, vulnerabilidades y valoraciones, importa lotes y solicita informes propios. |
| `ADMIN` | También gestiona proveedores. |

El backend aplica los permisos. En la interfaz, 401 indica que hay que revisar las credenciales. Un 403 puede indicar un permiso insuficiente o un fallo de CSRF. Una petición repetida tras recuperar el par debe conservar el control de versión y comprobar la respuesta antes de dar la operación por hecha.

## Listado y detalle

| Petición | Respuesta |
| --- | --- |
| `GET /api/vulnerabilidades` | Lista JSON con `id`, campos de la vulnerabilidad, `activos` y `version`. |
| `GET /api/vulnerabilidades/{id}` | Una vulnerabilidad. Un ID inexistente devuelve 404. |
| `GET /api/activos?proveedorId=1` | Lista de activos de ese proveedor. Sin el parámetro devuelve todos. |
| `GET /api/proveedores` | Lista de proveedores. |
| `GET /api/vulnerabilidades/{id}/valoraciones` | Valoraciones de la vulnerabilidad del detalle. |
| `GET /api/valoraciones` | Lista general de valoraciones. |
| `GET /api/vulnerabilidades/{id}/remediacion` | Historial de estados y anotaciones con fecha y autor. |
| `GET /api/dashboard/resumen` | Total y recuentos por estado y severidad. |
| `GET /api/proveedores/{id}/informe` | Pendientes de ese proveedor y aviso de revisión. |

Ejemplo de filtro combinado. Cada parámetro es opcional, ambos límites incluyen su valor y una sola valoración debe cumplir todos los filtros CVSS.

```http
GET /api/vulnerabilidades?estado=ABIERTA&responsable=Equipo%20de%20sistemas&activoId=1&severidad=CRITICA&puntuacionMin=9.0&puntuacionMax=10.0
```

Los estados son `ABIERTA`, `PENDIENTE_REMEDIACION`, `RESUELTA` y `CERRADA`. El filtro acepta `EN_PROCESO` como alias de `PENDIENTE_REMEDIACION`. Las severidades son `NINGUNA`, `BAJA`, `MEDIA`, `ALTA` y `CRITICA`. Los criterios inválidos devuelven 400. La ausencia de coincidencias devuelve 200 con `[]`.

## Alta, edición y versión

`POST /api/vulnerabilidades` recibe un objeto como el siguiente. El alta individual comienza en `ABIERTA` y exige al menos un activo. `POST /api/vulnerabilidades/importar` recibe una lista de esos objetos y devuelve el número importado. Si el objeto incluye `valoracion`, sus métricas se guardan en la misma transacción. Un error de validación puede devolver HTTP 400 con un cuerpo de texto.

```json
{
  "codigo": "VUL-PRUEBA-001",
  "titulo": "Software desactualizado",
  "descripcion": "Actualizar en la ventana de mantenimiento",
  "fechaDeteccion": "2026-12-10",
  "fechaObjetivo": "2027-01-15",
  "estado": "ABIERTA",
  "responsable": "Equipo de sistemas",
  "referencias": "Referencia interna de mantenimiento",
  "activosIds": [1]
}
```

Para cambiar estado, responsable u otro campo editable, carga la fila con el GET y conserva el número de `version` que recibió el cliente. Envía los campos completos a `PUT /api/vulnerabilidades/{id}`. En este ejemplo, `0` es la versión observada en ese GET.

```json
{
  "id": 1,
  "codigo": "VUL-PRUEBA-001",
  "titulo": "Software desactualizado",
  "descripcion": "Actualizar en la ventana de mantenimiento",
  "fechaDeteccion": "2026-12-10",
  "fechaObjetivo": "2027-01-15",
  "estado": "PENDIENTE_REMEDIACION",
  "responsable": "Equipo de sistemas",
  "referencias": "Referencia interna de mantenimiento",
  "version": 0
}
```

- Con 200, usa la fila devuelta y guarda su nueva versión. El backend controla ese número.
- Con 400 por versión ausente, carga la fila antes de editar. Con 404, informa de que ya no existe.
- Con 409 por edición concurrente, vuelve a pedir la fila, muestra los datos actuales y reaplica únicamente la intención de edición tras revisarla. Reenviar toda la copia antigua podría descartar campos que cambió la otra persona.

Para cambiar los activos vinculados, usa `PUT /api/vulnerabilidades/{id}/activos?version=0` con `[{"id":1}]` y sustituye `0` por la última versión leída. La ruta sustituye toda la lista y exige al menos un activo. El parámetro sigue siendo opcional para clientes anteriores. Conserva la versión que devuelva la respuesta.

## Remediación, dashboard e informe de proveedor

Para cambiar solo el estado, usa `PATCH /api/vulnerabilidades/{id}/estado` con `{"version":0,"estado":"PENDIENTE_REMEDIACION","comentario":"Asignada al equipo"}`. El comentario y la evidencia son opcionales, de hasta 500 caracteres cada uno. El recorrido es `ABIERTA → PENDIENTE_REMEDIACION → RESUELTA → CERRADA`. Desde `RESUELTA` también se puede volver a pendiente. Una transición inválida devuelve 400 y una versión obsoleta devuelve 409 tanto en PATCH como en PUT. Para añadir evidencia sin cambiar el estado, usa `POST /api/vulnerabilidades/{id}/remediacion` con `{"evidencia":"Referencia de la verificación"}`.

El dashboard y el informe por proveedor se pueden consultar con los tres roles. El dashboard cuenta cada vulnerabilidad una vez según su puntuación más alta. `SIN_VALORACION` se reserva para filas que todavía carecen de nota. Un ejemplo de respuesta para dos vulnerabilidades es este.

```json
{
  "total": 2,
  "porEstado": {"ABIERTA": 1, "PENDIENTE_REMEDIACION": 1, "RESUELTA": 0, "CERRADA": 0},
  "porSeveridad": {"CRITICA": 1, "ALTA": 0, "MEDIA": 0, "BAJA": 0, "NINGUNA": 0, "SIN_VALORACION": 1}
}
```

`GET /api/proveedores/{id}/informe` devuelve `proveedor`, `totalPendientes`, `requiereRevision` y `pendientes`. Cada fila contiene `id`, `codigo`, `titulo`, `estado`, `responsable`, `fechaObjetivo`, `puntuacion` y `severidad`. Incluye abiertas y pendientes, sin duplicar la misma vulnerabilidad cuando afecta a varios activos del proveedor. El aviso indica una fecha de revisión vencida o una vulnerabilidad crítica pendiente en un proveedor de criticidad alta o crítica. Un proveedor inexistente devuelve 404.

## Proveedores, valoraciones e informes

- `POST /api/proveedores` para ADMIN. Envía un cuerpo como `{"id":0,"nombre":"Proveedor de prueba","servicio":"Soporte","criticidad":"ALTA","contrato":"CONTRATO-DEMO","fechaRevision":"2027-03-01","contacto":"soporte@example.invalid"}`. El backend genera el ID. Para editar, usa `PUT /api/proveedores/{id}`.
- `POST /api/vulnerabilidades/{id}/valoraciones` para ADMIN o ANALYST. Envía un cuerpo como `{"id":0,"version":"3.1","vector":"CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H","puntuacion":9.8,"severidad":"CRITICA","fechaValoracion":"2026-12-10"}`. Aquí `version` es la edición de CVSS. La versión de concurrencia está en la vulnerabilidad. La ruta general `POST /api/valoraciones` recibe además `"vulnerabilidad":{"id":1}`.
- `POST /api/informes` para ADMIN o ANALYST, con CSRF y sin cuerpo. Devuelve 202 con `Location` y un JSON como `{"id":"351d1092-7f38-47f0-bddf-400bbc40726d","estado":"EN_COLA","csv":null,"error":null}`.
- Consulta `GET /api/informes/{id}` con la cuenta solicitante hasta `LISTO` o `ERROR`. Con `LISTO`, ofrece el contenido de `csv` para guardar. Con `ERROR`, muestra el mensaje de `error`. El POST puede devolver 503 si se alcanza un límite.

Para arrancar sobre un esquema anterior al cierre, aplica una vez [la migración de entrega](../sql/migracion-entrega-backend.sql) tras verificar el esquema. La migración convierte `EN_PROCESO` a `PENDIENTE_REMEDIACION` e incrementa la versión de esas filas. Para una base nueva basta el [esquema completo](../sql/schema.sql). La [colección Postman](VulnFollowUp.postman_collection.json) y la [documentación técnica](tecnica.md) amplían los ejemplos.
