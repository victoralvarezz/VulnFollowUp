import { HttpBackend, HttpErrorResponse, HttpInterceptorFn, HttpRequest, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, delay, filter, map, of, shareReplay, switchMap, throwError } from 'rxjs';
import { TRANSITIONS } from './labels';
import { severityOf } from './cvss';
import {
  Asset, DashboardSummary, Provider, ProviderReport, Role, Severity, VulnStatus, Vulnerability,
} from './models';

interface Db {
  users: { username: string; password: string; role: Role; name: string }[];
  assets: Asset[]; providers: Provider[]; vulnerabilities: Vulnerability[];
}

/** Base de datos en memoria cargada desde public/mock/fixtures.json (datos sintéticos). */
@Injectable({ providedIn: 'root' })
export class MockDb {
  private backend = inject(HttpBackend);
  readonly data$: Observable<Db> = this.backend
    .handle(new HttpRequest('GET', 'mock/fixtures.json'))
    .pipe(filter((e): e is HttpResponse<Db> => e instanceof HttpResponse), map(e => e.body as Db), shareReplay(1));
}

const err = (status: number, message: string) =>
  throwError(() => new HttpErrorResponse({ status, statusText: message, error: { message } }));
const ok = <T>(body: T, status = 200) => of(new HttpResponse({ status, body })).pipe(delay(120));

/** Simula el servicio REST del apartado 8, incluyendo roles y reglas de negocio básicas. */
export const mockBackendInterceptor: HttpInterceptorFn = (req, next) => {
  const url = new URL(req.url, 'http://local');
  if (!url.pathname.startsWith('/api/')) return next(req);
  const path = url.pathname.replace('/api', '');
  return inject(MockDb).data$.pipe(switchMap(db => route(db, req, path, url)));
};

