import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, switchMap, map, forkJoin } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Asset, AssetDraft, DashboardSummary, Page, Provider,
  ProviderReport, Session, StatusChange, VulnDraft,
  VulnFilters, Vulnerability,
} from './models';

/** Único punto de acceso HTTP. El cliente nunca toca la base de datos. */
@Injectable({ providedIn: 'root' })
export class ApiService {

  private http = inject(HttpClient);
  private base = environment.apiBase;

  login(username: string, password: string): Observable<Session> {

    // Login de demostración
    if (environment.useMock) {
      return this.http.post<Session>(
        `${this.base}/auth/login`, {username, password}
      );
    }

    // Login contra el backend real
    const datos = new HttpParams()
      .set('username', username)
      .set('password', password);

    return this.http.get<{ token: string; headerName: string }>(
      `${this.base}/auth/csrf`
    ).pipe(
      switchMap(csrf => this.http.post<void>(
        `${this.base}/auth/login`, datos.toString(), {
          headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
            [csrf.headerName]: csrf.token
          }
        }
      )),
      switchMap(() => this.http.get<{
        username: string;
        rol: Session['user']['role'];
      }>(`${this.base}/auth/login`)),
      map(usuario => ({
        token: '',
        user: {
          username: usuario.username,
          name: usuario.username,
          role: usuario.rol
        }
      }))
    );
  }

  // Consultar activos
  assets(): Observable<Asset[]> {

    if (environment.useMock) {
      return this.http.get<Asset[]>(`${this.base}/assets`);
    }

    const entornos: Record<string, Asset['environment']> = {
      PRODUCCION: 'PRODUCTION',
      PREPRODUCCION: 'STAGING',
      DESARROLLO: 'DEVELOPMENT'
    };

    return this.http.get<any[]>(`${this.base}/activos`).pipe(
      map(datos => datos.map((a): Asset => ({
        id: a.id,
        name: a.nombre,
        type: a.tipo,
        owner: a.responsable,
        environment: entornos[a.entorno],
        status: a.estado === 'ACTIVO' ? 'ACTIVE' : 'INACTIVE',
        providerId: a.proveedor?.id ?? null
      })))
    );
  }


  createAsset(a: AssetDraft): Observable<Asset> {
    if (environment.useMock) {
      return this.http.post<Asset>(
        `${this.base}/assets`, a
      );
    }

    return this.guardarActivoReal(a);
  }

  updateAsset(id: number, a: AssetDraft): Observable<Asset> {
    if (environment.useMock) {
      return this.http.put<Asset>(
        `${this.base}/assets/${id}`, a
      );
    }

    return this.guardarActivoReal(a, id);
  }

  // Guardar activos en el backend real
  private guardarActivoReal(
    a: AssetDraft, id?: number
  ): Observable<Asset> {

    const entornos = {
      PRODUCTION: 'PRODUCCION',
      STAGING: 'PREPRODUCCION',
      DEVELOPMENT: 'DESARROLLO'
    };

    const datos = {
      nombre: a.name,
      tipo: a.type,
      responsable: a.owner,
      entorno: entornos[a.environment],
      estado: a.status === 'ACTIVE' ? 'ACTIVO' : 'INACTIVO',
      proveedor: a.providerId == null
        ? null
        : {id: a.providerId}
    };

    return this.http.get<{
      token: string;
      headerName: string;
    }>(`${this.base}/auth/csrf`).pipe(
      switchMap(csrf => {
        const opciones = {
          headers: {
            [csrf.headerName]: csrf.token
          }
        };

        if (id === undefined) {
          return this.http.post<any>(
            `${this.base}/activos`, datos, opciones
          );
        }

        return this.http.put<any>(
          `${this.base}/activos/${id}`, datos, opciones
        );
      }),

      map(activo => ({
        id: activo.id,
        name: activo.nombre,
        type: activo.tipo,
        owner: activo.responsable,
        environment: {
          PRODUCCION: 'PRODUCTION',
          PREPRODUCCION: 'STAGING',
          DESARROLLO: 'DEVELOPMENT'
        }[activo.entorno as string] as Asset['environment'],
        status: activo.estado === 'ACTIVO'
          ? 'ACTIVE' : 'INACTIVE',
        providerId: activo.proveedor?.id ?? null
      }))
    );
  }


  // Adaptar los datos del backend al frontend
  private adaptarVulnerabilidad(
    v: any, valoraciones: any[]
  ): Vulnerability {

    const valoracion = valoraciones
      .filter(x => x.vulnerabilidad?.id === v.id)
      .sort((a, b) => b.puntuacion - a.puntuacion)[0];

    const severidades: Record<string, Vulnerability['severity']> = {
      CRITICA: 'CRITICAL',
      ALTA: 'HIGH',
      MEDIA: 'MEDIUM',
      BAJA: 'LOW',
      NINGUNA: 'NONE'
    };

    const estados: Record<string, Vulnerability['status']> = {
      ABIERTA: 'OPEN',
      PENDIENTE_REMEDIACION: 'PENDING',
      EN_PROCESO: 'PENDING',
      RESUELTA: 'RESOLVED',
      CERRADA: 'CLOSED'
    };

    return {
      id: v.id,
      cveId: v.codigo,
      title: v.titulo,
      description: v.descripcion ?? '',
      publishedAt: v.fechaDeteccion?.slice(0, 10) ?? '',
      cvssVersion: valoracion?.version ?? '3.1',
      vector: valoracion?.vector ?? '',
      score: valoracion?.puntuacion ?? Number.NaN,
      severity: severidades[valoracion?.severidad] ?? 'NONE',
      status: estados[v.estado],
      assetIds: (v.activos ?? []).map((a: any) => a.id),
      owner: v.responsable ?? '',
      dueDate: v.fechaObjetivo?.slice(0, 10) ?? '',
      evidence: '',
      unrated: !valoracion,
      version: v.version
    };
  }

  // Consultar vulnerabilidades
  vulnerabilities(
    f: VulnFilters, page: number, size: number
  ): Observable<Page<Vulnerability>> {

    if (environment.useMock) {

      let p = new HttpParams()
        .set('page', page)
        .set('size', size);

      const set = (k: string, v: unknown) => {
        if (v !== null && v !== undefined && v !== '') {
          p = p.set(k, String(v));
        }
      };

      set('severity', f.severity);
      set('status', f.status);
      set('assetId', f.assetId);
      set('owner', f.owner?.trim());
      set('minScore', f.minScore);
      set('maxScore', f.maxScore);

      return this.http.get<Page<Vulnerability>>(
        `${this.base}/vulnerabilities`, {params: p}
      );
    }

    return forkJoin({
      vulnerabilidades: this.http.get<any[]>(
        `${this.base}/vulnerabilidades`
      ),
      valoraciones: this.http.get<any[]>(
        `${this.base}/valoraciones`
      )
    }).pipe(
      map(({vulnerabilidades, valoraciones}) => {

        let datos = vulnerabilidades.map(v =>
          this.adaptarVulnerabilidad(v, valoraciones)
        );

        // Filtrar por severidad
        if (f.severity) {
          datos = datos.filter(v =>
            !v.unrated && v.severity === f.severity
          );
        }

        // Filtrar por estado
        if (f.status) {
          datos = datos.filter(v => v.status === f.status);
        }

        // Filtrar por activo
        if (f.assetId != null) {
          datos = datos.filter(v =>
            v.assetIds.includes(Number(f.assetId))
          );
        }

        // Filtrar por responsable
        if (f.owner?.trim()) {
          const responsable = f.owner.trim().toLowerCase();

          datos = datos.filter(v =>
            v.owner.toLowerCase().includes(responsable)
          );
        }

        // Filtrar por puntuación mínima
        if (f.minScore != null) {
          datos = datos.filter(v =>
            !v.unrated && v.score >= Number(f.minScore)
          );
        }

        // Filtrar por puntuación máxima
        if (f.maxScore != null) {
          datos = datos.filter(v =>
            !v.unrated && v.score <= Number(f.maxScore)
          );
        }

        // Ordenar por puntuación CVSS
        datos.sort((a, b) =>
          (b.unrated ? -1 : b.score) -
          (a.unrated ? -1 : a.score)
        );

        // Paginar los resultados
        return {
          items: datos.slice(page * size, (page + 1) * size),
          total: datos.length,
          page: page,
          size: size
        };
      })
    );
  }

  // Consultar el detalle de una vulnerabilidad
  vulnerability(id: number): Observable<Vulnerability> {

    if (environment.useMock) {
      return this.http.get<Vulnerability>(
        `${this.base}/vulnerabilities/${id}`
      );
    }

    return forkJoin({
      vulnerabilidad: this.http.get<any>(
        `${this.base}/vulnerabilidades/${id}`
      ),
      valoraciones: this.http.get<any[]>(
        `${this.base}/valoraciones`
      ),
      historial: this.http.get<any[]>(
        `${this.base}/vulnerabilidades/${id}/remediacion`
      )
    }).pipe(
      map(({vulnerabilidad, valoraciones, historial}) => {

        const resultado = this.adaptarVulnerabilidad(
          vulnerabilidad, valoraciones
        );

        resultado.evidence = historial
          .filter(h => h.evidencia)
          .sort((a, b) => b.id - a.id)[0]?.evidencia ?? '';

        return resultado;
      })
    );
  }


  createVulnerability(v: VulnDraft): Observable<Vulnerability> {

    if (environment.useMock) {
      return this.http.post<Vulnerability>(
        `${this.base}/vulnerabilities`, v
      );
    }

    const severidades = {
      NONE: 'NINGUNA',
      LOW: 'BAJA',
      MEDIUM: 'MEDIA',
      HIGH: 'ALTA',
      CRITICAL: 'CRITICA'
    };

    const datos = {
      codigo: v.cveId,
      titulo: v.title,
      descripcion: v.description,
      fechaDeteccion: v.publishedAt,
      fechaObjetivo: v.dueDate || null,
      estado: 'ABIERTA',
      responsable: v.owner,
      activosIds: v.assetIds,

      valoracion: {
        version: v.cvssVersion,
        vector: v.vector,
        puntuacion: v.score,
        severidad: severidades[v.severity],
        fechaValoracion: new Date().toISOString().slice(0, 10)
      }
    };

    return this.http.get<{
      token: string;
      headerName: string;
    }>(`${this.base}/auth/csrf`).pipe(

      switchMap(csrf => this.http.post<any>(
        `${this.base}/vulnerabilidades`,
        datos,
        {
          headers: {
            [csrf.headerName]: csrf.token
          }
        }
      )),

      switchMap(creada => this.vulnerability(creada.id))
    );
  }


  changeStatus(id: number, c: StatusChange, version?: number): Observable<Vulnerability> {

    if (environment.useMock) {
      return this.http.patch<Vulnerability>(
        `${this.base}/vulnerabilities/${id}/status`, c
      );
    }

    const estados = {
      OPEN: 'ABIERTA',
      PENDING: 'PENDIENTE_REMEDIACION',
      RESOLVED: 'RESUELTA',
      CLOSED: 'CERRADA'
    };

    const datos = {
      version: version,
      estado: estados[c.status],
      comentario: 'Cambio de estado desde la aplicación',
      evidencia: c.evidence
    };

    return this.http.get<{ token: string; headerName: string }>(
      `${this.base}/auth/csrf`
    ).pipe(
      switchMap(csrf => this.http.patch<unknown>(
        `${this.base}/vulnerabilidades/${id}/estado`,
        datos,
        {
          headers: {
            [csrf.headerName]: csrf.token
          }
        }
      )),
      switchMap(() => this.vulnerability(id))
    );
  }


  // Consultar el panel de riesgo
  summary(): Observable<DashboardSummary> {

    if (environment.useMock) {
      return this.http.get<DashboardSummary>(
        `${this.base}/dashboard/summary`
      );
    }

    return forkJoin({
      resumen: this.http.get<any>(
        `${this.base}/dashboard/resumen`
      ),
      vulnerabilidades: this.http.get<any[]>(
        `${this.base}/vulnerabilidades`
      )
    }).pipe(
      map(({resumen, vulnerabilidades}) => {

        const hoy = new Date();
        hoy.setHours(0, 0, 0, 0);

        const vencidas = vulnerabilidades.filter(v =>
          v.fechaObjetivo &&
          (v.estado === 'ABIERTA' ||
            v.estado === 'PENDIENTE_REMEDIACION') &&
          new Date(v.fechaObjetivo.slice(0, 10) + 'T00:00:00') < hoy
        ).length;

        return {
          total: resumen.total,
          overdue: vencidas,
          unrated: resumen.porSeveridad.SIN_VALORACION ?? 0,

          bySeverity: {
            NONE: resumen.porSeveridad.NINGUNA ?? 0,
            LOW: resumen.porSeveridad.BAJA ?? 0,
            MEDIUM: resumen.porSeveridad.MEDIA ?? 0,
            HIGH: resumen.porSeveridad.ALTA ?? 0,
            CRITICAL: resumen.porSeveridad.CRITICA ?? 0
          },

          byStatus: {
            OPEN: resumen.porEstado.ABIERTA ?? 0,
            PENDING: resumen.porEstado.PENDIENTE_REMEDIACION ?? 0,
            RESOLVED: resumen.porEstado.RESUELTA ?? 0,
            CLOSED: resumen.porEstado.CERRADA ?? 0
          }
        };
      })
    );
  }

  // Consultar proveedores
  providers(): Observable<Provider[]> {

    if (environment.useMock) {
      return this.http.get<Provider[]>(
        `${this.base}/providers`
      );
    }

    const criticidades: Record<string, Provider['criticality']> = {
      BAJA: 'LOW',
      MEDIA: 'MEDIUM',
      ALTA: 'HIGH',
      CRITICA: 'CRITICAL'
    };

    return this.http.get<any[]>(
      `${this.base}/proveedores`
    ).pipe(
      map(datos => datos.map((p): Provider => ({
        id: p.id,
        name: p.nombre,
        service: p.servicio,
        criticality: criticidades[p.criticidad],
        contract: p.contrato ?? '',
        reviewDate: p.fechaRevision ?? '',
        contact: p.contacto ?? ''
      })))
    );
  }

  saveProvider(p: Omit<Provider, 'id'> & { id?: number }): Observable<Provider> {

    if (environment.useMock) {
      return this.http.post<Provider>(
        `${this.base}/providers`, p
      );
    }

    const criticidades = {
      LOW: 'BAJA',
      MEDIUM: 'MEDIA',
      HIGH: 'ALTA',
      CRITICAL: 'CRITICA'
    };

    const datos = {
      id: p.id ?? 0,
      nombre: p.name,
      servicio: p.service,
      criticidad: criticidades[p.criticality],
      contrato: p.contract,
      fechaRevision: p.reviewDate || null,
      contacto: p.contact
    };

    return this.http.get<{
      token: string;
      headerName: string;
    }>(`${this.base}/auth/csrf`).pipe(

      switchMap(csrf => {
        const opciones = {
          headers: {
            [csrf.headerName]: csrf.token
          }
        };

        if (p.id) {
          return this.http.put<any>(
            `${this.base}/proveedores/${p.id}`,
            datos, opciones
          );
        }

        return this.http.post<any>(
          `${this.base}/proveedores`,
          datos, opciones
        );
      }),

      map(proveedor => this.convertirProveedorReal(proveedor))
    );
  }

  private convertirProveedorReal(p: any): Provider {
    return {
      id: p.id,
      name: p.nombre,
      service: p.servicio,
      criticality: {
        BAJA: 'LOW',
        MEDIA: 'MEDIUM',
        ALTA: 'HIGH',
        CRITICA: 'CRITICAL'
      }[p.criticidad as string] as Provider['criticality'],
      contract: p.contrato ?? '',
      reviewDate: p.fechaRevision ?? '',
      contact: p.contacto ?? ''
    };
  }

  providerReport(id: number): Observable<ProviderReport> {

    if (environment.useMock) {
      return this.http.get<ProviderReport>(
        `${this.base}/providers/${id}/report`
      );
    }

    return forkJoin({
      informe: this.http.get<any>(
        `${this.base}/proveedores/${id}/informe`
      ),
      activos: this.assets(),
      vulnerabilidades: this.http.get<any[]>(
        `${this.base}/vulnerabilidades`
      ),
      valoraciones: this.http.get<any[]>(
        `${this.base}/valoraciones`
      )
    }).pipe(
      map(({ informe, activos, vulnerabilidades, valoraciones }) => {

        const proveedor = this.convertirProveedorReal(informe.proveedor);

        const pendientes = vulnerabilidades
          .filter(v => informe.pendientes.some(
            (p: any) => p.id === v.id
          ))
          .map(v => this.adaptarVulnerabilidad(v, valoraciones));

        const motivos: string[] = [];

        const hoy = new Date();
        hoy.setHours(0, 0, 0, 0);

        if (proveedor.reviewDate &&
          new Date(proveedor.reviewDate + 'T00:00:00') < hoy) {
          motivos.push('Fecha de revisión vencida');
        }

        if ((proveedor.criticality === 'HIGH' ||
            proveedor.criticality === 'CRITICAL') &&
          pendientes.some(v => v.severity === 'CRITICAL')) {
          motivos.push('Vulnerabilidades críticas pendientes');
        }

        if (informe.requiereRevision && motivos.length === 0) {
          motivos.push('El proveedor requiere revisión');
        }

        return {
          provider: proveedor,
          assets: activos.filter(a => a.providerId === id),
          pending: pendientes,
          atRisk: informe.requiereRevision,
          reasons: motivos
        };
      })
    );
  }
}
