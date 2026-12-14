import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { MeApi } from '../api/me.api';
import { TabBar } from '../../shared/layout/tab-bar';
import { TryOnIndicator } from '../tryon/tryon-indicator';

/**
 * Marco de las pantallas privadas: la pantalla de cada ruta + la barra inferior común.
 *
 * Una cuenta pendiente de baja solo puede ver su perfil, descargar sus datos y cancelar la baja (el backend
 * rechaza todo lo demás con 403). Por eso, mientras lo esté, se queda en el perfil y sin barra de navegación.
 */
@Component({
  selector: 'app-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, TabBar, TryOnIndicator],
  template: `
    @if (ready()) {
      <router-outlet />
      @if (!pendingDeletion()) {
        <app-tryon-indicator />
        <app-tab-bar />
      }
    }
  `,
})
export class Shell {
  private readonly router = inject(Router);
  private readonly api = inject(MeApi);

  /** No se pinta ninguna pantalla hasta saber el estado de la cuenta (así no lanzan peticiones que se rechazarían). */
  readonly ready = signal(false);
  readonly pendingDeletion = signal(false);

  constructor() {
    this.check();
    this.router.events.pipe(filter(e => e instanceof NavigationEnd), takeUntilDestroyed()).subscribe(e => {
      if (this.pendingDeletion() && !e.urlAfterRedirects.startsWith('/perfil')) {
        void this.router.navigateByUrl('/perfil');
      }
    });
  }

  /** El perfil la llama al pedir o cancelar la baja, para mostrar u ocultar el resto de la app al momento. */
  check(): void {
    this.api.get().subscribe({
      next: me => {
        this.pendingDeletion.set(me.status === 'PENDING_DELETION');
        if (this.pendingDeletion() && !this.router.url.startsWith('/perfil')) {
          void this.router.navigateByUrl('/perfil');
        }
        this.ready.set(true);
      },
      // Si falla (p. ej. sin conexión) se muestra la app igualmente: cada pantalla enseña su propio error
      error: () => this.ready.set(true),
    });
  }
}
