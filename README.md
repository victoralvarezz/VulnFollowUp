# VulnFollowUp

VulnFollowUp is a second-year DAM (Multiplatform Application Development) project. It is a vulnerability management application for tracking security issues, affected assets, ICT providers and CVSS ratings. It helps users identify risks, follow remediation tasks and check the current security status of their systems.

The project uses synthetic test data and public information. It is designed for educational and defensive purposes.

## Main Features

- Register, consult and manage vulnerabilities, assets and ICT providers.
- Link vulnerabilities to affected assets and store CVSS 3.1 or 4.0 ratings.
- Filter vulnerabilities by severity, status, asset, owner and score.
- Display a risk dashboard with charts and summary tables.
- Track remediation status, evidence and remediation history.
- Detect concurrent edits using a version field.
- Import a JSON list of vulnerabilities in a database transaction.
- Generate a CSV summary in the background.
- Use three access roles: ADMIN, ANALYST and VIEWER.
- Use a light or dark interface in the web client.

## Technologies

| Part | Technologies |
| --- | --- |
| Backend | Java 27, Spring Boot 4.1.2, Maven |
| Data access | JDBC, Spring Data JPA, Hibernate |
| Database | MariaDB/MySQL (XAMPP for local testing) |
| API | REST, JSON, HTTP Basic and session authentication |
| Security | Spring Security, HTTPS, BCrypt, CSRF protection |
| Web client | Angular, Ionic, TypeScript, RxJS |
| API testing | Postman |
| UI/UX | Figma |
| Version control | Git and GitHub |

Use the dependency and Java versions defined in `pom.xml` and the frontend dependencies defined in `desktop-client/package.json`.

## Repository Structure

The main directories and files in the current repository are:

```text
VulnFollowUp/
├── src/main/java/       Java backend and original JDBC examples
├── src/main/resources/  Backend configuration and resources
├── sql/                Database scripts and migrations
├── data/               JSON test data
├── desktop-client/     Angular and Ionic web client
├── android-app/        Android application
├── docs/               Technical and project documentation
├── pom.xml             Maven configuration
└── README.md           Project documentation
```

The [technical notes](docs/tecnica.md) describe the API routes, diagrams and import procedure. The [integration guide](docs/integracion-alvaro.md) includes JSON examples, authentication and the version field required for edits.

## Installation and Setup

### 1. Requirements

Install a JDK compatible with `pom.xml`, Maven (or use the Maven integration in IntelliJ IDEA), MariaDB/MySQL, Node.js and npm. Postman is recommended for testing the API.

### 2. Database Setup

1. Start MariaDB/MySQL. The standard local database port is `3306`. If you use XAMPP, start MySQL. Start Apache only if you need phpMyAdmin.
2. Use a fresh, isolated test database. The application defaults to `vulnfollowup_pruebas`, but the original SQL scripts select `vulnfollowup`.
3. Review `sql/schema.sql` and `sql/data.sql`. Use the same database name in both scripts and in the backend connection URL. Run the schema script first and the data script second.
4. Review the migration scripts. If the schema does not yet include the version field or the backend delivery changes, apply the corresponding migrations in order, including `sql/migracion-entrega-backend.sql` where required. Do not apply a migration twice.
5. Check that the database includes the required tables, including `proveedores`, `activos`, `vulnerabilidades`, `vulnerabilidad_activo`, `valoraciones_cvss`, `usuarios` and `remediaciones`.
6. Configure a database account with access to the test database. Set the following environment variables for the backend. The values in angle brackets are examples to replace locally.

Example for Windows PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:3306/vulnfollowup_pruebas"
$env:SPRING_DATASOURCE_USERNAME = "<database-user>"
$env:VULNFOLLOWUP_DB_PASSWORD = "<database-password>"
```

If IntelliJ IDEA is used to run the application, configure the same variables in the Spring Boot run configuration. Variables set in one PowerShell window are not automatically available to an IDE that is already running.

### 3. SSL Certificate and HTTPS

The backend uses HTTPS on port `8443`. A development PKCS12 keystore is required. Keep the private key and its password outside the repository.

If you do not have a development certificate, create a local one with the JDK `keytool` command. This is an example for Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force "$HOME\vulnfollowup-local"
keytool -genkeypair -alias springboot -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore "$HOME\vulnfollowup-local\vulnfollowup.p12" -validity 365 -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1"
```

Choose a local keystore password when prompted. Configure the backend with the file URI of the keystore and its password:

```powershell
$env:VULNFOLLOWUP_SSL_KEYSTORE = ([System.Uri](Join-Path $HOME 'vulnfollowup-local\vulnfollowup.p12')).AbsoluteUri
$env:SSL_KEYSTORE_PASSWORD = "<keystore-password>"
```

Use the same variables in IntelliJ IDEA if you start the server from the IDE. Check `src/main/resources/application.properties` for the active configuration.

Export the public certificate if the API client or the Angular development proxy needs to trust it:

```powershell
keytool -exportcert -rfc -alias springboot -keystore "$HOME\vulnfollowup-local\vulnfollowup.p12" -file "$HOME\vulnfollowup-local\vulnfollowup.crt"
```

Trust only your own development certificate in your local clients. For a Node.js proxy that verifies certificates, set the following variable in the terminal before starting Angular:

```powershell
$env:NODE_EXTRA_CA_CERTS = "$HOME\vulnfollowup-local\vulnfollowup.crt"
```

Do not commit the private keystore or disable TLS verification in a production environment.

### 4. Start the Backend

Open the root Maven project in IntelliJ IDEA, load the Maven dependencies and run the `VulnFollowUpApplication` class.

If Maven is available in your terminal, you can also run the following command from the repository root, after configuring the environment variables:

