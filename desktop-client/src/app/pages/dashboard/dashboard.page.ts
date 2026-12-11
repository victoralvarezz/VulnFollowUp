import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { SEVERITIES, SEVERITY_LABEL, STATUSES, STATUS_LABEL } from '../../core/labels';
import { DashboardSummary } from '../../core/models';
import { ChartComponent } from '../../shared/chart.component';
import { SeverityBadge } from '../../shared/ui';

@Component({
  selector: 'vf-dashboard', standalone: true,
  imports: [ChartComponent, RouterLink, SeverityBadge],
  template: `
  <div class="page">
    <div class="page-head"><div><h1>Panel de riesgo</h1><p>Estado de las vulnerabilidades por severidad y por fase de remediación.</p></div></div>

    @if (error()) {
      <div class="card" role="alert">
        No se pudo cargar el resumen.
        <button class="btn ghost" type="button" (click)="load()">Reintentar</button>
      </div>
    }

    @if (s(); as s) {
      <section class="kpis" aria-label="Indicadores principales">
        <div class="card kpi"><span class="k">{{ s.total }}</span><span>Vulnerabilidades registradas</span></div>
        <div class="card kpi crit"><span class="k">{{ open() }}</span><span>Sin resolver (abiertas y pendientes)</span></div>
        <div class="card kpi"><span class="k">{{ s.bySeverity.CRITICAL }}</span><span>De severidad crítica</span></div>
        <div class="card kpi" [class.warn]="s.overdue > 0"><span class="k">{{ s.overdue }}</span><span>Con fecha objetivo vencida</span></div>
      </section>

      <section class="card strip" aria-labelledby="p-t">
        <h2 id="p-t">Distribución por severidad</h2>

        @if (s.unrated) {
          <p>{{ s.unrated }} vulnerabilidades pendientes de valoración CVSS.</p>
        }

        <div class="bar" role="img" [attr.aria-label]="stripLabel()">
          @for (r of sevRows(); track r.key) {
            @if (r.value > 0) {
              <span class="seg" [style.flex-grow]="r.value" [style.background]="'var(' + r.solid + ')'"></span>
            }
          }
        </div>

        <ul class="legend">
          @for (r of sevRows(); track r.key) {
            <li><vf-severity [value]="r.key" /> <strong>{{ r.value }}</strong></li>
          }
        </ul>
      </section>

      <div class="grid charts">
        <section class="card" aria-labelledby="g1">
          <h2 id="g1">Vulnerabilidades por severidad</h2>
          <vf-chart kind="bar" [data]="sevData()" label="Gráfico de barras: número de vulnerabilidades por severidad. Los mismos datos están en la tabla inferior." />
        </section>

        <section class="card" aria-labelledby="g2">
          <h2 id="g2">Vulnerabilidades por estado</h2>
          <vf-chart kind="doughnut" [data]="stData()" label="Gráfico circular: número de vulnerabilidades por estado. Los mismos datos están en la tabla inferior." />
        </section>
      </div>

      <section class="card" aria-labelledby="t-t">
        <div class="row between">
          <h2 id="t-t">Datos en tabla</h2>
          <button class="btn ghost" type="button" [attr.aria-expanded]="table()" aria-controls="dtab" (click)="table.set(!table())">
            {{ table() ? 'Ocultar tabla' : 'Mostrar tabla' }}
          </button>
        </div>

        @if (table()) {
          <div id="dtab" class="two">

            <table class="data">
              <caption class="sr-only">Por severidad</caption>
              <thead>
                <tr>
                  <th scope="col">Severidad</th>
                  <th scope="col" class="num">Total</th>
                </tr>
              </thead>
              <tbody>
                @for (r of sevRows(); track r.key) {
                  <tr>
                    <th scope="row">{{ r.label }}</th>
                    <td class="num">{{ r.value }}</td>
                  </tr>
                }
                @if (s.unrated) {
                  <tr>
                    <th scope="row">Sin valoración</th>
                    <td class="num">{{ s.unrated }}</td>
                  </tr>
                }
              </tbody>
            </table>

            <table class="data">
              <caption class="sr-only">Por estado</caption>
              <thead>
                <tr>
                  <th scope="col">Estado</th>
                  <th scope="col" class="num">Total</th>
                </tr>
              </thead>
              <tbody>
                @for (r of stRows(); track r.key) {
                  <tr>
                    <th scope="row">{{ r.label }}</th>
                    <td class="num">{{ r.value }}</td>
                  </tr>
                }
              </tbody>
            </table>

          </div>
        }
      </section>

      <p><a routerLink="/vulnerabilities">Ver todas las vulnerabilidades</a></p>

    } @else if (!error()) {
      <div class="card muted" role="status">Cargando panel…</div>
    }
  </div>`,

  styles: [`
    .kpis {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
      gap: 16px;
      margin-bottom: 16px;
    }

    .kpi {
      display: grid;
      gap: 4px;
      align-content: start;
      margin: 0 !important;
    }

    .kpi .k {
      font-size: 2.5rem;
      font-weight: 700;
      line-height: 1.05;
      font-variant-numeric: tabular-nums;
    }

    .kpi.warn {
      border-color: var(--vf-high-solid);
      box-shadow: inset 4px 0 0 var(--vf-high-solid);
    }

    .kpi.crit {
      box-shadow: inset 4px 0 0 var(--vf-crit-solid);
    }

    .strip .bar {
      display: flex;
      height: 18px;
      border-radius: 999px;
      overflow: hidden;
      margin: 14px 0;
      gap: 2px;
      background: var(--vf-surface-2);
    }

    .seg {
      flex-basis: 0;
      min-width: 6px;
    }

    .legend {
      list-style: none;
      display: flex;
      flex-wrap: wrap;
      gap: 14px 22px;
      padding: 0;
      margin: 0;
    }

    .legend li {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .charts {
      grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
      margin: 16px 0;
    }

    .charts .card + .card {
      margin-top: 0;
    }

    .charts h2 {
      margin-bottom: 12px;
    }

    .between {
      justify-content: space-between;
    }

    .two {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      align-items: start;
      gap: 20px;
      margin-top: 14px;
    }

    .two .data {
      width: 100%;
      min-width: 0;
      max-width: 100%;
      table-layout: fixed;
    }

    .two .data th,
    .two .data td {
      padding: 10px;
      white-space: normal;
      overflow-wrap: break-word;
      box-sizing: border-box;
    }

    .two .data .num {
      width: 70px;
      text-align: right;
    }

    section.card + section.card {
      margin-top: 16px;
    }

    @media (max-width: 850px) {
      .two {
        grid-template-columns: 1fr;
      }
    }
  `],
})
export class DashboardPage {
  private api = inject(ApiService);

