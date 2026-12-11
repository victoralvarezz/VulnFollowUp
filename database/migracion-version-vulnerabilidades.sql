-- Seleccionar antes el esquema de VulnFollowUp que se quiere actualizar.
-- Para una instalacion nueva basta con ejecutar schema.sql.
ALTER TABLE vulnerabilidades ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
