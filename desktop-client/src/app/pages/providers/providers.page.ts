import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { IonIcon, IonInput, IonModal, IonSelect, IonSelectOption, ToastController } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { add, create, documentText, warning } from 'ionicons/icons';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { CRITICALITY_LABEL } from '../../core/labels';
import { Criticality, Provider, ProviderReport } from '../../core/models';
import { FieldError, SeverityBadge, StatusBadge } from '../../shared/ui';

addIcons({ add, create, documentText, warning });

@Component({
  selector: 'vf-providers', standalone: true,
  imports: [ReactiveFormsModule, IonIcon, IonInput, IonModal, IonSelect, IonSelectOption, FieldError, SeverityBadge, StatusBadge],
  template: `
  <div class="page">
    <div class="page-head">
      <div><h1>Proveedores TIC</h1><p>Quién presta cada servicio, qué activos cubre y qué vulnerabilidades siguen pendientes. Base para el registro que exige DORA.</p></div>
      @if (auth.isAdmin()) { <button class="btn" type="button" (click)="openForm()"><ion-icon name="add" aria-hidden="true"></ion-icon>Nuevo proveedor</button> }
    </div>

    @if (loading()) { <div class="card muted" role="status">Cargando proveedores…</div> }
    @else {
    <div class="cards">
      @for (p of providers(); track p.id) {
        <article class="card prov" [attr.aria-labelledby]="'p' + p.id">
          <header>
            <h2 id="p{{ p.id }}">{{ p.name }}</h2>
            <span class="badge crit-{{ p.criticality }}">Criticidad {{ critText(p.criticality) }}</span>
          </header>
          <p>{{ p.service }}</p>
          <dl>
            <dt>Contrato</dt><dd><code>{{ p.contract }}</code></dd>
            <dt>Próxima revisión</dt><dd [class.late]="p.reviewDate < today">{{ p.reviewDate }}@if (p.reviewDate < today) { <strong> · vencida</strong> }</dd>
            <dt>Contacto</dt><dd>{{ p.contact }}</dd>
          </dl>
          <div class="row">
            <button class="btn ghost" type="button" (click)="showReport(p)"><ion-icon name="document-text" aria-hidden="true"></ion-icon>Ver informe<span class="sr-only"> de {{ p.name }}</span></button>
            @if (auth.isAdmin()) { <button class="btn ghost" type="button" (click)="openForm(p)"><ion-icon name="create" aria-hidden="true"></ion-icon>Editar<span class="sr-only"> {{ p.name }}</span></button> }
          </div>
        </article>
      }
    </div>
    }
  </div>

  <ion-modal [isOpen]="!!report()" (didDismiss)="report.set(null)">
    <ng-template>
      @if (report(); as r) {
      <section class="modal wide" aria-labelledby="r-t">
        <div><h2 id="r-t">Informe: {{ r.provider.name }}</h2><p class="muted">Vulnerabilidades pendientes (abiertas o pendientes de remediación) en los activos que presta.</p></div>
        @if (r.atRisk) {
          <div class="risk" role="status"><ion-icon name="warning" aria-hidden="true"></ion-icon>
            <div><strong>Proveedor en riesgo</strong><ul>@for (x of r.reasons; track x) { <li>{{ x }}</li> }</ul></div></div>
        } @else { <div class="okbox" role="status">Sin alertas: no se cumple ninguna regla de riesgo.</div> }
        <p><strong>Activos que presta:</strong> {{ assetNames(r) }}</p>
        <div class="table-wrap">
          <table class="data"><caption class="sr-only">Vulnerabilidades pendientes del proveedor</caption>
            <thead><tr><th scope="col">Identificador</th><th scope="col">Título</th><th scope="col" class="num">CVSS</th><th scope="col">Severidad</th><th scope="col">Estado</th><th scope="col">Fecha objetivo</th></tr></thead>
            <tbody>@for (v of r.pending; track v.id) { <tr><td><code>{{ v.cveId }}</code></td><td>{{ v.title }}</td><td class="num"><strong>{{ v.score.toFixed(1) }}</strong></td>
              <td><vf-severity [value]="v.severity" /></td><td><vf-status [value]="v.status" /></td><td>{{ v.dueDate }}</td></tr>
              } @empty { <tr><td colspan="6" class="empty">No hay vulnerabilidades pendientes.</td></tr> }</tbody></table>
        </div>
        <div class="row end"><button class="btn" type="button" (click)="report.set(null)">Cerrar</button></div>
      </section>}
    </ng-template>
  </ion-modal>

  <ion-modal [isOpen]="formOpen()" (didDismiss)="formOpen.set(false)">
    <ng-template>
      <section class="modal" aria-labelledby="pf-t">
        <h2 id="pf-t">{{ editing() ? 'Editar proveedor' : 'Nuevo proveedor TIC' }}</h2>
        <form [formGroup]="form" (ngSubmit)="save()" novalidate>
          <div class="form-grid">
            <div class="span2"><ion-input label="Nombre" labelPlacement="stacked" fill="outline" formControlName="name"></ion-input>
              <vf-error [control]="form.controls.name" [messages]="{ required: 'Escribe el nombre del proveedor.', minlength: 'Usa al menos 3 caracteres.' }" /></div>
            <div class="span2"><ion-input label="Servicio prestado" labelPlacement="stacked" fill="outline" formControlName="service"></ion-input>
              <vf-error [control]="form.controls.service" [messages]="{ required: 'Indica qué servicio presta.' }" /></div>
            <div><ion-select label="Criticidad" labelPlacement="stacked" fill="outline" interface="popover" formControlName="criticality">
                @for (c of critKeys; track c) { <ion-select-option [value]="c">{{ crit[c] }}</ion-select-option> }</ion-select></div>
            <div><ion-input label="Contrato" labelPlacement="stacked" fill="outline" formControlName="contract" placeholder="CT-2026-001"></ion-input>
              <vf-error [control]="form.controls.contract" [messages]="{ required: 'Indica el contrato.', pattern: 'Formato CT-AAAA-NNN.' }" /></div>
            <div><ion-input label="Próxima revisión" labelPlacement="stacked" fill="outline" type="date" formControlName="reviewDate"></ion-input>
              <vf-error [control]="form.controls.reviewDate" [messages]="{ required: 'Indica la fecha de revisión.' }" /></div>
            <div><ion-input label="Contacto (correo)" labelPlacement="stacked" fill="outline" type="email" formControlName="contact"></ion-input>
              <vf-error [control]="form.controls.contact" [messages]="{ required: 'Indica un contacto.', email: 'Escribe un correo válido.' }" /></div>
          </div>
          @if (saveError()) { <div class="field-error" role="alert">⚠ {{ saveError() }}</div> }
          <div class="row end"><button class="btn ghost" type="button" (click)="formOpen.set(false)">Cancelar</button><button class="btn" type="submit">Guardar proveedor</button></div>
        </form>
      </section>
    </ng-template>
  </ion-modal>`,
  styles: [`
    .cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 16px; } .cards .card + .card { margin-top: 0; }
    .prov { display: grid; gap: 12px; align-content: start; } .prov header { display: flex; justify-content: space-between; gap: 12px; align-items: start; } .prov p { margin: 0; color: var(--vf-muted); }
    dl { display: grid; grid-template-columns: max-content 1fr; gap: 6px 14px; margin: 0; } dt { color: var(--vf-muted); } dd { margin: 0; } .late { color: var(--vf-crit-fg); font-weight: 700; }
    .crit-CRITICAL { background: var(--vf-crit-bg); color: var(--vf-crit-fg); } .crit-HIGH { background: var(--vf-high-bg); color: var(--vf-high-fg); }
    .crit-MEDIUM { background: var(--vf-med-bg); color: var(--vf-med-fg); } .crit-LOW { background: var(--vf-low-bg); color: var(--vf-low-fg); }
    .modal { padding: 24px; display: grid; gap: 16px; max-height: 88dvh; overflow: auto; } .modal form { display: grid; gap: 18px; } .span2 { grid-column: 1 / -1; } .end { justify-content: flex-end; }
    .risk { display: flex; gap: 12px; background: var(--vf-crit-bg); color: var(--vf-crit-fg); padding: 14px 16px; border-radius: var(--vf-radius-sm); ion-icon { font-size: 24px; flex: none; } ul { margin: 4px 0 0; padding-left: 18px; } }
    .okbox { background: var(--vf-low-bg); color: var(--vf-low-fg); padding: 12px 16px; border-radius: var(--vf-radius-sm); font-weight: 700; }
    .empty { text-align: center; color: var(--vf-muted); padding: 24px !important; }
  `],
})
export class ProvidersPage {
  private api = inject(ApiService); private fb = inject(FormBuilder); private toast = inject(ToastController);
  auth = inject(AuthService);
  crit = CRITICALITY_LABEL; critKeys = Object.keys(CRITICALITY_LABEL) as Criticality[];
  today = new Date().toISOString().slice(0, 10);
  providers = signal<Provider[]>([]); loading = signal(true);
  report = signal<ProviderReport | null>(null);
  formOpen = signal(false); editing = signal<Provider | null>(null); saveError = signal('');
  critText(c: Criticality) { return CRITICALITY_LABEL[c].toLowerCase(); }
  assetNames(r: ProviderReport) { return r.assets.map(a => a.name).join(', ') || 'ninguno'; }

