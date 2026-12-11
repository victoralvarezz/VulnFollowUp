# VulnFollowUp · App Android (PMDM)

Kotlin 2.0 · Jetpack Compose (Material 3) · Retrofit + kotlinx-serialization · Room · DataStore · Navigation Compose.

**Funciones:** login, listado con filtros, detalle CVSS, cambio de estado (solo `ANALYST`/`ADMIN`), caché local offline con Room (TTL 60 s, filtros locales).

## Ejecutar
Abrir esta carpeta en Android Studio y ejecutar en un emulador. Backend por defecto: `http://10.0.2.2:8080/` (`BACKEND_URL` en `app/build.gradle.kts`).
Más detalle y casos de prueba: [`docs/GUION_PRUEBAS_EMULADOR.md`](docs/GUION_PRUEBAS_EMULADOR.md).

## Estado honesto
- La **lógica de repositorio/caché** (`data/Repository.kt`, `domain/`) está probada en JVM: `../tools/jvm-harness/run.sh` (requiere `kotlinc`).
- El proyecto **no se ha compilado con Gradle** en el entorno de desarrollo (sin Android SDK): puede requerir ajustes menores de versiones. Falta el `gradle-wrapper.jar`: ejecuta `gradle wrapper` o sincroniza desde Android Studio.
