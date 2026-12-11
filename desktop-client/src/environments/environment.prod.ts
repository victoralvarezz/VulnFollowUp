// Producción: consume el backend real. Nginx reenvía /api al servicio Spring (ver nginx.conf).
export const environment = { production: true, useMock: false, apiBase: '/api' };