  form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(3)]], service: ['', Validators.required],
    criticality: ['MEDIUM' as Criticality], contract: ['', [Validators.required, Validators.pattern(/^CT-\d{4}-\d{3}$/)]],
    reviewDate: ['', Validators.required], contact: ['', [Validators.required, Validators.email]],
  });

  constructor() { this.load(); }
  load() { this.api.providers().subscribe(p => { this.providers.set(p); this.loading.set(false); }); }
  showReport(p: Provider) { this.api.providerReport(p.id).subscribe(r => this.report.set(r)); }
  openForm(p?: Provider) {
    this.editing.set(p ?? null); this.saveError.set('');
    this.form.reset({ name: p?.name ?? '', service: p?.service ?? '', criticality: p?.criticality ?? 'MEDIUM', contract: p?.contract ?? '', reviewDate: p?.reviewDate ?? '', contact: p?.contact ?? '' });
    this.formOpen.set(true);
  }
  save() {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const body = { ...this.form.getRawValue(), id: this.editing()?.id };
    this.api.saveProvider(body).subscribe({
      next: async () => { this.formOpen.set(false); this.load(); (await this.toast.create({ message: 'Proveedor guardado', duration: 3000, color: 'dark' })).present(); },
      error: e => this.saveError.set(e?.error?.message ?? 'No se pudo guardar el proveedor.'),
    });
  }
}
