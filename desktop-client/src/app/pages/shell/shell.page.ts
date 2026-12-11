import { Component, HostListener, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { IonIcon } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { briefcase, bug, grid, logOut, menu, moon, server, sunny, close } from 'ionicons/icons';
import { AuthService } from '../../core/auth.service';
import { ROLE_LABEL } from '../../core/labels';
import { ThemeService } from '../../core/theme.service';

addIcons({ briefcase, bug, grid, logOut, menu, moon, server, sunny, close });

@Component({
  selector: 'vf-shell', standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IonIcon],
  template: `
  <a class="skip-link" href="#main" (click)="focusMain($event)">Saltar al contenido principal</a>
  <div class="app" [class.open]="open()">
    <aside class="nav" id="nav" aria-label="Navegación principal">
      <div class="brand"><span class="mark" aria-hidden="true"></span><strong>VulnFollowUp</strong></div>
      <nav>
        @for (i of items; track i.path) {
          <a [routerLink]="i.path" routerLinkActive="active" ariaCurrentWhenActive="page" (click)="open.set(false)">
            <ion-icon [name]="i.icon" aria-hidden="true"></ion-icon>{{ i.label }}
          </a>
        }
      </nav>
      <div class="foot">
        <div class="who"><span class="avatar" aria-hidden="true">{{ initial() }}</span>
          <div><strong>{{ auth.user()?.name }}</strong><br><small>{{ role() }}</small></div></div>
        <button class="navbtn" type="button" (click)="auth.logout()"><ion-icon name="log-out" aria-hidden="true"></ion-icon>Cerrar sesión</button>
      </div>
    </aside>

    <div class="main-col">
      <header class="top">
        <button class="btn-icon menu" type="button" (click)="open.set(!open())" aria-controls="nav"
          [attr.aria-expanded]="open()" aria-label="Abrir o cerrar el menú"><ion-icon [name]="open() ? 'close' : 'menu'" aria-hidden="true"></ion-icon></button>
        <span class="crumb">Plataforma de gestión de vulnerabilidades</span>
        <button class="btn-icon" type="button" (click)="theme.toggle()" [attr.aria-pressed]="theme.mode() === 'dark'"
          [attr.aria-label]="theme.mode() === 'dark' ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro'">
          <ion-icon [name]="theme.mode() === 'dark' ? 'sunny' : 'moon'" aria-hidden="true"></ion-icon></button>
      </header>
      <main id="main" tabindex="-1"><router-outlet /></main>
    </div>
  </div>`,
  styles: [`
    :host { display: block; }
    .app { display: grid; grid-template-columns: 264px minmax(0, 1fr); min-height: 100dvh; }
    .nav { background: var(--vf-nav); color: var(--vf-nav-ink); display: flex; flex-direction: column; padding: 20px 14px; position: sticky; top: 0; height: 100dvh; }
    .brand { display: flex; align-items: center; gap: 10px; padding: 4px 10px 22px; color: #fff; font-size: 1.125rem; }
    .mark { width: 28px; height: 28px; border-radius: 8px; background: var(--vf-nav-active); box-shadow: inset 0 0 0 2px rgba(255,255,255,.25); }
    nav { display: grid; gap: 4px; }
    nav a, .navbtn { display: flex; align-items: center; gap: 12px; padding: 0 12px; min-height: 46px; border-radius: 8px; color: inherit; text-decoration: none; background: none; border: 0; font: inherit; cursor: pointer; width: 100%; text-align: left; }
    nav a:hover, .navbtn:hover { background: rgba(255,255,255,.08); }
    nav a.active { background: var(--vf-nav-active); color: #fff; font-weight: 700; }
    nav ion-icon { font-size: 20px; }
    .nav :focus-visible { outline-color: #fff; }
    .foot { margin-top: auto; display: grid; gap: 10px; border-top: 1px solid rgba(255,255,255,.14); padding-top: 14px; }
    .who { display: flex; gap: 10px; align-items: center; padding: 0 6px; } .who small { color: #B8C6D8; }
    .avatar { width: 36px; height: 36px; border-radius: 50%; background: var(--vf-nav-active); color: #fff; display: grid; place-items: center; font-weight: 700; }
    .top { display: flex; align-items: center; gap: 12px; padding: 12px 24px; background: var(--vf-surface); border-bottom: 1px solid var(--vf-border); position: sticky; top: 0; z-index: 5; }
    .crumb { flex: 1; color: var(--vf-muted); }
    .menu { display: none; }
    main { outline: none; }
    @media (max-width: 900px) {
      .app { grid-template-columns: 1fr; }
      .nav { position: fixed; inset: 0 auto 0 0; width: 280px; z-index: 20; transform: translateX(-102%); transition: transform .2s; }
      .open .nav { transform: none; box-shadow: 0 0 0 100vmax rgba(0,0,0,.45); }
      .menu { display: inline-grid; } .top { padding: 10px 14px; } .crumb { display: none; } .top .btn-icon:last-child { margin-left: auto; }
    }
  `],
})
export class ShellPage {
  auth = inject(AuthService);
  theme = inject(ThemeService);
  private router = inject(Router);
  open = signal(false);
  role = computed(() => ROLE_LABEL[this.auth.user()?.role ?? 'VIEWER']);
  initial = computed(() => (this.auth.user()?.name ?? '?').charAt(0).toUpperCase());
  items = [
    { path: '/dashboard', label: 'Panel', icon: 'grid' },
    { path: '/vulnerabilities', label: 'Vulnerabilidades', icon: 'bug' },
    { path: '/assets', label: 'Activos', icon: 'server' },
    { path: '/providers', label: 'Proveedores TIC', icon: 'briefcase' },
  ];
  @HostListener('document:keydown.escape') onEsc() { this.open.set(false); }
  focusMain(e: Event) { e.preventDefault(); document.getElementById('main')?.focus(); }
}
