import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { IonIcon, IonInput, IonModal, IonSelect, IonSelectOption, ToastController } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { add, create, search, swapVertical } from 'ionicons/icons';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { ASSET_STATUS_LABEL, ASSET_TYPES, ASSET_TYPE_LABEL, ENV_LABEL } from '../../core/labels';
import { Asset, AssetDraft, Provider } from '../../core/models';
import { FieldError } from '../../shared/ui';

addIcons({ add, create, search, swapVertical });
type SortKey = 'name' | 'type' | 'owner' | 'environment' | 'status';

@Component({
  selector: 'vf-assets', standalone: true,
  imports: [ReactiveFormsModule, IonIcon, IonInput, IonModal, IonSelect, IonSelectOption, FieldError],
  template: `
  <div class="page">
    <div class="page-head">
      <div><h1>Activos</h1><p>Sistemas, servicios y equipos sobre los que se registran vulnerabilidades. Cada activo tiene un responsable.</p></div>
      @if (auth.canWrite()) { <button class="btn" type="button" (click)="openForm()"><ion-icon name="add" aria-hidden="true"></ion-icon>Nuevo activo</button> }
    </div>

    <div class="row toolbar">
      <ion-input class="q" label="Buscar activo" labelPlacement="stacked" fill="outline" type="search" [value]="q()"
        (ionInput)="q.set($any($event.detail.value ?? ''))" placeholder="Nombre, tipo o responsable"></ion-input>
      <p class="muted" role="status" aria-live="polite">{{ rows().length }} de {{ assets().length }} activos</p>
    </div>

    @if (loading()) { <div class="card muted" role="status">Cargando activos…</div> }
    @else if (loadError()) { <div class="card" role="alert">No se pudieron cargar los activos. <button class="btn ghost" (click)="load()">Reintentar</button></div> }
    @else {
    <div class="table-wrap">
      <table class="data">
        <caption class="sr-only">Listado de activos</caption>
        <thead><tr>
          @for (c of cols; track c.key) {
            <th scope="col" [attr.aria-sort]="sortKey() === c.key ? (asc() ? 'ascending' : 'descending') : 'none'">
              <button type="button" (click)="sortBy(c.key)">{{ c.label }}<ion-icon name="swap-vertical" aria-hidden="true"></ion-icon></button>
            </th>
          }
          <th scope="col">Proveedor TIC</th>
          @if (auth.canWrite()) { <th scope="col"><span class="sr-only">Acciones</span></th> }
        </tr></thead>
        <tbody>
          @for (a of rows(); track a.id) {
            <tr>
              <th scope="row">{{ a.name }}</th>
              <td>{{ typeLabel(a.type) }}</td><td>{{ a.owner }}</td><td>{{ env[a.environment] }}</td>
              <td><span class="badge st" [class.off]="a.status === 'INACTIVE'">{{ statusLabel[a.status] }}</span></td>
              <td>{{ providerName(a.providerId) }}</td>
              @if (auth.canWrite()) { <td class="act">
                <button class="btn ghost" type="button" (click)="openForm(a)"><ion-icon name="create" aria-hidden="true"></ion-icon>Editar<span class="sr-only"> {{ a.name }}</span></button>
                <button class="btn ghost" type="button" (click)="toggle(a)">{{ a.status === 'ACTIVE' ? 'Desactivar' : 'Activar' }}<span class="sr-only"> {{ a.name }}</span></button>
              </td> }
            </tr>
          } @empty {
            <tr><td [attr.colspan]="auth.canWrite() ? 7 : 6" class="empty">Ningún activo coincide con «{{ q() }}». Prueba con otro nombre o limpia la búsqueda.</td></tr>
          }
        </tbody>
      </table>
    </div>
    }
  </div>

  <ion-modal [isOpen]="formOpen()" (didDismiss)="formOpen.set(false)" [keepContentsMounted]="false">
    <ng-template>
      <section class="modal" aria-labelledby="af-t">
        <h2 id="af-t">{{ editing() ? 'Editar activo' : 'Nuevo activo' }}</h2>
        <form [formGroup]="form" (ngSubmit)="save()" novalidate>
          <div class="form-grid">
            <div class="span2">
              <ion-input label="Nombre del activo" labelPlacement="stacked" fill="outline" formControlName="name" aria-describedby="e-name"></ion-input>
              <vf-error id="e-name" [control]="form.controls.name" [messages]="{ required: 'Escribe un nombre.', minlength: 'Usa al menos 3 caracteres.', maxlength: 'Máximo 80 caracteres.' }" />
            </div>
            <div>
              <ion-select label="Tipo" labelPlacement="stacked" fill="outline" interface="popover" formControlName="type" placeholder="Elige un tipo">
                @for (t of types; track t) { <ion-select-option [value]="t">{{ typeLabel(t) }}</ion-select-option> }
              </ion-select>
              <vf-error [control]="form.controls.type" [messages]="{ required: 'Elige el tipo de activo.' }" />
            </div>
            <div>
              <ion-input label="Responsable" labelPlacement="stacked" fill="outline" formControlName="owner" placeholder="nombre.apellido"></ion-input>
              <vf-error [control]="form.controls.owner" [messages]="{ required: 'Indica quién es el responsable.', pattern: 'Usa letras minúsculas, números, punto o guion (3–40).' }" />
            </div>
            <div>
              <ion-select label="Entorno" labelPlacement="stacked" fill="outline" interface="popover" formControlName="environment">
                @for (e of envKeys; track e) { <ion-select-option [value]="e">{{ env[e] }}</ion-select-option> }
              </ion-select>
            </div>
            <div>
              <ion-select label="Estado" labelPlacement="stacked" fill="outline" interface="popover" formControlName="status">
                <ion-select-option value="ACTIVE">Activo</ion-select-option><ion-select-option value="INACTIVE">Inactivo</ion-select-option>
              </ion-select>
            </div>
            <div class="span2">
              <ion-select label="Proveedor TIC (opcional)" labelPlacement="stacked" fill="outline" interface="popover" formControlName="providerId" placeholder="Sin proveedor">
                <ion-select-option [value]="null">Sin proveedor</ion-select-option>
                @for (p of providers(); track p.id) { <ion-select-option [value]="p.id">{{ p.name }}</ion-select-option> }
              </ion-select>
            </div>
          </div>
          @if (saveError()) { <div class="field-error" role="alert">⚠ {{ saveError() }}</div> }
          <div class="row end">
            <button class="btn ghost" type="button" (click)="formOpen.set(false)">Cancelar</button>
            <button class="btn" type="submit" [disabled]="saving()">{{ editing() ? 'Guardar cambios' : 'Crear activo' }}</button>
          </div>
        </form>
      </section>
    </ng-template>
  </ion-modal>`,
  styles: [`
    .toolbar { margin-bottom: 16px; align-items: flex-end; } .q { max-width: 380px; flex: 1 1 260px; }
    .act { white-space: nowrap; text-align: right; } .act .btn { min-height: 40px; padding: 0 12px; }
    .empty { text-align: center; color: var(--vf-muted); padding: 32px 16px !important; } .off { color: var(--vf-muted); border-style: dashed; }
    .modal { padding: 24px; display: grid; gap: 18px; } .modal form { display: grid; gap: 18px; }
    .span2 { grid-column: 1 / -1; } .end { justify-content: flex-end; }
  `],
})
export class AssetsPage {
  private api = inject(ApiService); private fb = inject(FormBuilder); private toast = inject(ToastController);
  auth = inject(AuthService);
  env = ENV_LABEL; envKeys = Object.keys(ENV_LABEL) as (keyof typeof ENV_LABEL)[];
  statusLabel = ASSET_STATUS_LABEL; types = ASSET_TYPES;
  cols: { key: SortKey; label: string }[] = [
    { key: 'name', label: 'Activo' }, { key: 'type', label: 'Tipo' }, { key: 'owner', label: 'Responsable' },
    { key: 'environment', label: 'Entorno' }, { key: 'status', label: 'Estado' },
  ];
  assets = signal<Asset[]>([]); providers = signal<Provider[]>([]);
  loading = signal(true); loadError = signal(false);
  q = signal(''); sortKey = signal<SortKey>('name'); asc = signal(true);
  formOpen = signal(false); editing = signal<Asset | null>(null); saving = signal(false); saveError = signal('');

