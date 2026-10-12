import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthStore } from '../../core/auth/auth.store';

@Component({
  selector: 'app-login-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <h1>Iniciar sesión</h1>
    <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
      <label for="email">Email</label>
      <input id="email" type="email" formControlName="email" autocomplete="email" required />

      <label for="password">Contraseña</label>
      <input id="password" type="password" formControlName="password" autocomplete="current-password" required />

      @if (error()) {
        <p role="alert">Email o contraseña incorrectos.</p>
      }
      <button type="submit" [disabled]="form.invalid || sending()">Entrar</button>
    </form>
    <a routerLink="/auth/registro">Crear una cuenta</a>
  `,
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);

  readonly sending = signal(false);
  readonly error = signal(false);
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, Validators.maxLength(128)]],
  });

  async submit(): Promise<void> {
    if (this.form.invalid) return;
    this.sending.set(true);
    this.error.set(false);
    try {
      const { email, password } = this.form.getRawValue();
      await this.auth.login(email, password);
      await this.router.navigateByUrl('/inicio');
    } catch {
      this.error.set(true);
    } finally {
      this.sending.set(false);
    }
  }
}