```bash
mvn spring-boot:run
```

The default API base URL is:

```text
https://localhost:8443/api
```

The server is ready when the Spring Boot console reports that Tomcat has started on port 8443 (HTTPS).

### 5. Create the Test Users

The database scripts may create the `usuarios` table without inserting accounts. The test accounts must be created or configured in the local test database before using the application.

| Username | Role | Purpose |
| --- | --- | --- |
| `admin` | `ADMIN` | Administration and management |
| `analyst` | `ANALYST` | Analysis and remediation tasks |
| `viewer` | `VIEWER` | Read-only access |

1. Open and run `GenerarUsuariosPrueba.java` in the `es.dam.vulnfollowup.config` package.
2. Enter a local test password for each account when prompted. The program generates BCrypt hashes and prints SQL `UPDATE` statements.
3. If the users already exist, execute those generated `UPDATE` statements in the test database. Each statement should update one row.
4. If the users do not exist, insert them first using the generated hashes. For a fresh, empty user table, the following is an example (replace every hash placeholder with the matching generated BCrypt hash before execution):

```sql
INSERT INTO usuarios (username, password_hash, rol) VALUES
    ('admin', '<ADMIN_BCRYPT_HASH>', 'ADMIN'),
    ('analyst', '<ANALYST_BCRYPT_HASH>', 'ANALYST'),
    ('viewer', '<VIEWER_BCRYPT_HASH>', 'VIEWER');
```

5. Use the passwords chosen in step 2 to sign in. The demonstration passwords shown on the login screen only work with the real backend if the database accounts were configured with those same passwords.

The evaluator can receive the agreed test passwords separately or choose their own local passwords. Never use real personal passwords, and do not commit database passwords, private keys or production credentials to Git.

### 6. Start the Web Client

Keep the database and backend running. Open a new terminal from the repository root:

```bash
cd desktop-client
npm ci
```

If the project has no npm lock file, use `npm install` instead of `npm ci`.

Check `src/environments/environment.ts`. Real API mode uses `production: false`, `useMock: false` and `apiBase: '/api'`.

The `proxy.conf.json` file forwards local `/api` requests to the HTTPS backend on port `8443`. Trust the local development certificate as described above if the proxy requires it.

Start Angular:

```bash
npx ng serve --proxy-config proxy.conf.json
```

Open `http://localhost:4200/login` and sign in with a configured test user. The browser communicates with the REST API through the development proxy. The frontend does not connect directly to the database.

## API Testing with Postman

Use `https://localhost:8443` as the base URL. Configure Postman to trust the public development certificate if necessary.

For authenticated read requests, select **Basic Auth** in the Authorization tab and enter a configured test username and password. Example requests:

| Method | Route | Description |
| --- | --- | --- |
| GET | `/api/activos` | List assets |
| GET | `/api/proveedores` | List ICT providers |
| GET | `/api/vulnerabilidades` | List vulnerabilities |
| GET | `/api/valoraciones` | List CVSS ratings |
| GET | `/api/dashboard/resumen` | Get dashboard totals |
| GET | `/api/vulnerabilidades/4/remediacion` | Get remediation history for an existing vulnerability (example ID) |
| GET | `/api/auth/csrf` | Obtain a CSRF token |

For write requests, obtain a CSRF token using `/api/auth/csrf` first, keep the matching cookie and send the token in the header indicated by the response. Use a test account with the appropriate role. See the [integration guide](docs/integracion-alvaro.md) for request body examples and version information.

Expected results include `200 OK` for an authorised successful read, `401 Unauthorized` for an unauthenticated protected API request using Basic Auth, and `403 Forbidden` for an authenticated request that is not allowed. The exact success status for a write operation depends on the endpoint.

Test the VIEWER role by checking that it can read information but cannot perform protected write operations. Hiding buttons in the web client is not a substitute for checking permissions on the server.

## Security

- Spring Security controls authentication and role-based access on the backend.
- Passwords are stored as BCrypt hashes.
- The backend runs over HTTPS with a local development certificate.
- The web client uses session authentication; API clients can also use HTTP Basic.
- CSRF protection is used for write requests.
- Version fields help detect concurrent changes to vulnerability records.
- Private configuration values are supplied outside the repository.

## UI/UX Design & Prototypes

The web client includes a dashboard, vulnerability list and details, asset management, ICT provider management, forms, and light and dark themes. It also adapts the available actions to the user's role.

**Public read-only Figma prototype:** PENDING — add the team's verified public view-only Figma URL before submission.

Local design documentation:

- [UI/UX wireframes](docs/di/wireframes/)
- [Style guide](docs/di/guia-de-estilo/)
- [Screenshots](docs/di/capturas/)

## Integration Tests and Current Status

The integrated web client has been tested locally against the real Spring Boot API and MariaDB database. The following actions have been demonstrated:

- Sign in with ADMIN, ANALYST and VIEWER test accounts.
- Load the dashboard, vulnerability list and vulnerability details.
- Register a vulnerability with a CVSS rating.
- Change a vulnerability's remediation status and save evidence.
- Create, edit and deactivate an asset.
- Create an ICT provider and view a provider risk report.
- Consult data as VIEWER without create or edit buttons in the web interface.
- Switch between light and dark themes.

These are local functional tests. Full role enforcement through direct API write requests, a clean installation on another computer, the Android Gradle build, Docker deployment, and the public Figma link still need final verification. The provider report also needs a display check for vulnerabilities without a CVSS rating.

## Additional Documentation

- [Web client](desktop-client/README.md)
- [Android application](android-app/README.md)
- [Technical notes](docs/tecnica.md)
- [API integration guide](docs/integracion-alvaro.md)
- [Sustainability](docs/sostenibilidad/)
- [IPE II](docs/ipe/)
