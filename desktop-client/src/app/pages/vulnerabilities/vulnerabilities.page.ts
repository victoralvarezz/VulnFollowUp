import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { IonIcon, IonInput, IonModal, IonSelect, IonSelectOption, IonTextarea, ToastController } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { add, close, filter, swapHorizontal } from 'ionicons/icons';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { cvssCoherence, oneDecimal, scoreRange, severityOf } from '../../core/cvss';
import { SEVERITIES, SEVERITY_LABEL, STATUSES, STATUS_LABEL } from '../../core/labels';
import { Asset, CvssVersion, Page, Severity, VulnDraft, VulnFilters, VulnStatus, Vulnerability } from '../../core/models';
import { StatusModalComponent } from '../../shared/status-modal.component';
import { FieldError, SeverityBadge, StatusBadge } from '../../shared/ui';

addIcons({ add, close, filter, swapHorizontal });

@Component({
  selector: 'vf-vulnerabilities', standalone: true,
  imports: [ReactiveFormsModule, RouterLink, IonIcon, IonInput, IonModal, IonSelect, IonSelectOption, IonTextarea,
    FieldError, SeverityBadge, StatusBadge, StatusModalComponent],
  template: `
  <div class="page">
    <div class="page-head">
      <div><h1>Vulnerabilidades</h1><p>Ordenadas por puntuación CVSS Base. Filtra por severidad, estado, activo, responsable o rango de puntuación.</p></div>
      @if (auth.canWrite()) { <button class="btn" type="button" (click)="openCreate()"><ion-icon name="add" aria-hidden="true"></ion-icon>Registrar vulnerabilidad</button> }
    </div>

    <section class="card" aria-labelledby="f-t">
      <h2 id="f-t" class="sr-only">Filtros</h2>
      <form [formGroup]="filters" (ngSubmit)="apply()" class="filters" novalidate>
        <ion-select label="Severidad" labelPlacement="stacked" fill="outline" interface="popover" formControlName="severity">
          <ion-select-option value="">Todas</ion-select-option>
          @for (s of severities; track s) { <ion-select-option [value]="s">{{ sevLabel[s] }}</ion-select-option> }
        </ion-select>
        <ion-select label="Estado" labelPlacement="stacked" fill="outline" interface="popover" formControlName="status">
          <ion-select-option value="">Todos</ion-select-option>
          @for (s of statuses; track s) { <ion-select-option [value]="s">{{ stLabel[s] }}</ion-select-option> }
        </ion-select>
        <ion-select label="Activo" labelPlacement="stacked" fill="outline" interface="popover" formControlName="assetId">
          <ion-select-option [value]="null">Todos</ion-select-option>
          @for (a of assets(); track a.id) { <ion-select-option [value]="a.id">{{ a.name }}</ion-select-option> }
        </ion-select>
        <ion-input label="Responsable" labelPlacement="stacked" fill="outline" formControlName="owner" placeholder="p. ej. ana"></ion-input>
        <div>
          <ion-input label="Puntuación mínima" labelPlacement="stacked" fill="outline" type="number" inputmode="decimal" min="0" max="10" step="0.1" formControlName="minScore" aria-describedby="e-range"></ion-input>
        </div>
        <div>
          <ion-input label="Puntuación máxima" labelPlacement="stacked" fill="outline" type="number" inputmode="decimal" min="0" max="10" step="0.1" formControlName="maxScore" aria-describedby="e-range"></ion-input>
        </div>
        <div class="range-err">
          @if (filters.errors?.['rangeInverted']) { <div class="field-error" role="alert" id="e-range">⚠ La puntuación mínima no puede ser mayor que la máxima.</div> }
          @for (k of ['minScore','maxScore']; track k) { <vf-error [control]="filters.get(k)" [messages]="{ min: 'La puntuación va de 0 a 10.', max: 'La puntuación va de 0 a 10.' }" /> }
        </div>
        <div class="row actions">
          <button class="btn" type="submit"><ion-icon name="filter" aria-hidden="true"></ion-icon>Aplicar filtros</button>
          <button class="btn ghost" type="button" (click)="clear()">Limpiar</button>
        </div>
      </form>
      @if (chips().length) {
        <ul class="chips" aria-label="Filtros activos">
          @for (c of chips(); track c.key) { <li><span class="chip">{{ c.label }}</span></li> }
        </ul>
      }
    </section>

    <p class="muted result" role="status" aria-live="polite">
      @if (!loading()) { {{ data().total }} {{ data().total === 1 ? 'vulnerabilidad' : 'vulnerabilidades' }} · página {{ data().page + 1 }} de {{ pages() }} }
    </p>

    @if (loading()) { <div class="card muted" role="status">Cargando vulnerabilidades…</div> }
    @else if (loadError()) { <div class="card" role="alert">No se pudieron cargar las vulnerabilidades. <button class="btn ghost" type="button" (click)="reload()">Reintentar</button></div> }
    @else {
      <div class="table-wrap">
        <table class="data sev-edge">
          <caption class="sr-only">Vulnerabilidades registradas</caption>
          <thead><tr>
            <th scope="col">Identificador</th><th scope="col">Título</th><th scope="col" class="num">CVSS</th>
            <th scope="col">Severidad</th><th scope="col">Estado</th><th scope="col">Responsable</th><th scope="col">Fecha objetivo</th>
            @if (auth.canWrite()) { <th scope="col"><span class="sr-only">Acciones</span></th> }
          </tr></thead>
          <tbody>
            @for (v of data().items; track v.id) {
              <tr class="edge-{{ v.severity }}">
                <td><a [routerLink]="['/vulnerabilities', v.id]"><code>{{ v.cveId }}</code></a></td>
                <td class="title">{{ v.title }}</td>
                <td class="num"><strong>{{ v.unrated ? '—' : v.score.toFixed(1) }}</strong></td>
                <td>
                  @if (v.unrated) {
                    <span class="muted">Sin valoración</span>
                  } @else {
                    <vf-severity [value]="v.severity" />
                  }
                </td>
                <td><vf-status [value]="v.status" /></td>
                <td>{{ v.owner }}</td><td class="nowrap">{{ v.dueDate }}</td>
                @if (auth.canWrite()) { <td class="act">
                  <button class="btn ghost" type="button" [disabled]="v.status === 'CLOSED'" (click)="statusTarget.set(v)">
                    <ion-icon name="swap-horizontal" aria-hidden="true"></ion-icon>Estado<span class="sr-only"> de {{ v.cveId }}</span></button>
                </td> }
              </tr>
            } @empty {
              <tr><td [attr.colspan]="auth.canWrite() ? 8 : 7" class="empty">Ninguna vulnerabilidad cumple los filtros. Amplía el rango de puntuación o pulsa «Limpiar».</td></tr>
            }
          </tbody>
        </table>
      </div>
      <nav class="pager" aria-label="Paginación">
        <button class="btn ghost" type="button" [disabled]="data().page === 0" (click)="go(data().page - 1)">Anterior</button>
        <span class="muted">Página {{ data().page + 1 }} de {{ pages() }}</span>
        <button class="btn ghost" type="button" [disabled]="data().page + 1 >= pages()" (click)="go(data().page + 1)">Siguiente</button>
      </nav>
    }
  </div>

  <vf-status-modal [vuln]="statusTarget()" (closed)="statusTarget.set(null)" (changed)="onChanged($event)" />

  <ion-modal [isOpen]="createOpen()" (didDismiss)="createOpen.set(false)">
    <ng-template>
      <section class="modal" aria-labelledby="nv-t">
        <h2 id="nv-t">Registrar vulnerabilidad</h2>
        <form [formGroup]="form" (ngSubmit)="create()" novalidate>
          <div class="form-grid">
            <div><ion-input label="Identificador (CVE o interno)" labelPlacement="stacked" fill="outline" formControlName="cveId" placeholder="CVE-2026-12345 o VFU-0027"></ion-input>
              <vf-error [control]="form.controls.cveId" [messages]="{ required: 'Indica el identificador.', pattern: 'Formato CVE-AAAA-NNNN o VFU-NNNN.' }" /></div>
            <div><ion-input label="Fecha de publicación" labelPlacement="stacked" fill="outline" type="date" formControlName="publishedAt"></ion-input>
              <vf-error [control]="form.controls.publishedAt" [messages]="{ required: 'Indica la fecha.' }" /></div>
            <div class="span2"><ion-input label="Título" labelPlacement="stacked" fill="outline" formControlName="title"></ion-input>
              <vf-error [control]="form.controls.title" [messages]="{ required: 'Escribe un título.', minlength: 'Usa al menos 5 caracteres.', maxlength: 'Máximo 120 caracteres.' }" /></div>
            <div class="span2"><ion-textarea label="Descripción" labelPlacement="stacked" fill="outline" formControlName="description" rows="3" [autoGrow]="true"></ion-textarea>
              <vf-error [control]="form.controls.description" [messages]="{ required: 'Describe la vulnerabilidad.', minlength: 'Explica un poco más (al menos 10 caracteres).' }" /></div>
            <div class="span2"><ion-select label="Activos afectados" labelPlacement="stacked" fill="outline" interface="popover" [multiple]="true" formControlName="assetIds" placeholder="Elige uno o varios">
                @for (a of assets(); track a.id) { <ion-select-option [value]="a.id">{{ a.name }}</ion-select-option> }
              </ion-select>
              <vf-error [control]="form.controls.assetIds" [messages]="{ required: 'Elige al menos un activo afectado.' }" /></div>

            <fieldset class="span2 cvss" aria-describedby="cv-h">
              <legend>Valoración CVSS Base</legend>
              <p id="cv-h" class="hint">Obtén el vector y la puntuación con la calculadora oficial de FIRST y pégalos aquí. La aplicación comprueba que sean coherentes.</p>
              <div class="form-grid">
                <ion-select label="Versión" labelPlacement="stacked" fill="outline" interface="popover" formControlName="cvssVersion">
                  <ion-select-option value="3.1">CVSS v3.1</ion-select-option><ion-select-option value="4.0">CVSS v4.0</ion-select-option>
                </ion-select>
                <div><ion-input label="Puntuación Base (0–10)" labelPlacement="stacked" fill="outline" type="number" inputmode="decimal" step="0.1" min="0" max="10" formControlName="score"></ion-input>
                  <vf-error [control]="form.controls.score" [messages]="{ required: 'Indica la puntuación.', min: 'Va de 0 a 10.', max: 'Va de 0 a 10.' }" /></div>
                <div class="span2"><ion-input label="Vector Base" labelPlacement="stacked" fill="outline" formControlName="vector" class="mono" placeholder="CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H"></ion-input>
                  <vf-error [control]="form.controls.vector" [messages]="{ required: 'Pega el vector Base.' }" /></div>
                <div>
                  <ion-select label="Severidad" labelPlacement="stacked" fill="outline" interface="popover" formControlName="severity">
                    @for (s of severities; track s) { <ion-select-option [value]="s">{{ sevLabel[s] }}</ion-select-option> }
                  </ion-select>
                  @if (suggested(); as s) { <p class="hint">Según la puntuación: <strong>{{ sevLabel[s] }}</strong>. <button type="button" class="link" (click)="form.controls.severity.setValue(s)">Usar sugerida</button></p> }
                </div>
              </div>
              @if (form.errors && (form.touched || form.dirty)) {
                <div class="field-error" role="alert">
                  <span>⚠
                  @if (form.errors['vectorPrefix']) { El vector debe empezar por «{{ form.errors['vectorPrefix'].expected }}» para la versión elegida. }
                  @if (form.errors['vectorStructure']) { El vector no tiene las métricas Base esperadas, en orden. }
                  @if (form.errors['severityMismatch']) { La severidad no coincide con la puntuación (debería ser {{ mismatchLabel() }}). }
                  </span>
                </div>
              }
            </fieldset>

            <div><ion-input label="Responsable" labelPlacement="stacked" fill="outline" formControlName="owner"></ion-input>
              <vf-error [control]="form.controls.owner" [messages]="{ required: 'Indica el responsable.', pattern: 'Usa letras minúsculas, números, punto o guion.' }" /></div>
            <div><ion-input label="Fecha objetivo" labelPlacement="stacked" fill="outline" type="date" formControlName="dueDate"></ion-input>
              <vf-error [control]="form.controls.dueDate" [messages]="{ required: 'Indica la fecha objetivo.' }" /></div>
          </div>
          @if (saveError()) { <div class="field-error" role="alert">⚠ {{ saveError() }}</div> }
          <div class="row end">
            <button class="btn ghost" type="button" (click)="createOpen.set(false)">Cancelar</button>
            <button class="btn" type="submit" [disabled]="saving()">Registrar</button>
          </div>
        </form>
      </section>
    </ng-template>
  </ion-modal>`,
  styles: [`
    .filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 14px; align-items: start; }
    .range-err { grid-column: 1 / -1; } .range-err:empty { display: none; } .actions { grid-column: 1 / -1; }
    .chips { list-style: none; display: flex; flex-wrap: wrap; gap: 8px; padding: 0; margin: 14px 0 0; }
    .chip { background: var(--vf-primary-soft); color: var(--vf-ink); padding: 4px 12px; border-radius: 999px; font-size: .875rem; font-weight: 700; }
    .result { margin: 16px 2px 10px; } .title { max-width: 380px; } .act { text-align: right; } .act .btn { min-height: 40px; padding: 0 12px; }
    .empty { text-align: center; color: var(--vf-muted); padding: 32px 16px !important; }
    .pager { display: flex; align-items: center; justify-content: center; gap: 16px; margin-top: 16px; }
    .modal { padding: 24px; display: grid; gap: 18px; max-height: 88dvh; overflow: auto; } .modal form { display: grid; gap: 18px; }
    .span2 { grid-column: 1 / -1; } .end { justify-content: flex-end; }
    .cvss { border: 1px solid var(--vf-border); border-radius: var(--vf-radius-sm); padding: 6px 16px 16px; margin: 0; } .cvss legend { font-weight: 700; padding: 0 6px; } .cvss .hint { margin: 4px 0 16px; }
    .link { all: unset; color: var(--vf-primary); text-decoration: underline; cursor: pointer; font-weight: 700; &:focus-visible { outline: 3px solid var(--vf-focus); } }
    .mono { font-family: var(--vf-mono); }
  `],
})
export class VulnerabilitiesPage {
  private api = inject(ApiService); private fb = inject(FormBuilder); private toast = inject(ToastController);
  auth = inject(AuthService);
  severities = SEVERITIES; statuses = STATUSES; sevLabel = SEVERITY_LABEL; stLabel = STATUS_LABEL;
  readonly size = 10;

