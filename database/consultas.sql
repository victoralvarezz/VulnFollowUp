USE vulnfollowup;

-- Comprobar las cuatro tablas cuya estructura ya se conoce.
SHOW TABLES;

SELECT COUNT(*) AS total_proveedores FROM proveedores;
SELECT COUNT(*) AS total_activos FROM activos;
SELECT COUNT(*) AS total_vulnerabilidades FROM vulnerabilidades;
SELECT COUNT(*) AS total_relaciones FROM vulnerabilidad_activo;

-- Consultas de lectura usadas por los DAO.
SELECT id, nombre, servicio, criticidad FROM proveedores ORDER BY id;
SELECT id, codigo, titulo, descripcion, fecha_deteccion, estado, responsable
FROM vulnerabilidades ORDER BY id;

-- Comprobar las relaciones sin modificar registros.
SELECT a.id, a.nombre, p.nombre AS proveedor
FROM activos a LEFT JOIN proveedores p ON a.proveedor_id = p.id;

SELECT v.codigo, a.nombre AS activo
FROM vulnerabilidad_activo va
JOIN vulnerabilidades v ON va.vulnerabilidad_id = v.id
JOIN activos a ON va.activo_id = a.id;
