import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { MeApi } from '../api/me.api';
import { TabBar } from '../../shared/layout/tab-bar';

/**
 * Marco de las pantallas privadas: la pantalla de cada ruta + la barra inferior común.
 * Si la cuenta está pendiente de baja, avisa en todas las pantallas (salvo en el perfil, que ya lo muestra).
 */
@Component({
  selector: 'app-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, TabBar],
  template: `
    @if (pendingDeletion() && !onProfile()) {
      <a class="deletion-banner" routerLink="/perfil" role="alert">
        Tu cuenta está pendiente de baja. <strong>Toca aquí para cancelarla.</strong>
      </a>
    }
    <router-outlet />
    <app-tab-bar />
  `,
  styles: `
    .deletion-banner {
      display: block; padding: 10px 16px; background: var(--c-error-bg); color: var(--c-error);
      font-size: 14px; text-align: center; text-decoration: none; border-bottom: 1px solid var(--c-error);
    }
  `,
})
export class Shell {
  private readonly router = inject(Router);

  readonly pendingDeletion = signal(false);
  readonly onProfile = signal(this.router.url.startsWith('/perfil'));

  constructor() {
    // Se consulta al entrar y cada vez que se vuelve del perfil (donde se puede cancelar la baja)
    const api = inject(MeApi);
    const check = () => api.get().subscribe({ next: me => this.pendingDeletion.set(me.status === 'PENDING_DELETION') });
    check();
    this.router.events.pipe(filter(e => e instanceof NavigationEnd), takeUntilDestroyed()).subscribe(e => {
      const wasOnProfile = this.onProfile();
      this.onProfile.set(e.urlAfterRedirects.startsWith('/perfil'));
      if (wasOnProfile && !this.onProfile()) check();
    });
  }
}
