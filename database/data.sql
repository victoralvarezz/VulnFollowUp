-- Datos iniciales para una base de datos vacía
USE vulnfollowup;

INSERT INTO proveedores (id, nombre, servicio, criticidad)
VALUES (1, 'HostingSur', 'Alojamiento de servidores', 'ALTA');

INSERT INTO activos (id, nombre, tipo, responsable, entorno, estado, proveedor_id)
VALUES (1, 'Servidor de aplicaciones', 'SERVIDOR',
        'Equipo de sistemas', 'PRODUCCION', 'ACTIVO', 1);

INSERT INTO vulnerabilidades (id, codigo, titulo, descripcion,
                              fecha_deteccion, estado, responsable)
VALUES (1, 'VUL-001', 'Software desactualizado',
        'El servidor tiene una version antigua del software',
        '2026-11-11', 'ABIERTA', 'Equipo de sistemas');

INSERT INTO vulnerabilidad_activo (vulnerabilidad_id, activo_id)
VALUES (1, 1);

INSERT INTO valoraciones_cvss (vulnerabilidad_id, version, vector,
                               puntuacion, severidad, fecha_valoracion)
VALUES (1, '3.1',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8, 'CRITICA', '2026-12-05');