import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { messageKeyOf } from '../../core/http/problem';

/** «He olvidado mi contraseña»: pide el email y envía el enlace para elegir otra. */
@Component({
  selector: 'app-forgot-password-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe],
  template: `
    <main class="auth-page">
      <div class="auth-brand"><span class="logo">Outfit<span>ario</span></span></div>

      <section class="card auth-panel" aria-labelledby="forgot-title">
        <h1 id="forgot-title">¿Has olvidado tu contraseña?</h1>
        @if (sent()) {
          <p class="alert alert-success" role="status">
            Si hay una cuenta con ese email, te acabamos de enviar un enlace para elegir una contraseña nueva.
            Caduca en 1 hora.
          </p>
          <p class="auth-small">¿No te llega? Mira en la carpeta de spam o vuelve a pedirlo en unos minutos.</p>
          <a class="btn btn-primary btn-block" routerLink="/auth/login">Volver a iniciar sesión</a>
        } @else {
          <p>Escribe tu email y te enviaremos un enlace para crear una nueva.</p>
          <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
            <div class="field">
              <label for="email">Email</label>
              <input id="email" class="input" type="email" formControlName="email" autocomplete="email"
                     inputmode="email" placeholder="tu@email.com" required />
            </div>
            @if (error(); as key) {
              <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
            }
            <button type="submit" class="btn btn-primary btn-block" [disabled]="form.invalid || sending()">
              {{ sending() ? 'Enviando…' : 'Enviarme el enlace' }}
            </button>
          </form>
        }
      </section>

      <p><a routerLink="/auth/login">Volver a iniciar sesión</a></p>
    </main>
  `,
})
export class ForgotPasswordPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthStore);

  readonly sending = signal(false);
  readonly sent = signal(false);
  readonly error = signal<string | null>(null);
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
  });

  async submit(): Promise<void> {
    if (this.form.invalid) return;
    this.sending.set(true);
    this.error.set(null);
    try {
      await this.auth.forgotPassword(this.form.getRawValue().email);
      this.sent.set(true);
    } catch (e) {
      this.error.set(messageKeyOf(e));
    } finally {
      this.sending.set(false);
    }
  }
}
