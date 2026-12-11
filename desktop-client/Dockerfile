# syntax=docker/dockerfile:1.7
# ── Etapa 1: compilar la SPA Ionic + Angular ────────────────────────────────────────────────
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
# CONFIGURATION=demo      -> build de producción con API simulada (se puede enseñar sin backend)
# CONFIGURATION=production -> build de producción que consume el backend real a través de /api
ARG CONFIGURATION=demo
RUN npx ng build --configuration=${CONFIGURATION}

# ── Etapa 2: Nginx sin privilegios sirviendo solo los ficheros estáticos ────────────────────
FROM nginxinc/nginx-unprivileged:1.27-alpine AS runtime
ENV BACKEND_URL=http://backend:8080
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/desktop-client/browser /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --retries=3 CMD wget -qO- http://127.0.0.1:8080/healthz || exit 1
