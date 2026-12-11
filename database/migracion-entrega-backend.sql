-- Ejecutar una vez en el esquema existente con la columna version ya instalada.
ALTER TABLE proveedores
    ADD COLUMN contrato VARCHAR(150) DEFAULT NULL,
    ADD COLUMN fecha_revision DATE DEFAULT NULL,
    ADD COLUMN contacto VARCHAR(150) DEFAULT NULL;

ALTER TABLE vulnerabilidades
    ADD COLUMN fecha_objetivo DATE DEFAULT NULL,
    ADD COLUMN referencias VARCHAR(500) DEFAULT NULL;

CREATE TABLE IF NOT EXISTS remediaciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vulnerabilidad_id INT NOT NULL,
    usuario VARCHAR(255) NOT NULL,
    fecha DATETIME(6) NOT NULL,
    estado_anterior VARCHAR(30) DEFAULT NULL,
    estado_nuevo VARCHAR(30) DEFAULT NULL,
    comentario VARCHAR(500) DEFAULT NULL,
    evidencia VARCHAR(500) DEFAULT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (vulnerabilidad_id) REFERENCES vulnerabilidades(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

UPDATE vulnerabilidades
SET estado = 'PENDIENTE_REMEDIACION', version = version + 1
WHERE estado = 'EN_PROCESO';