  s = signal<DashboardSummary | null>(null);
  error = signal(false);
  table = signal(false);

  private solid: Record<string, string> = {
    CRITICAL: '--vf-crit-solid',
    HIGH: '--vf-high-solid',
    MEDIUM: '--vf-med-solid',
    LOW: '--vf-low-solid',
    NONE: '--vf-none-solid'
  };

  sevRows = computed(() => {
    const s = this.s();
    return SEVERITIES.map(k => ({
      key: k,
      label: SEVERITY_LABEL[k],
      value: s?.bySeverity[k] ?? 0,
      solid: this.solid[k]
    }));
  });

  stRows = computed(() => {
    const s = this.s();
    return STATUSES.map(k => ({
      key: k,
      label: STATUS_LABEL[k],
      value: s?.byStatus[k] ?? 0
    }));
  });

  open = computed(() =>
    (this.s()?.byStatus.OPEN ?? 0) +
    (this.s()?.byStatus.PENDING ?? 0)
  );

  sevData = computed(() => ({
    labels: this.sevRows().map(r => r.label),
    values: this.sevRows().map(r => r.value),
    colors: this.sevRows().map(r => r.solid)
  }));

  stData = computed(() => ({
    labels: this.stRows().map(r => r.label),
    values: this.stRows().map(r => r.value),
    colors: ['--vf-st-open', '--vf-st-pending', '--vf-st-resolved', '--vf-st-closed']
  }));

  stripLabel = computed(() =>
    'Reparto por severidad: ' +
    this.sevRows().map(r => `${r.label} ${r.value}`).join(', ')
  );

  constructor() {
    this.load();
  }

  load() {
    this.error.set(false);
    this.api.summary().subscribe({
      next: s => this.s.set(s),
      error: () => this.error.set(true)
    });
  }
}
