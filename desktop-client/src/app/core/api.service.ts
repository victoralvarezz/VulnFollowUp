import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Asset, AssetDraft, DashboardSummary, Page, Provider, ProviderReport, Session,
  StatusChange, VulnDraft, VulnFilters, Vulnerability,
} from './models';

/** Único punto de acceso HTTP. El cliente nunca toca la base de datos (apartado 8 del enunciado). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private base = environment.apiBase;

  login(username: string, password: string): Observable<Session> {
    return this.http.post<Session>(`${this.base}/auth/login`, { username, password });
  }
  assets(): Observable<Asset[]> { return this.http.get<Asset[]>(`${this.base}/assets`); }
  createAsset(a: AssetDraft) { return this.http.post<Asset>(`${this.base}/assets`, a); }
  updateAsset(id: number, a: AssetDraft) { return this.http.put<Asset>(`${this.base}/assets/${id}`, a); }

  vulnerabilities(f: VulnFilters, page: number, size: number): Observable<Page<Vulnerability>> {
    let p = new HttpParams().set('page', page).set('size', size);
    const set = (k: string, v: unknown) => { if (v !== null && v !== undefined && v !== '') p = p.set(k, String(v)); };
    set('severity', f.severity); set('status', f.status); set('assetId', f.assetId);
    set('owner', f.owner?.trim()); set('minScore', f.minScore); set('maxScore', f.maxScore);
    return this.http.get<Page<Vulnerability>>(`${this.base}/vulnerabilities`, { params: p });
  }
  vulnerability(id: number) { return this.http.get<Vulnerability>(`${this.base}/vulnerabilities/${id}`); }
  createVulnerability(v: VulnDraft) { return this.http.post<Vulnerability>(`${this.base}/vulnerabilities`, v); }
  changeStatus(id: number, c: StatusChange) { return this.http.patch<Vulnerability>(`${this.base}/vulnerabilities/${id}/status`, c); }
  summary() { return this.http.get<DashboardSummary>(`${this.base}/dashboard/summary`); }

  providers() { return this.http.get<Provider[]>(`${this.base}/providers`); }
  saveProvider(p: Omit<Provider, 'id'> & { id?: number }) { return this.http.post<Provider>(`${this.base}/providers`, p); }
  providerReport(id: number) { return this.http.get<ProviderReport>(`${this.base}/providers/${id}/report`); }
}
