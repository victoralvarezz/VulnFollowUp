# VulnFollowUp

Intermodular project for the second year of DAM.
The application manages vulnerabilities, assets and providers.

## Technologies

- Java
- Maven
- JDBC
- MariaDB with XAMPP

## Project structure

- ConexionBD.java: database connection.
- Proveedor.java: provider model.
- Vulnerabilidad.java: vulnerability model.
- ProveedorDAO.java: provider CRUD operations.
- VulnerabilidadDAO.java: vulnerability CRUD operations.
- PruebaConexion.java: JDBC connection and CRUD tests.
- sql/schema.sql: database structure.
- sql/data.sql: initial test data.
- sql/consultas.sql: database queries.

## Database

The database is called vulnfollowup and contains five tables:

- proveedores
- activos
- vulnerabilidades
- vulnerabilidad_activo
- valoraciones_cvss

The tables are connected using foreign keys.
CVSS scores must be between 0 and 10.

## Current functionality

- JDBC database connection.
- List and search providers.
- Create, update and delete providers.
- List and search vulnerabilities.
- Create, update and delete vulnerabilities.
- Relationships between assets and vulnerabilities.
- Storage of CVSS scores.

## Installation

1. Open the Maven project in IntelliJ IDEA.
2. Start the database service in XAMPP on port 3306.
3. Run schema.sql to create the database.
4. Run data.sql once on an empty database.
5. Configure the VULNFOLLOWUP_DB_PASSWORD environment
   variable if the local root user has a password.
6. Run PruebaConexion.java using local test data.

The password is not stored in the Java source code.

## Tests

- JDBC connection: OK.
- Provider CRUD: OK.
- Vulnerability CRUD: OK.
- Creation of the five tables: OK.
- Initial data insertion: OK.
- Database installation from scratch: OK.

The SQL scripts were tested in a separate database
called vulnfollowup_pruebas.

## Pending tasks

- Check database recovery configuration.
- Verify Maven compilation and Java version.
- JPA and Hibernate.
- Spring Boot and REST API.
- JSON import and transactions.
- HTTPS and security roles.
- Concurrency.
- Postman tests.
- Frontend integration.
- Final documentation.