function route(db: Db, req: HttpRequest<unknown>, path: string, url: URL) {
  const body = req.body as any;
  if (req.method === 'POST' && path === '/auth/login') {
    const u = db.users.find(x => x.username === body?.username && x.password === body?.password);
    return u ? ok({ token: `mock.${u.role}.${u.username}`, user: { username: u.username, name: u.name, role: u.role } })
             : err(401, 'Usuario o contraseña incorrectos');
  }
  const role = (req.headers.get('Authorization') ?? '').split('.')[1] as Role | undefined;
  if (!role) return err(401, 'Sesión no válida');
  const canWrite = role === 'ADMIN' || role === 'ANALYST';
  const forbid = () => err(403, 'Tu perfil no permite esta operación');
  const q = (k: string) => url.searchParams.get(k);

  if (req.method === 'GET' && path === '/assets') return ok(db.assets);
  if (req.method === 'POST' && path === '/assets') {
    if (!canWrite) return forbid();
    const a: Asset = { ...body, id: Math.max(0, ...db.assets.map(x => x.id)) + 1 };
    db.assets.push(a); return ok(a, 201);
  }
  let m = path.match(/^\/assets\/(\d+)$/);
  if (m && req.method === 'PUT') {
    if (!canWrite) return forbid();
    const i = db.assets.findIndex(a => a.id === +m![1]);
    if (i < 0) return err(404, 'Activo no encontrado');
    db.assets[i] = { ...body, id: +m[1] }; return ok(db.assets[i]);
  }

  if (req.method === 'GET' && path === '/vulnerabilities') {
    let list = db.vulnerabilities.filter(v =>
      (!q('severity') || v.severity === q('severity')) && (!q('status') || v.status === q('status')) &&
      (!q('assetId') || v.assetIds.includes(+q('assetId')!)) &&
      (!q('owner') || v.owner.toLowerCase().includes(q('owner')!.toLowerCase())) &&
      (!q('minScore') || v.score >= +q('minScore')!) && (!q('maxScore') || v.score <= +q('maxScore')!));
    list = [...list].sort((a, b) => b.score - a.score);
    const page = +(q('page') ?? 0), size = +(q('size') ?? 25);
    return ok({ items: list.slice(page * size, page * size + size), total: list.length, page, size });
  }
  if (req.method === 'POST' && path === '/vulnerabilities') {
    if (!canWrite) return forbid();
    if (db.vulnerabilities.some(v => v.cveId === body.cveId)) return err(409, 'Ya existe una vulnerabilidad con ese identificador');
    const v: Vulnerability = { ...body, id: Math.max(0, ...db.vulnerabilities.map(x => x.id)) + 1, status: 'OPEN', evidence: '' };
    db.vulnerabilities.push(v); return ok(v, 201);
  }
  m = path.match(/^\/vulnerabilities\/(\d+)$/);
  if (m && req.method === 'GET') {
    const v = db.vulnerabilities.find(x => x.id === +m![1]);
    return v ? ok(v) : err(404, 'Vulnerabilidad no encontrada');
  }
  m = path.match(/^\/vulnerabilities\/(\d+)\/status$/);
  if (m && req.method === 'PATCH') {
    if (!canWrite) return forbid();
    const v = db.vulnerabilities.find(x => x.id === +m![1]);
    if (!v) return err(404, 'Vulnerabilidad no encontrada');
    if (!TRANSITIONS[v.status].includes(body.status)) return err(422, 'Ese cambio de estado no está permitido');
    if (['RESOLVED', 'CLOSED'].includes(body.status) && !String(body.evidence ?? '').trim()) return err(422, 'Añade una evidencia breve');
    v.status = body.status; v.evidence = body.evidence ?? v.evidence; if (body.owner) v.owner = body.owner;
    return ok(v);
  }

  if (req.method === 'GET' && path === '/dashboard/summary') return ok(summary(db));
  if (req.method === 'GET' && path === '/providers') return ok(db.providers);
  if (req.method === 'POST' && path === '/providers') {
    if (role !== 'ADMIN') return forbid();
    if (body.id) { const i = db.providers.findIndex(p => p.id === body.id); db.providers[i] = body; return ok(body); }
    const p = { ...body, id: Math.max(0, ...db.providers.map(x => x.id)) + 1 }; db.providers.push(p); return ok(p, 201);
  }
  m = path.match(/^\/providers\/(\d+)\/report$/);
  if (m && req.method === 'GET') {
    const p = db.providers.find(x => x.id === +m![1]);
    return p ? ok(report(db, p)) : err(404, 'Proveedor no encontrado');
  }
  return err(404, 'Recurso no encontrado');
}

function summary(db: Db): DashboardSummary {
  const bySeverity = { NONE: 0, LOW: 0, MEDIUM: 0, HIGH: 0, CRITICAL: 0 } as Record<Severity, number>;
  const byStatus = { OPEN: 0, PENDING: 0, RESOLVED: 0, CLOSED: 0 } as Record<VulnStatus, number>;
  const today = new Date().toISOString().slice(0, 10);
  let overdue = 0;
  for (const v of db.vulnerabilities) {
    bySeverity[severityOf(v.score)]++; byStatus[v.status]++;
    if ((v.status === 'OPEN' || v.status === 'PENDING') && v.dueDate < today) overdue++;
  }
  return { total: db.vulnerabilities.length, overdue, bySeverity, byStatus };
}

/** Regla de negocio SGE: proveedor "en riesgo" si es crítico/alto con críticas abiertas o revisión vencida. */
function report(db: Db, p: Provider): ProviderReport {
  const assets = db.assets.filter(a => a.providerId === p.id);
  const ids = new Set(assets.map(a => a.id));
  const pending = db.vulnerabilities
    .filter(v => (v.status === 'OPEN' || v.status === 'PENDING') && v.assetIds.some(i => ids.has(i)))
    .sort((a, b) => b.score - a.score);
  const reasons: string[] = [];
  if (['HIGH', 'CRITICAL'].includes(p.criticality) && pending.some(v => v.severity === 'CRITICAL'))
    reasons.push('Proveedor de criticidad alta con vulnerabilidades críticas pendientes.');
  if (p.reviewDate < new Date().toISOString().slice(0, 10)) reasons.push('La fecha de revisión del contrato ha vencido.');
  return { provider: p, assets, pending, atRisk: reasons.length > 0, reasons };
}