  rows = computed(() => {
    const q = this.q().trim().toLowerCase(); const k = this.sortKey(); const dir = this.asc() ? 1 : -1;
    return this.assets()
      .filter(a => !q || [a.name, this.typeLabel(a.type), a.owner].some(s => s.toLowerCase().includes(q)))
      .sort((a, b) => String(a[k]).localeCompare(String(b[k]), 'es') * dir);
  });

  form = this.fb.group({
    name: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(3), Validators.maxLength(80)]),
    type: this.fb.nonNullable.control('', Validators.required),
    owner: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(/^[a-z0-9._-]{3,40}$/)]),
    environment: this.fb.nonNullable.control<Asset['environment']>('PRODUCTION'),
    status: this.fb.nonNullable.control<Asset['status']>('ACTIVE'),
    providerId: this.fb.control<number | null>(null),
  });

  constructor() { this.load(); this.api.providers().subscribe(p => this.providers.set(p)); }

  load() {
    this.loading.set(true); this.loadError.set(false);
    this.api.assets().subscribe({ next: a => { this.assets.set(a); this.loading.set(false); }, error: () => { this.loadError.set(true); this.loading.set(false); } });
  }
  typeLabel(t: string) { return ASSET_TYPE_LABEL[t] ?? t; }
  providerName(id: number | null) { return this.providers().find(p => p.id === id)?.name ?? '—'; }
  sortBy(k: SortKey) { if (this.sortKey() === k) this.asc.update(v => !v); else { this.sortKey.set(k); this.asc.set(true); } }

  openForm(a?: Asset) {
    this.editing.set(a ?? null); this.saveError.set('');
    this.form.reset({ name: a?.name ?? '', type: a?.type ?? '', owner: a?.owner ?? '', environment: a?.environment ?? 'PRODUCTION', status: a?.status ?? 'ACTIVE', providerId: a?.providerId ?? null });
    this.formOpen.set(true);
  }
  save() {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const draft = this.form.getRawValue() as AssetDraft; const edit = this.editing();
    this.saving.set(true); this.saveError.set('');
    (edit ? this.api.updateAsset(edit.id, draft) : this.api.createAsset(draft)).subscribe({
      next: () => { this.saving.set(false); this.formOpen.set(false); this.notify(edit ? 'Activo actualizado' : 'Activo creado'); this.load(); },
      error: e => { this.saving.set(false); this.saveError.set(e?.error?.message ?? 'No se pudo guardar el activo.'); },
    });
  }
  toggle(a: Asset) {
    const next = a.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.api.updateAsset(a.id, { ...a, status: next }).subscribe({
      next: () => { this.notify(next === 'ACTIVE' ? 'Activo activado' : 'Activo desactivado'); this.load(); },
      error: e => this.notify(e?.error?.message ?? 'No se pudo cambiar el estado'),
    });
  }
  private async notify(message: string) { (await this.toast.create({ message, duration: 3000, position: 'bottom', color: 'dark' })).present(); }
}
