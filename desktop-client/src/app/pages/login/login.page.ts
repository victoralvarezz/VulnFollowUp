import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { IonIcon, IonInput, IonSpinner } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { eye, eyeOff, shieldCheckmark } from 'ionicons/icons';
import { AuthService } from '../../core/auth.service';
import { FieldError } from '../../shared/ui';

addIcons({ eye, eyeOff, shieldCheckmark });

@Component({
  selector: 'vf-login', standalone: true,
  imports: [ReactiveFormsModule, IonInput, IonIcon, IonSpinner, FieldError],
  template: `
  <main id="main" class="login">
    <section class="brand" aria-label="Presentación de VulnFollowUp">
      <div class="logo"><ion-icon name="shield-checkmark" aria-hidden="true"></ion-icon></div>
      <h1>VulnFollowUp</h1>
      <p class="lead">Qué se sabe, quién lo corrige y qué evidencias hay. Todo en un único lugar.</p>
      <ul class="pillars">
        <li>Activos y proveedores TIC al día</li>
        <li>Prioridad según severidad CVSS Base</li>
        <li>Evidencias para el informe del cliente</li>
      </ul>
      <p class="notice">Herramienta defensiva. Solo datos sintéticos o registros públicos.</p>
    </section>

    <section class="panel" aria-labelledby="t">
      <h2 id="t">Iniciar sesión</h2>
      <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
        @if (error()) { <div class="alert" role="alert">{{ error() }}</div> }

        <ion-input label="Usuario" labelPlacement="stacked" fill="outline" formControlName="username"
          autocomplete="username" inputmode="text" aria-describedby="e-user"></ion-input>
        <vf-error id="e-user" [control]="form.controls.username" [messages]="{ required: 'Escribe tu usuario.' }" />

        <ion-input [type]="show() ? 'text' : 'password'" label="Contraseña" labelPlacement="stacked" fill="outline"
          formControlName="password" autocomplete="current-password" aria-describedby="e-pass">
          <button slot="end" type="button" class="eye" (click)="show.set(!show())"
            [attr.aria-label]="show() ? 'Ocultar contraseña' : 'Mostrar contraseña'" [attr.aria-pressed]="show()">
            <ion-icon [name]="show() ? 'eye-off' : 'eye'" aria-hidden="true"></ion-icon>
          </button>
        </ion-input>
        <vf-error id="e-pass" [control]="form.controls.password"
          [messages]="{ required: 'Escribe tu contraseña.', minlength: 'Debe tener al menos 8 caracteres.' }" />

        <button class="btn" type="submit" [disabled]="loading()">
          @if (loading()) { <ion-spinner name="crescent" aria-hidden="true"></ion-spinner> Entrando… } @else { Entrar }
        </button>
      </form>

      <details class="demo">
        <summary>Cuentas de demostración</summary>
        <table>
          <tr><th scope="row">ADMIN</th><td><code>admin</code> · <code>Admin#2026</code></td></tr>
          <tr><th scope="row">ANALYST</th><td><code>analyst</code> · <code>Analyst#2026</code></td></tr>
          <tr><th scope="row">VIEWER</th><td><code>viewer</code> · <code>Viewer#2026</code></td></tr>
        </table>
        <p class="hint">Cuentas de prueba sin datos reales.</p>
      </details>
    </section>
  </main>`,
  styles: [`
    .login { min-height: 100dvh; display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr); background: var(--vf-bg); }
    .brand { background: var(--vf-nav); color: #fff; padding: 64px clamp(24px, 6vw, 88px); display: flex; flex-direction: column; justify-content: center; gap: 16px; }
    .logo { width: 56px; height: 56px; border-radius: 14px; background: var(--vf-nav-active); display: grid; place-items: center; font-size: 30px; }
    .brand h1 { font-size: clamp(2rem, 4vw, 2.75rem); }
    .lead { font-size: 1.25rem; color: #DCE6F2; max-width: 30ch; margin: 0; }
    .pillars { margin: 8px 0 0; padding-left: 20px; color: #DCE6F2; display: grid; gap: 6px; }
    .notice { margin-top: 24px; font-size: .875rem; color: #B8C6D8; }
    .panel { padding: 48px clamp(20px, 5vw, 72px); display: flex; flex-direction: column; justify-content: center; max-width: 560px; width: 100%; margin: 0 auto; }
    form { display: grid; gap: 14px; margin-top: 20px; }
    .btn { justify-content: center; margin-top: 6px; }
    .alert { background: var(--vf-crit-bg); color: var(--vf-crit-fg); padding: 12px 14px; border-radius: var(--vf-radius-sm); font-weight: 700; }
    .eye { background: none; border: 0; padding: 8px; margin-inline-end: 4px; cursor: pointer; color: var(--vf-ink); font-size: 1.25rem; min-width: 44px; min-height: 44px; }
    .demo { margin-top: 28px; border-top: 1px solid var(--vf-border); padding-top: 16px; }
    .demo summary { cursor: pointer; font-weight: 700; padding: 6px 0; }
    .demo table { margin-top: 8px; border-collapse: collapse; } .demo th { text-align: left; padding: 4px 16px 4px 0; } .demo td { padding: 4px 0; }
    @media (max-width: 860px) { .login { grid-template-columns: 1fr; } .brand { padding: 32px 24px; } .lead { font-size: 1.0625rem; } .pillars, .notice { display: none; } }
  `],
})
export class LoginPage {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);
  show = signal(false); loading = signal(false); error = signal('');

  form = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.pattern(/^[a-zA-Z0-9._-]{3,40}$/)]],
    password: ['', [Validators.required, Validators.minLength(8)]],
  });

  async submit() {
    this.error.set('');
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading.set(true);
    try {
      const { username, password } = this.form.getRawValue();
      await this.auth.login(username, password);
      await this.router.navigate(['/dashboard']);
    } catch (e: any) {
      this.error.set(e?.status === 401 ? 'Usuario o contraseña incorrectos. Revisa los datos e inténtalo de nuevo.' : 'No se pudo conectar con el servicio. Inténtalo de nuevo en unos minutos.');
    } finally { this.loading.set(false); }
  }
}
