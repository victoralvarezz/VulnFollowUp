import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards';

/** Rutas con carga diferida: cada pantalla es un fragmento aparte (menos JavaScript en la primera carga). */
export const routes: Routes = [
  { path: 'login', canActivate: [guestGuard], title: 'Iniciar sesión · VulnFollowUp', loadComponent: () => import('./pages/login/login.page').then(m => m.LoginPage) },
  {
    path: '', canActivate: [authGuard], loadComponent: () => import('./pages/shell/shell.page').then(m => m.ShellPage),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', title: 'Panel · VulnFollowUp', loadComponent: () => import('./pages/dashboard/dashboard.page').then(m => m.DashboardPage) },
      { path: 'vulnerabilities', title: 'Vulnerabilidades · VulnFollowUp', loadComponent: () => import('./pages/vulnerabilities/vulnerabilities.page').then(m => m.VulnerabilitiesPage) },
      { path: 'vulnerabilities/:id', title: 'Detalle de vulnerabilidad · VulnFollowUp', loadComponent: () => import('./pages/vulnerabilities/detail.page').then(m => m.VulnDetailPage) },
      { path: 'assets', title: 'Activos · VulnFollowUp', loadComponent: () => import('./pages/assets/assets.page').then(m => m.AssetsPage) },
      { path: 'providers', title: 'Proveedores TIC · VulnFollowUp', loadComponent: () => import('./pages/providers/providers.page').then(m => m.ProvidersPage) },
    ],
  },
  { path: '**', redirectTo: '' },
];
