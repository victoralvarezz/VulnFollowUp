# VulnFollowUp · Proyecto intermodular 2º DAM (DI · PMDM · IPE II)

Plataforma de seguimiento y priorización de vulnerabilidades (CVSS 3.1/4.0, roles ADMIN/ANALYST/VIEWER, proveedores TIC/DORA).
Este paquete contiene **solo** las partes solicitadas: diseño, cliente web, app Android, sostenibilidad, Docker, memoria e IPE II. **El backend Java no está incluido**: el cliente web usa una API simulada en el navegador con el contrato del apartado 8 del enunciado.

| Carpeta | Contenido |
|---|---|
| `docs/di/wireframes/` | 11 wireframes SVG anotados con WCAG (abrir `index.html`; arrastrar a Figma para editar) |
| `docs/di/guia-de-estilo/` | Guía de estilo y accesibilidad (PDF) + `tokens.json` |
| `docs/di/capturas/` | Capturas reales de la web (claro, oscuro, móvil) |
| `desktop-client/` | Ionic 8 + Angular 19, Dockerfile y Nginx |
| `android-app/` | App Android (Compose, Room) + guion de pruebas |
| `docs/sostenibilidad/` | Informe en PDF y mediciones JSON |
| `docs/memoria/` | Memoria técnica DI y PMDM (PDF) |
| `docs/ipe/` | Lean Canvas, DAFO y competencia (PDF) |
| `tools/` | Scripts reproducibles: fixtures, contraste, mediciones, generación de wireframes/PDF |

## Limitaciones (importante)
- **Figma:** no se puede operar Figma desde el entorno; se entregan SVG importables.
- **Android:** no compilado con Gradle (sin SDK). La lógica de caché sí se ejecutó en JVM. Ver `android-app/README.md`.
- **Docker:** Dockerfile escrito pero imagen no construida.
- **Accesibilidad:** axe-core automático (0 violaciones); falta prueba manual con lector de pantalla.
- **CVSS 4.0:** dos puntuaciones de datos de prueba fijadas a mano; verificar con la calculadora oficial de FIRST.
- **IPE II:** sin cifras de mercado; completar con fuentes citadas.
- **Sostenibilidad:** el ahorro Android es de simulación; el modo oscuro es un indicador de luminancia, no de batería.

Datos 100 % sintéticos; sin credenciales reales en el repositorio.
