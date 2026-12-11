import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideIonicAngular } from '@ionic/angular/standalone';
import { environment } from '../environments/environment';
import { authInterceptor, cacheInterceptor, unauthorizedInterceptor } from './core/interceptors';
import { mockBackendInterceptor } from './core/mock-backend.interceptor';
import { routes } from './app.routes';

// Orden: auth -> 401 -> caché -> (API simulada, solo en demo/desarrollo) -> red
const interceptors = [authInterceptor, unauthorizedInterceptor, cacheInterceptor, ...(environment.useMock ? [mockBackendInterceptor] : [])];

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors(interceptors)),
    provideIonicAngular({ mode: 'md', animated: true }),
  ],
};
