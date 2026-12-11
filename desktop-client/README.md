# VulnFollowUp · Cliente web (Ionic 8 + Angular 19)

Login, layout, activos, vulnerabilidades (filtros avanzados, modal de estado/evidencias, detalle CVSS), panel con gráficos y proveedores TIC. Accesibilidad WCAG 2.1 AA, modo oscuro.

```bash
npm install
npm start                       # desarrollo con API simulada en el navegador
npx ng build --configuration=demo   # build de demostración (API simulada)
npx ng build                    # producción (usa /api, ver Dockerfile)
```
Usuarios de demostración (datos sintéticos, solo en la API simulada): `admin` / `Admin#2026`, `analyst` / `Analyst#2026`, `viewer` / `Viewer#2026`.

## Docker + Nginx
```bash
docker build -t vulnfollowup-web .
docker run -p 8080:8080 -e BACKEND_URL=http://backend:8080 vulnfollowup-web
```
(La imagen no se ha construido en el entorno de desarrollo; debe probarse.)
