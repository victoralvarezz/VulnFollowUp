import { Injectable, signal } from '@angular/core';

/** Cuenta peticiones HTTP reales (las que no resuelve la caché) y las servidas desde caché. */
@Injectable({ providedIn: 'root' })
export class RequestStats {
  readonly network = signal(0);
  readonly cached = signal(0);
  readonly bytes = signal(0);
  reset() { this.network.set(0); this.cached.set(0); this.bytes.set(0); }
}
