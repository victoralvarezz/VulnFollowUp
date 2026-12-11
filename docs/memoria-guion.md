# Guion para la memoria de VulnFollowUp

## Índice

1. **Situación y objetivo.** Empresa simulada, problema de seguimiento, alcance obligatorio, equipo y reparto de tareas.
2. **Requisitos y casos de uso.** Preparar datos, registrar activos y vulnerabilidades, consultar como VIEWER, gestionar la remediación y revisar proveedores.
3. **Arquitectura y datos.** Los dos clientes usan la API HTTPS. Diagrama de capas, entidad-relación, claves, relación N:M, valoraciones, historial y migraciones.
4. **Contrato y seguridad.** Endpoints, JSON, roles, Basic y sesión, BCrypt, TLS, CSRF, conflictos 409 y modelo de amenazas.
5. **Implementación.** Importación transaccional, filtros JPQL, fecha objetivo, remediación, métricas del dashboard y regla de proveedores.
6. **PSP.** Peticiones simultáneas, recurso compartido, `@Version`, reinicio de una edición en conflicto, cola de informes y proceso hijo.
7. **Clientes e integración.** Pantallas, flujos, empaquetado, pruebas conjuntas y conexión de Android.
8. **Pruebas y resultados.** Entorno, datos sintéticos, casos positivos, permisos, errores, rollback y evidencias reproducibles.
9. **Módulos transversales.** Inglés, gestión empresarial, IPE II, digitalización y sostenibilidad.
10. **Conclusiones y contribuciones.** Decisiones, dificultades, limitaciones, trabajo individual y declaración de uso de IA.
11. **Anexos.** Comandos, colección Postman, guiones de prueba, logs saneados y referencias.

## Capturas para preparar

| Captura | Evidencia que debe verse |
| --- | --- |
| Compilación con JDK 27 | Versión del JDK, compilación del código final y código de salida. |
| Login y permisos | VIEWER hace un GET permitido y un PATCH que devuelve 403. ANALYST realiza una transición válida. |
| Filtros en la interfaz | Una combinación de filtros, la tabla resultante y un caso sin coincidencias. |
| Comparación de concurrencia | Dos clientes leen la misma versión. Un PUT obtiene 200 y otro 409. Se relee y se aplican los dos cambios. |
| Importación y rollback | Importación de 20 y error en el registro 20 con recuentos iguales antes y después del lote erróneo. |
| Informe y proceso hijo | Dos solicitudes con 202, estado `LISTO`, contenido CSV y dos hilos con código de retorno 0. |
| Flujo de remediación | Fecha objetivo, responsable, evidencia e historial desde `ABIERTA` hasta `CERRADA`. |
| Proveedor y dashboard | Fila pendiente con severidad y fecha objetivo. El dashboard cambia al cerrar la vulnerabilidad. |
| Integración Android y escritorio/web | Ambos clientes consultan el mismo backend. Capturas del detalle, un estado de carga y una actualización desde el cliente autorizado. |

Las capturas de esta lista están pendientes de preparar. Usa cuentas y datos de prueba. Oculta las contraseñas y las cabeceras, cookies y tokens completos.

## Explicaciones breves para la defensa

- **Transacción de importación.** El servicio agrupa vulnerabilidades, vínculos y valoraciones en un lote. Al fallar el registro 20, se deshacen los cambios del lote y se conserva la fila duplicada que se había creado antes.
- **Control de concurrencia.** Cada vulnerabilidad lleva una versión. JPA incorpora esa versión al actualizar. Si una petición recibe 409, el cliente vuelve a consultar y reaplica únicamente su cambio sobre la fila actual.
- **Remediación.** El servicio valida las transiciones y guarda el cambio de estado y su registro de auditoría en la misma transacción. Las anotaciones de texto se añaden al historial.
- **Dashboard y proveedor.** La consulta proyecta solo los datos que necesitan los informes. Agrupa por vulnerabilidad y toma su puntuación máxima. El proveedor se compara con los activos afectados, así cada fila se cuenta una vez.
- **Informe CSV.** Dos trabajadores reciben tareas en una cola limitada. Un proceso Java separado convierte dos recuentos en CSV. El padre recoge la salida y comprueba el código de retorno.
- **Sesión y CSRF.** Spring Security valida la cuenta contra el hash BCrypt. La cookie de sesión identifica al usuario. Las escrituras requieren también la cookie CSRF y el token del encabezado.

## Proceso de proveedores TIC

```mermaid
flowchart TD
    A[ADMIN registra proveedor y criticidad] --> B[Registra contrato, contacto y fecha de revisión]
    B --> C[Vincula el proveedor a sus activos]
    C --> D[Consulta pendientes por proveedor]
    D --> E{Revisión vencida o crítico pendiente en proveedor de criticidad alta}
    E -- Sí --> F[Marca revisión requerida]
    E -- No --> G[Mantiene seguimiento]
    F --> H[Revisa responsable y fecha objetivo]
    H --> D
```

## Fuentes de evidencia y registro de IA

Los resultados medidos y la relación de requisitos están en el [checklist de entrega](checklist-entrega.md). Las dos revisiones del 10 de diciembre registran el trabajo previo y distinguen los entornos. [Primera revisión del backend](avance-codex-2026-12-10.md) y [verificación de migración y entrega](avance-final-2026-12-10.md).

Codex se usó para leer el enunciado y los materiales locales, revisar el backend, proponer e implementar cambios, preparar SQL y guiones con datos sintéticos, ejecutar comprobaciones en una instancia aislada y redactar la documentación. La compilación previa y la comprobación de las 25 vulnerabilidades en el entorno habitual fueron comunicadas por Víctor. El trabajo conjunto con Álvaro y la autoría de cada parte se deben completar con los datos del equipo antes de firmar la declaración de IA.
