import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './api.service';
import { Role, Session } from './models';

const KEY = 'vfu.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  private router = inject(Router);
  private _session = signal<Session | null>(this.restore());

  readonly session = this._session.asReadonly();
  readonly user = computed(() => this._session()?.user ?? null);
  readonly token = computed(() => this._session()?.token ?? null);
  readonly isLogged = computed(() => !!this._session());
  readonly canWrite = computed(() => ['ADMIN', 'ANALYST'].includes(this._session()?.user.role ?? ''));
  readonly isAdmin = computed(() => this._session()?.user.role === 'ADMIN');

  async login(username: string, password: string) {
    const s = await firstValueFrom(this.api.login(username, password));
    this._session.set(s);
    sessionStorage.setItem(KEY, JSON.stringify(s));   // sessionStorage: se borra al cerrar la pestaña
  }
  logout() {
    this._session.set(null);
    sessionStorage.removeItem(KEY);
    this.router.navigate(['/login']);
  }
  hasRole(...roles: Role[]) { const r = this._session()?.user.role; return !!r && roles.includes(r); }

  private restore(): Session | null {
    try { return JSON.parse(sessionStorage.getItem(KEY) ?? 'null'); } catch { return null; }
  }
}