  assets = signal<Asset[]>([]);
  data = signal<Page<Vulnerability>>({ items: [], total: 0, page: 0, size: this.size });
  pages = computed(() => Math.max(1, Math.ceil(this.data().total / this.size)));
  loading = signal(true); loadError = signal(false);
  applied = signal<VulnFilters>({});
  statusTarget = signal<Vulnerability | null>(null);
  createOpen = signal(false); saving = signal(false); saveError = signal('');

  filters = this.fb.group({
    severity: this.fb.control<Severity | ''>(''), status: this.fb.control<VulnStatus | ''>(''),
    assetId: this.fb.control<number | null>(null), owner: this.fb.nonNullable.control(''),
    minScore: this.fb.control<number | null>(null, [Validators.min(0), Validators.max(10)]),
    maxScore: this.fb.control<number | null>(null, [Validators.min(0), Validators.max(10)]),
  }, { validators: scoreRange });

  chips = computed(() => {
    const f = this.applied(); const out: { key: string; label: string }[] = [];
    if (f.severity) out.push({ key: 'sev', label: `Severidad: ${SEVERITY_LABEL[f.severity]}` });
    if (f.status) out.push({ key: 'st', label: `Estado: ${STATUS_LABEL[f.status]}` });
    if (f.assetId) out.push({ key: 'as', label: `Activo: ${this.assets().find(a => a.id === f.assetId)?.name ?? f.assetId}` });
    if (f.owner?.trim()) out.push({ key: 'ow', label: `Responsable: ${f.owner.trim()}` });
    if (f.minScore != null) out.push({ key: 'mi', label: `Desde ${f.minScore}` });
    if (f.maxScore != null) out.push({ key: 'ma', label: `Hasta ${f.maxScore}` });
    return out;
  });

