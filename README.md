# VulnFollowUp

VulnFollowUp is a second-year DAM project. Its REST API tracks vulnerabilities, affected assets, providers, and CVSS ratings.

## What the API does

- Lists, adds, updates, and deletes providers, assets, vulnerabilities, and CVSS ratings.
- Links vulnerabilities to assets and stores CVSS 3.1 or 4.0 ratings.
- Combines vulnerability filters and detects concurrent edits.
- Tracks remediation history and returns dashboard and provider summaries.
- Imports a JSON list of vulnerabilities in one database transaction.
- Uses database accounts with the `ADMIN`, `ANALYST`, and `VIEWER` roles. Clients can use HTTP Basic or a session.
- Generates a CSV summary in the background.

The REST API uses Spring Boot, Spring Data JPA, and MariaDB. The original JDBC examples are in `src/main/java`.

## Run on a test database

1. Use the versions in `pom.xml`. The current file specifies Java 27 and Spring Boot 4.1.2.
2. Set up a fresh, isolated MariaDB instance. Review the database names in `sql/schema.sql` and `sql/data.sql`. Both scripts select `vulnfollowup`, while the application defaults to `vulnfollowup_pruebas`.
3. For a fresh database, run `sql/schema.sql` and then `sql/data.sql` once. For an existing schema, apply the version migration if needed and then `sql/migracion-entrega-backend.sql` once.
4. Set `SPRING_DATASOURCE_URL` and `SPRING_DATASOURCE_USERNAME` for that instance. Set `VULNFOLLOWUP_DB_PASSWORD` in your environment if your database account requires it.
5. Set `VULNFOLLOWUP_SSL_KEYSTORE` to the file URI of your external PKCS12 keystore and set `SSL_KEYSTORE_PASSWORD` in your environment. Open the Maven project and run `VulnFollowUpApplication`. The default URL is `https://localhost:8443`. Trust the public development certificate in your client.
6. Use a test API account set up outside Git. The SQL scripts create the account table without adding users. Write requests also require a CSRF token from `GET /api/auth/csrf` and its matching cookie.

The [technical notes](docs/tecnica.md) cover the routes, diagrams, and import procedure. The [integration guide](docs/integracion-alvaro.md) includes JSON examples, authentication, and the version field required for edits.

## Client applications and documentation

- [Web client](desktop-client/README.md)
- [Android application](android-app/README.md)
- [UI/UX wireframes](docs/di/wireframes/)
- [Style guide](docs/di/guia-de-estilo/)
- [Screenshots](docs/di/capturas/)
- [Sustainability](docs/sostenibilidad/)
- [IPE II](docs/ipe/)

## Current limitations

- Web client integration with the real API must be verified.
- Android Gradle build is pending.
- Docker deployment is pending testing.
- Figma publication is pending verification.
