import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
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
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);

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
