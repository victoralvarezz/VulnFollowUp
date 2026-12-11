import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { SEVERITY_READING } from '../../core/labels';
import { Asset, Vulnerability } from '../../core/models';
import { StatusModalComponent } from '../../shared/status-modal.component';
import { SeverityBadge, StatusBadge } from '../../shared/ui';

@Component({
  selector: 'vf-vuln-detail', standalone: true,
  imports: [RouterLink, SeverityBadge, StatusBadge, StatusModalComponent],
  template: `
  <div class="page">
    <a routerLink="/vulnerabilities" class="back">← Volver al listado</a>
    @if (error()) { <div class="card" role="alert">{{ error() }}</div> }
    @if (v(); as v) {
      <div class="page-head">
        <div><p class="muted"><code>{{ v.cveId }}</code> · publicada el {{ v.publishedAt }}</p><h1>{{ v.title }}</h1></div>
        @if (auth.canWrite() && v.status !== 'CLOSED') { <button class="btn" type="button" (click)="open.set(true)">Cambiar estado</button> }
      </div>

      <div class="layout">
        <section class="card cvss" aria-labelledby="c-t">
          <h2 id="c-t">Valoración CVSS Base</h2>
          @if (v.unrated) {
            <p><strong>Sin valoración</strong></p>
            <p class="muted">Pendiente de valoración CVSS. Todavía no se ha determinado su severidad.</p>
          } @else {
            <div class="score edge-{{ v.severity }}">
              <span class="num"><span class="sr-only">Puntuación </span>{{ v.score.toFixed(1) }}<span class="sr-only"> sobre 10</span></span>
              <div><vf-severity [value]="v.severity" /><p>{{ reading() }}</p></div>
            </div>
            <div class="meter" role="img" [attr.aria-label]="'Puntuación ' + v.score.toFixed(1) + ' de 10'"><span [style.width.%]="v.score * 10"></span></div>
            <dl>
              <dt>Versión</dt><dd>CVSS v{{ v.cvssVersion }}</dd>
              <dt>Vector</dt><dd><code class="vec">{{ v.vector }}</code></dd>
            </dl>
          }
        </section>

        <section class="card" aria-labelledby="g-t">
          <h2 id="g-t">Gestión</h2>
          <dl>
            <dt>Estado</dt><dd><vf-status [value]="v.status" /></dd>
            <dt>Responsable</dt><dd>{{ v.owner }}</dd>
            <dt>Fecha objetivo</dt><dd>{{ v.dueDate }}</dd>
            <dt>Evidencia</dt><dd>{{ v.evidence || 'Sin evidencia registrada todavía.' }}</dd>
          </dl>
        </section>

        <section class="card wide" aria-labelledby="d-t">
          <h2 id="d-t">Descripción</h2><p>{{ v.description }}</p>
          <h3>Activos afectados</h3>
          <ul class="assets">@for (a of affected(); track a.id) { <li><strong>{{ a.name }}</strong> <span class="muted">· {{ a.owner }}</span></li> } @empty { <li class="muted">Sin activos asociados.</li> }</ul>
        </section>
      </div>
      <vf-status-modal [vuln]="open() ? v : null" (closed)="open.set(false)" (changed)="onChanged($event)" />
    } @else if (!error()) { <div class="card muted" role="status">Cargando detalle…</div> }
  </div>`,
  styles: [`
    .back { display: inline-block; margin-bottom: 12px; font-weight: 700; }
    .layout { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; } .layout .card + .card { margin-top: 0; } .wide { grid-column: 1 / -1; }
    @media (max-width: 760px) { .layout { grid-template-columns: 1fr; } }
    .score { display: flex; gap: 18px; align-items: center; margin: 14px 0 10px; padding-left: 16px; box-shadow: inset 5px 0 0 var(--edge); }
    .score .num { font-size: 3.5rem; font-weight: 700; line-height: 1; font-variant-numeric: tabular-nums; } .score p { margin: 6px 0 0; color: var(--vf-muted); }
    .meter { height: 10px; border-radius: 999px; background: var(--vf-surface-2); overflow: hidden; } .meter span { display: block; height: 100%; background: var(--edge, var(--vf-primary)); }
    .cvss .meter span { background: var(--vf-ink); }
    dl { display: grid; grid-template-columns: max-content 1fr; gap: 10px 18px; margin: 18px 0 0; } dt { color: var(--vf-muted); } dd { margin: 0; min-width: 0; }
    .vec { overflow-wrap: anywhere; background: var(--vf-surface-2); padding: 6px 10px; border-radius: var(--vf-radius-sm); display: inline-block; }
    .assets { padding-left: 20px; display: grid; gap: 6px; }
  `],
})
export class VulnDetailPage {
  private api = inject(ApiService); auth = inject(AuthService);
  id = input.required<string>();            // enlazado desde la ruta (withComponentInputBinding)
  v = signal<Vulnerability | null>(null); assets = signal<Asset[]>([]); error = signal(''); open = signal(false);
  reading = computed(() => (this.v() ? SEVERITY_READING[this.v()!.severity] : ''));
  affected = computed(() => this.assets().filter(a => this.v()?.assetIds.includes(a.id)));

  constructor() {
    queueMicrotask(() => {
      this.api.vulnerability(+this.id()).subscribe({ next: v => this.v.set(v), error: e => this.error.set(e?.error?.message ?? 'No se pudo cargar la vulnerabilidad.') });
      this.api.assets().subscribe(a => this.assets.set(a));
    });
  }
  onChanged(v: Vulnerability) { this.v.set(v); this.open.set(false); }
}
