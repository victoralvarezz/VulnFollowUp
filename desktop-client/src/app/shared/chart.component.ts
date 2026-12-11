import { Component, ElementRef, effect, input, viewChild, OnDestroy, inject } from '@angular/core';
import {
  ArcElement, BarController, BarElement, CategoryScale, Chart, DoughnutController, Legend, LinearScale, Tooltip,
} from 'chart.js';
import { ThemeService } from '../core/theme.service';

// Solo se registran los componentes usados: el bundle de gráficos queda mucho más pequeño (sostenibilidad).
Chart.register(BarController, BarElement, DoughnutController, ArcElement, CategoryScale, LinearScale, Tooltip, Legend);

export interface ChartSeries { labels: string[]; values: number[]; colors: string[]; }

@Component({
  selector: 'vf-chart', standalone: true,
  template: `<canvas #cv role="img" [attr.aria-label]="label()"></canvas>`,
  styles: [':host{display:block;position:relative;height:var(--h,260px)} canvas{max-width:100%}'],
})
export class ChartComponent implements OnDestroy {
  kind = input.required<'bar' | 'doughnut'>();
  data = input.required<ChartSeries>();
  label = input.required<string>();
  private cv = viewChild.required<ElementRef<HTMLCanvasElement>>('cv');
  private theme = inject(ThemeService);
  private chart?: Chart;

  constructor() {
    effect(() => { this.theme.mode(); this.render(); });   // se redibuja al cambiar datos o tema
  }
  private css(name: string) { return getComputedStyle(document.documentElement).getPropertyValue(name).trim(); }
  private render() {
    const d = this.data(); const ink = this.css('--vf-ink'); const grid = this.css('--vf-border'); const surface = this.css('--vf-surface');
    this.chart?.destroy();
    const colors = d.colors.map(c => this.css(c) || c);
    this.chart = new Chart(this.cv().nativeElement, {
      type: this.kind(),
      data: { labels: d.labels, datasets: [{ data: d.values, backgroundColor: colors, borderColor: surface, borderWidth: this.kind() === 'doughnut' ? 3 : 0, borderRadius: this.kind() === 'bar' ? 4 : 0 }] },
      options: {
        responsive: true, maintainAspectRatio: false, animation: false,
        plugins: { legend: { display: this.kind() === 'doughnut', position: 'bottom', labels: { color: ink, font: { family: this.css('--vf-font'), size: 13 }, padding: 14 } } },
        scales: this.kind() === 'bar' ? {
          x: { ticks: { color: ink, font: { size: 13 } }, grid: { display: false } },
          y: { beginAtZero: true, ticks: { color: ink, precision: 0 }, grid: { color: grid } },
        } : {},
      },
    });
  }
  ngOnDestroy() { this.chart?.destroy(); }
}
