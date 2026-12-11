import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { IonInput, IonModal, IonTextarea } from '@ionic/angular/standalone';
import { ApiService } from '../core/api.service';
import { STATUS_LABEL, TRANSITIONS } from '../core/labels';
import { VulnStatus, Vulnerability } from '../core/models';
import { FieldError, SeverityBadge } from './ui';
import { environment } from '../../environments/environment';

/** Modal de cambio de estado con evidencia (CU4). Solo ofrece las transiciones válidas del ciclo de remediación. */
@Component({
  selector: 'vf-status-modal', standalone: true,
  imports: [ReactiveFormsModule, IonModal, IonInput, IonTextarea, FieldError, SeverityBadge],
  template: `
  <ion-modal [isOpen]="!!vuln()" (didDismiss)="closed.emit()">
    <ng-template>
      @if (vuln(); as v) {
      <section class="modal" aria-labelledby="sm-t">
        <div>
          <h2 id="sm-t">Cambiar estado</h2>
          <p class="muted"><code>{{ v.cveId }}</code> · {{ v.title }} <vf-severity [value]="v.severity" /></p>
        </div>

        @if (options().length === 0) {
          <p class="note">Esta vulnerabilidad está cerrada y ya no admite cambios de estado.</p>
          <div class="row end"><button class="btn" type="button" (click)="closed.emit()">Entendido</button></div>
        } @else {
        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <fieldset>
            <legend>Nuevo estado</legend>
            @for (o of options(); track o) {
              <label class="opt"><input type="radio" formControlName="status" [value]="o" /> <span>{{ labels[o] }}</span></label>
            }
            <vf-error [control]="form.controls.status" [messages]="{ required: 'Elige un estado.' }" />
          </fieldset>

          <div>
            <ion-textarea label="Evidencia" labelPlacement="stacked" fill="outline" formControlName="evidence" [counter]="true" maxlength="500"
              [placeholder]="needsEvidence() ? 'Describe qué se hizo y cómo se comprobó' : 'Opcional: añade una nota breve'" [autoGrow]="true" rows="3"></ion-textarea>
            <vf-error [control]="form.controls.evidence" [messages]="{ required: 'Para resolver o cerrar hace falta una evidencia breve.', minlength: 'Explica un poco más (al menos 10 caracteres).' }" />
          </div>
          <div>
            <ion-input label="Responsable" labelPlacement="stacked" fill="outline" formControlName="owner"></ion-input>
            <vf-error [control]="form.controls.owner" [messages]="{ required: 'Indica el responsable.', pattern: 'Usa letras minúsculas, números, punto o guion.' }" />
          </div>
          @if (error()) { <div class="field-error" role="alert">⚠ {{ error() }}</div> }
          <div class="row end">
            <button class="btn ghost" type="button" (click)="closed.emit()">Cancelar</button>
            <button class="btn" type="submit" [disabled]="saving()">Guardar cambio</button>
          </div>
        </form>
        }
      </section>
      }
    </ng-template>
  </ion-modal>`,
  styles: [`
    .modal { padding: 24px; display: grid; gap: 18px; } form { display: grid; gap: 18px; }
    fieldset { border: 1px solid var(--vf-border); border-radius: var(--vf-radius-sm); padding: 10px 16px 14px; margin: 0; }
    legend { font-weight: 700; padding: 0 6px; }
    .opt { display: flex; align-items: center; gap: 12px; min-height: 44px; cursor: pointer; }
    .opt input { width: 22px; height: 22px; accent-color: var(--vf-primary); }
    .end { justify-content: flex-end; } .note { background: var(--vf-surface-2); padding: 12px; border-radius: var(--vf-radius-sm); margin: 0; }
  `],
})
export class StatusModalComponent {
  private api = inject(ApiService); private fb = inject(FormBuilder);
  vuln = input<Vulnerability | null>(null);
  closed = output<void>(); changed = output<Vulnerability>();
  labels = STATUS_LABEL; saving = signal(false); error = signal('');
  options = computed(() => { const v = this.vuln(); return v ? TRANSITIONS[v.status] : []; });

  form = this.fb.group({
    status: this.fb.control<VulnStatus | null>(null, Validators.required),
    evidence: this.fb.nonNullable.control('', Validators.maxLength(500)),
    owner: this.fb.nonNullable.control(
      { value: '', disabled: !environment.useMock },
      Validators.required
    ),
  });
  needsEvidence = signal(false);

  constructor() {
    effect(() => {
      const v = this.vuln();
      if (v) { this.form.reset({ status: null, evidence: v.evidence, owner: v.owner }); this.error.set(''); this.needsEvidence.set(false); }
    });
    // La evidencia es obligatoria al resolver o cerrar (regla de negocio CU4).
    this.form.controls.status.valueChanges.subscribe(s => {
      const need = s === 'RESOLVED' || s === 'CLOSED'; this.needsEvidence.set(need);
      const c = this.form.controls.evidence;
      c.setValidators(need ? [Validators.required, Validators.minLength(10), Validators.maxLength(500)] : [Validators.maxLength(500)]);
      c.updateValueAndValidity();
    });
  }

  submit() {
    const v = this.vuln(); if (!v) return;
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const { status, evidence, owner } = this.form.getRawValue();
    this.saving.set(true); this.error.set('');
    this.api.changeStatus(v.id, {
      status: status!,
      evidence: evidence.trim(),
      owner
    }, v.version).subscribe({
      next: updated => { this.saving.set(false); this.changed.emit(updated); },
      error: e => { this.saving.set(false); this.error.set(e?.error?.message ?? 'No se pudo cambiar el estado.'); },
    });
  }
}
