import { Component, Input, computed, input } from '@angular/core';
import { AbstractControl } from '@angular/forms';
import { IonIcon } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import {
  alertCircle, checkmarkCircle, ellipseOutline, flame, informationCircle, lockClosed, removeCircle, time, warning,
} from 'ionicons/icons';
import { SEVERITY_ICON, SEVERITY_LABEL, STATUS_ICON, STATUS_LABEL } from '../core/labels';
import { Severity, VulnStatus } from '../core/models';

addIcons({ alertCircle, checkmarkCircle, ellipseOutline, flame, informationCircle, lockClosed, removeCircle, time, warning });

@Component({
  selector: 'vf-severity', standalone: true, imports: [IonIcon],
  template: `<span class="badge sev-{{ value() }}"><ion-icon [name]="icon()" aria-hidden="true"></ion-icon>{{ label() }}</span>`,
})
export class SeverityBadge {
  value = input.required<Severity>();
  icon = computed(() => SEVERITY_ICON[this.value()]);
  label = computed(() => SEVERITY_LABEL[this.value()]);
}

@Component({
  selector: 'vf-status', standalone: true, imports: [IonIcon],
  template: `<span class="badge st st-{{ value() }}"><ion-icon [name]="icon()" aria-hidden="true"></ion-icon>{{ label() }}</span>`,
})
export class StatusBadge {
  value = input.required<VulnStatus>();
  icon = computed(() => STATUS_ICON[this.value()]);
  label = computed(() => STATUS_LABEL[this.value()]);
}

/** Mensaje de error accesible: se anuncia (role=alert) al tocar o modificar el campo. */
@Component({
  selector: 'vf-error', standalone: true,
  template: `@if (text(); as t) { <div class="field-error" role="alert" [id]="id">⚠ {{ t }}</div> }`,
})
export class FieldError {
  @Input({ required: true }) control!: AbstractControl | null;
  @Input() messages: Record<string, string> = {};
  @Input() id = '';
  text() {
    const c = this.control;
    if (!c || !c.invalid || !(c.touched || c.dirty)) return '';
    const key = Object.keys(c.errors ?? {})[0];
    return this.messages[key] ?? DEFAULT_MESSAGES[key] ?? 'Revisa este campo.';
  }
}
const DEFAULT_MESSAGES: Record<string, string> = {
  required: 'Este campo es obligatorio.', minlength: 'Es demasiado corto.', maxlength: 'Es demasiado largo.',
  min: 'El valor es demasiado bajo.', max: 'El valor es demasiado alto.', pattern: 'El formato no es válido.',
  oneDecimal: 'Usa como máximo un decimal, por ejemplo 9.8.',
};
