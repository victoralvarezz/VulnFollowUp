-- Estructura comprobada con SHOW CREATE TABLE en la base local.
-- No ejecutar sobre la base real sin revisar antes su estado.
CREATE DATABASE IF NOT EXISTS vulnfollowup
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE vulnfollowup;

CREATE TABLE IF NOT EXISTS proveedores (
    id INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    servicio VARCHAR(100) NOT NULL,
    criticidad VARCHAR(20) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS activos (
    id INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    tipo VARCHAR(50) NOT NULL,
    responsable VARCHAR(100) NOT NULL,
    entorno VARCHAR(50) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    proveedor_id INT DEFAULT NULL,
    PRIMARY KEY (id),
    KEY proveedor_id (proveedor_id),
    CONSTRAINT activos_ibfk_1 FOREIGN KEY (proveedor_id) REFERENCES proveedores (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS vulnerabilidades (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(30) NOT NULL,
    titulo VARCHAR(100) NOT NULL,
    descripcion TEXT NOT NULL,
    fecha_deteccion DATE NOT NULL,
    estado VARCHAR(30) NOT NULL,
    responsable VARCHAR(100) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY codigo (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS vulnerabilidad_activo (
    vulnerabilidad_id INT NOT NULL,
    activo_id INT NOT NULL,
    PRIMARY KEY (vulnerabilidad_id, activo_id),
    KEY activo_id (activo_id),
    CONSTRAINT vulnerabilidad_activo_ibfk_1 FOREIGN KEY (vulnerabilidad_id) REFERENCES vulnerabilidades (id),
    CONSTRAINT vulnerabilidad_activo_ibfk_2 FOREIGN KEY (activo_id) REFERENCES activos (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS valoraciones_cvss (
                                                 id INT AUTO_INCREMENT PRIMARY KEY,
                                                 vulnerabilidad_id INT NOT NULL,
                                                 version VARCHAR(3) NOT NULL,
    vector VARCHAR(255) NOT NULL,
    puntuacion DECIMAL(3,1) NOT NULL,
    severidad VARCHAR(20) NOT NULL,
    fecha_valoracion DATE NOT NULL,
    FOREIGN KEY (vulnerabilidad_id)
    REFERENCES vulnerabilidades(id),
    CHECK (version IN ('3.1', '4.0')),
    CHECK (puntuacion BETWEEN 0 AND 10)
    );