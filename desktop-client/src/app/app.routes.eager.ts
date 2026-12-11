import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards';
import { AssetsPage } from './pages/assets/assets.page';
import { DashboardPage } from './pages/dashboard/dashboard.page';
import { LoginPage } from './pages/login/login.page';
import { ProvidersPage } from './pages/providers/providers.page';
import { ShellPage } from './pages/shell/shell.page';
import { VulnDetailPage } from './pages/vulnerabilities/detail.page';
import { VulnerabilitiesPage } from './pages/vulnerabilities/vulnerabilities.page';

/** SOLO PARA MEDICIÓN (configuración "baseline"): mismas pantallas pero cargadas todas en el bundle inicial. */
export const routes: Routes = [
  { path: 'login', canActivate: [guestGuard], component: LoginPage },
  {
    path: '', canActivate: [authGuard], component: ShellPage,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: DashboardPage }, { path: 'vulnerabilities', component: VulnerabilitiesPage },
      { path: 'vulnerabilities/:id', component: VulnDetailPage }, { path: 'assets', component: AssetsPage }, { path: 'providers', component: ProvidersPage },
    ],
  },
  { path: '**', redirectTo: '' },
];