  form = this.fb.group({
    cveId: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(/^(CVE-\d{4}-\d{4,}|VFU-\d{4,})$/)]),
    title: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(5), Validators.maxLength(120)]),
    description: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(10)]),
    publishedAt: this.fb.nonNullable.control('', Validators.required),
    cvssVersion: this.fb.nonNullable.control<CvssVersion>('3.1'),
    vector: this.fb.nonNullable.control('', Validators.required),
    score: this.fb.control<number | null>(null, [Validators.required, Validators.min(0), Validators.max(10), oneDecimal]),
    severity: this.fb.nonNullable.control<Severity>('NONE'),
    assetIds: this.fb.nonNullable.control<number[]>([], [Validators.required, Validators.minLength(1)]),
    owner: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(/^[a-z0-9._-]{3,40}$/)]),
    dueDate: this.fb.nonNullable.control('', Validators.required),
  }, { validators: cvssCoherence });

  suggested = signal<Severity | null>(null);
  mismatchLabel() { const e = this.form.errors?.['severityMismatch']?.expected as Severity | undefined; return e ? SEVERITY_LABEL[e] : ''; }

  constructor() {
    this.api.assets().subscribe(a => this.assets.set(a));
    this.reload();
    this.form.controls.score.valueChanges.subscribe(v => {
      const ok = v !== null && !isNaN(Number(v)) && Number(v) >= 0 && Number(v) <= 10;
      this.suggested.set(ok ? severityOf(Number(v)) : null);
    });
  }

  apply() {
    if (this.filters.invalid) { this.filters.markAllAsTouched(); return; }
    const v = this.filters.getRawValue();
    this.applied.set({ ...v, severity: v.severity ?? '', status: v.status ?? '', minScore: v.minScore === null || (v.minScore as any) === '' ? null : Number(v.minScore), maxScore: v.maxScore === null || (v.maxScore as any) === '' ? null : Number(v.maxScore) });
    this.fetch(0);
  }
  clear() { this.filters.reset({ severity: '', status: '', assetId: null, owner: '', minScore: null, maxScore: null }); this.applied.set({}); this.fetch(0); }
  reload() { this.fetch(this.data().page); }
  go(p: number) { this.fetch(p); }
  private fetch(page: number) {
    this.loading.set(true); this.loadError.set(false);
    this.api.vulnerabilities(this.applied(), page, this.size).subscribe({
      next: d => { this.data.set(d); this.loading.set(false); }, error: () => { this.loadError.set(true); this.loading.set(false); },
    });
  }

  onChanged(v: Vulnerability) { this.statusTarget.set(null); this.notify(`${v.cveId} ahora está «${STATUS_LABEL[v.status]}»`); this.reload(); }

  openCreate() {
    this.form.reset({ cveId: '', title: '', description: '', publishedAt: new Date().toISOString().slice(0, 10), cvssVersion: '3.1', vector: '', score: null, severity: 'NONE', assetIds: [], owner: this.auth.user()?.username ?? '', dueDate: '' });
    this.suggested.set(null); this.saveError.set(''); this.createOpen.set(true);
  }
  create() {
    if (this.form.invalid) { this.form.markAllAsTouched(); this.form.markAsDirty(); return; }
    const v = this.form.getRawValue();
    const draft: VulnDraft = { ...v, score: Number(v.score), vector: v.vector.trim() };
    this.saving.set(true); this.saveError.set('');
    this.api.createVulnerability(draft).subscribe({
      next: n => { this.saving.set(false); this.createOpen.set(false); this.notify(`${n.cveId} registrada como Abierta`); this.reload(); },
      error: e => { this.saving.set(false); this.saveError.set(e?.error?.message ?? 'No se pudo registrar la vulnerabilidad.'); },
    });
  }
  private async notify(message: string) { (await this.toast.create({ message, duration: 3500, position: 'bottom', color: 'dark' })).present(); }
}
