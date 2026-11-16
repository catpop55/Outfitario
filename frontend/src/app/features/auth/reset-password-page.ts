import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { messageKeyOf } from '../../core/http/problem';

/** Destino del enlace del email: /auth/restablecer?token=... */
@Component({
  selector: 'app-reset-password-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe],
  template: `
    <main class="auth-page">
      <div class="auth-brand"><span class="logo">Outfit<span>ario</span></span></div>

      <section class="card auth-panel" aria-labelledby="reset-title">
        @if (done()) {
          <h1 id="reset-title">¡Contraseña cambiada!</h1>
          <p>Por seguridad hemos cerrado tu sesión en todos los dispositivos. Entra con la contraseña nueva.</p>
          <a class="btn btn-primary btn-block" routerLink="/auth/login">Iniciar sesión</a>
        } @else if (!token()) {
          <h1 id="reset-title">Enlace incompleto</h1>
          <p class="alert alert-error">{{ 'auth.invalidToken' | transloco }}</p>
          <a class="btn btn-ghost btn-block" routerLink="/auth/olvide">Pedir otro enlace</a>
        } @else {
          <h1 id="reset-title">Elige una contraseña nueva</h1>
          <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
            <div class="field">
              <label for="password">Contraseña nueva</label>
              <div class="password">
                <input id="password" class="input" [type]="show() ? 'text' : 'password'" formControlName="password"
                       autocomplete="new-password" maxlength="128" aria-describedby="password-hint" />
                <button type="button" class="btn btn-ghost show" (click)="show.set(!show())"
                        [attr.aria-pressed]="show()">{{ show() ? 'Ocultar' : 'Ver' }}</button>
              </div>
              <p id="password-hint" class="hint">Mínimo 12 caracteres. Una frase fácil de recordar funciona muy bien.</p>
            </div>
            @if (error(); as key) {
              <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
              @if (key === 'auth.invalidToken') {
                <a class="btn btn-ghost btn-block" routerLink="/auth/olvide">Pedir otro enlace</a>
              }
            }
            <button type="submit" class="btn btn-primary btn-block" [disabled]="form.invalid || sending()">
              {{ sending() ? 'Guardando…' : 'Guardar contraseña' }}
            </button>
          </form>
        }
      </section>
    </main>
  `,
  styles: `
    .password { position: relative; }
    .password .input { padding-right: 84px; }
    .show { position: absolute; top: 50%; right: 4px; transform: translateY(-50%); min-height: 36px; padding: 0 12px; }
    form { display: grid; gap: 16px; }
  `,
})
export class ResetPasswordPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthStore);

  /** Parámetro ?token= de la URL (withComponentInputBinding). */
  readonly token = input<string>();

  readonly show = signal(false);
  readonly sending = signal(false);
  readonly done = signal(false);
  readonly error = signal<string | null>(null);
  readonly form = this.fb.nonNullable.group({
    password: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(128)]],
  });

  async submit(): Promise<void> {
    const token = this.token();
    if (this.form.invalid || !token) return;
    this.sending.set(true);
    this.error.set(null);
    try {
      await this.auth.resetPassword(token, this.form.getRawValue().password);
      this.done.set(true);
    } catch (e) {
      this.error.set(messageKeyOf(e));
    } finally {
      this.sending.set(false);
    }
  }
}
