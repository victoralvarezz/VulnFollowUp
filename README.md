# VulnFollowUp

Proyecto intermodular de 2.º DAM para consultar y seguir vulnerabilidades, activos y proveedores. Esta fase usa Java, Maven, JDBC y MySQL de XAMPP. El frontend y la seguridad todavía no están desarrollados.

## Estructura

- `src/main/java/ConexionBD.java`: abre la conexión JDBC con MySQL local.
- `Proveedor.java` y `Vulnerabilidad.java`: clases con los campos de las tablas actuales.
- `ProveedorDAO.java` y `VulnerabilidadDAO.java`: consultas y operaciones básicas con `PreparedStatement`.
- `PruebaConexion.java`: prueba de lectura de la conexión y de los dos DAO.
- `sql/schema.sql`: estructura comprobada de cuatro tablas.
- `sql/data.sql`: reservado para los datos iniciales acordados; aún no contiene inserciones.
- `sql/consultas.sql`: consultas de lectura para comprobar las tablas y relaciones.

## Base de datos

La base local `vulnfollowup` contiene `proveedores`, `activos`, `vulnerabilidades` y `vulnerabilidad_activo`. Las claves foráneas son `activos.proveedor_id`, `vulnerabilidad_activo.vulnerabilidad_id` y `vulnerabilidad_activo.activo_id`. La tabla `valoraciones_cvss` todavía no existe y falta su definición original; no se ha supuesto su estructura.

No se ha ejecutado `schema.sql` ni `data.sql` sobre la base real. Para crear una base de pruebas, revisar primero `schema.sql`. Los scripts no incluyen `DROP` ni `TRUNCATE`.

## Funcionalidades actuales

Los dos DAO permiten listar y buscar por ID. También tienen métodos para insertar, modificar y eliminar, pero **estos métodos de escritura no se han probado**. Las claves foráneas de MySQL pueden impedir borrar registros asociados.

## Ejecutar

1. Abrir este proyecto Maven en IntelliJ con JDK 27.
2. Iniciar MySQL de XAMPP en el puerto 3306 y comprobar que existe la base `vulnfollowup`.
3. Si la cuenta local `root` tiene contraseña, configurar la variable de entorno `VULNFOLLOWUP_DB_PASSWORD` fuera del repositorio. Si no tiene, la conexión usa una contraseña vacía.
4. Compilar desde la ventana Maven de IntelliJ y ejecutar `PruebaConexion.java`. Este programa solo hace consultas `SELECT`.

## Comprobaciones realizadas

- `SHOW CREATE TABLE` confirmó las cuatro tablas y sus claves. Había un proveedor, dos activos, una vulnerabilidad y ninguna relación en `vulnerabilidad_activo`.
- La compilación Java con JDK 27 terminó correctamente.
- `PruebaConexion` conectó con MySQL y comprobó que ambos DAO listan y buscan los registros existentes.
- La compilación Maven se ejecutó correctamente antes de añadir los DAO; la repetición dentro del entorno restringido no pudo acceder a los plugins locales de Maven. Falta repetir Maven en IntelliJ con el código final.

## Pendiente

- Recuperar la definición original de `valoraciones_cvss` y añadir la quinta tabla a `schema.sql`.
- Añadir a `data.sql` los datos iniciales acordados, sin copiar datos reales por suposición.
- Probar los métodos de escritura en una base de pruebas.
- Continuar con el backend y, más adelante, el frontend y la seguridad.

La instalación local de MariaDB arrancó con `innodb_force_recovery=2`. Esta revisión solo realizó lecturas y no cambió esa configuración.
