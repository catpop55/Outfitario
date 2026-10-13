import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { messageKeyOf } from '../../core/http/problem';

/** Destino del enlace del email de verificación: /auth/verificar?token=... */
@Component({
  selector: 'app-verify-email-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe],
  template: `
    <main class="auth-page">
      <div class="auth-brand"><span class="logo">Outfit<span>ario</span></span></div>
      <section class="card auth-panel" role="status">
        @switch (state()) {
          @case ('working') { <h1>Activando tu cuenta…</h1> }
          @case ('done') {
            <h1>¡Cuenta activada!</h1>
            <p>Ya puedes iniciar sesión y empezar a subir tu armario.</p>
            <a class="btn btn-primary btn-block" routerLink="/auth/login">Iniciar sesión</a>
          }
          @case ('error') {
            <h1>No se ha podido activar</h1>
            <p class="alert alert-error">{{ error() | transloco }}</p>
            <a class="btn btn-ghost btn-block" routerLink="/auth/registro">Volver a registrarme</a>
          }
        }
      </section>
    </main>
  `,
})
export class VerifyEmailPage implements OnInit {
  private readonly auth = inject(AuthStore);

  /** Parámetro ?token= de la URL (withComponentInputBinding). */
  readonly token = input<string>();

  readonly state = signal<'working' | 'done' | 'error'>('working');
  readonly error = signal('auth.invalidToken');

  async ngOnInit(): Promise<void> {
    const token = this.token();
    if (!token) {
      this.state.set('error');
      return;
    }
    try {
      await this.auth.verifyEmail(token);
      this.state.set('done');
    } catch (e) {
      this.error.set(messageKeyOf(e));
      this.state.set('error');
    }
  }
}
