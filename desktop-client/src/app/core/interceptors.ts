import { HttpErrorResponse, HttpEvent, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, of, tap, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { RequestStats } from './request-stats.service';

/** Añade el token a cada petición a la API. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).token();
  return next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req);
};

/** Si el servidor responde 401 con sesión abierta, la sesión caducó: se cierra y se vuelve al login. */
export const unauthorizedInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  return next(req).pipe(catchError((e: HttpErrorResponse) => {
    if (e.status === 401 && auth.isLogged() && !req.url.endsWith('/auth/login')) auth.logout();
    return throwError(() => e);
  }));
};

/**
 * Caché de GET con TTL (mejora de sostenibilidad: menos peticiones y menos datos).
 * Solo cachea catálogos de lectura frecuente; cualquier escritura invalida la caché.
 * Se puede desactivar con localStorage['vfu.nocache']='1' para medir el "antes".
 */
const TTL_MS = 60_000;
const CACHEABLE = [/\/api\/assets$/, /\/api\/providers$/, /\/api\/dashboard\/summary$/];
const store = new Map<string, { at: number; res: HttpResponse<unknown> }>();

export const cacheInterceptor: HttpInterceptorFn = (req, next) => {
  const stats = inject(RequestStats);
  const enabled = !safeGet('vfu.nocache');
  if (req.method !== 'GET') {
    store.clear();
    return next(req).pipe(tap(e => count(e, stats)));
  }
  const key = req.urlWithParams;
  if (enabled && CACHEABLE.some(r => r.test(req.url))) {
    const hit = store.get(key);
    if (hit && Date.now() - hit.at < TTL_MS) { stats.cached.update(n => n + 1); return of(hit.res.clone()); }
    return next(req).pipe(tap(e => { count(e, stats); if (e instanceof HttpResponse) store.set(key, { at: Date.now(), res: e }); }));
  }
  return next(req).pipe(tap(e => count(e, stats)));
};

function count(e: HttpEvent<unknown>, stats: RequestStats) {
  if (e instanceof HttpResponse) {
    (globalThis as { __vf?: RequestStats }).__vf = stats;   // gancho de medición (tools/measure-di.mjs)
    stats.network.update(n => n + 1);
    stats.bytes.update(b => b + JSON.stringify(e.body ?? '').length);
  }
}
function safeGet(k: string) { try { return localStorage.getItem(k); } catch { return null; } }
