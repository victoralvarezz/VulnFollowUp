# Guion de pruebas en emulador (Android)

> La app **no se ha compilado con Gradle en el entorno de desarrollo** (sin Android SDK). Este guion sirve para verificarla y para medir el ahorro real de peticiones.

## Preparación
1. Android Studio (Ladybug o superior), JDK 17, SDK 35.
2. Abrir `android-app/` y dejar que sincronice Gradle. Si falta el wrapper: `gradle wrapper --gradle-version 8.10.2` (o *File > Sync*).
3. Backend: `BACKEND_URL` por defecto es `http://10.0.2.2:8080/` (el host visto desde el emulador). Cámbialo en `app/build.gradle.kts`.
4. Usuarios de demostración (solo datos sintéticos): `admin`, `analyst`, `viewer` (ver `data/fixtures.json`).

## Casos de prueba
| # | Pasos | Resultado esperado |
|---|---|---|
| 1 | Login vacío | Errores en texto bajo cada campo; el foco va al primero |
| 2 | Login incorrecto | Mensaje genérico, sin indicar cuál campo falla |
| 3 | Login `viewer` | Listado y detalle; **sin** botón de cambio de estado |
| 4 | Login `analyst` > detalle > Cambiar estado | Solo transiciones permitidas; evidencia obligatoria |
| 5 | Filtros severidad + estado | Resultado inmediato; con el listado completo en caché no hay peticiones |
| 6 | Modo avión con datos ya cargados | Se ven los últimos datos + aviso "Sin conexión" |
| 7 | Modo avión + cambio de estado | Mensaje claro; el cambio no se pierde en silencio |
| 8 | Reabrir la app | Datos al instante desde Room, refresco en segundo plano |
| 9 | TalkBack activado | Cada tarjeta se lee completa (severidad, puntuación, estado) |
| 10 | Tema oscuro y fuente al 200 % | Sin textos cortados; contraste correcto |

## Medir el ahorro (antes/después)
1. **Antes:** *Run > Profile* con *Network Profiler*; ejecuta los pasos 5, 8 y navegar a 3 detalles; anota nº de peticiones y bytes.
2. **Después:** repite con la caché activa (comportamiento por defecto).
3. Anota los valores reales en la tabla del informe de sostenibilidad y compáralos con la simulación JVM (`tools/jvm-harness/run.sh`: 23 → 8 peticiones, −65 %).
4. Para modo oscuro mide consumo en un dispositivo OLED (Battery Historian / medidor de potencia); la luminancia de capturas es solo un indicador.
