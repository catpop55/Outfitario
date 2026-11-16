import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { messageKeyOf } from '../../core/http/problem';

@Component({
  selector: 'app-login-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe],
  template: `
    <main class="auth-page">
      <div class="auth-brand">
        <span class="logo">Outfit<span>ario</span></span>
        <p>Tu armario inteligente y estilista personal</p>
      </div>

      @if (deletionDate(); as date) {
        <div class="alert alert-info auth-notice" role="status">
          Hemos recibido tu solicitud de baja. Tu cuenta y tus fotos se borrarán el <strong>{{ date }}</strong>.
          Si cambias de idea, inicia sesión antes y pulsa «Cancelar la baja».
        </div>
      }

      <section class="card auth-panel" aria-labelledby="login-title">
        <h1 id="login-title">Iniciar sesión</h1>
        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="field">
            <label for="email">Email</label>
            <input id="email" class="input" type="email" formControlName="email" autocomplete="email"
                   inputmode="email" placeholder="tu@email.com" required />
          </div>

          <div class="field">
            <label for="password">Contraseña</label>
            <input id="password" class="input" type="password" formControlName="password"
                   autocomplete="current-password" required />
            <a class="forgot" routerLink="/auth/olvide">¿Has olvidado tu contraseña?</a>
          </div>

          @if (error(); as key) {
            <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
          }
          <button type="submit" class="btn btn-primary btn-block" [disabled]="form.invalid || sending()">
            {{ sending() ? 'Entrando…' : 'Entrar' }}
          </button>
        </form>
      </section>

      <p>¿Aún no tienes cuenta? <a routerLink="/auth/registro"><strong>Crear una cuenta</strong></a></p>
      <p class="auth-small">Outfitario es solo para mayores de 18 años.</p>
    </main>
  `,
  styles: `
    .forgot { justify-self: end; font-size: 14px; }
    .auth-notice { width: 100%; max-width: 440px; }
  `,
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);

  /** ?baja=<fecha ISO>: se llega aquí justo después de pedir la baja desde el perfil. */
  readonly baja = input<string>();
  readonly deletionDate = computed(() => {
    const iso = this.baja();
    const date = iso ? new Date(iso) : null;
    return date && !isNaN(date.getTime())
      ? date.toLocaleDateString('es-ES', { day: 'numeric', month: 'long', year: 'numeric' })
      : null;
  });

  readonly sending = signal(false);
  readonly error = signal<string | null>(null);
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, Validators.maxLength(128)]],
  });

  async submit(): Promise<void> {
    if (this.form.invalid) return;
    this.sending.set(true);
    this.error.set(null);
    try {
      const { email, password } = this.form.getRawValue();
      await this.auth.login(email, password);
      await this.router.navigateByUrl('/inicio');
    } catch (e) {
      this.error.set(messageKeyOf(e));
    } finally {
      this.sending.set(false);
    }
  }
}
