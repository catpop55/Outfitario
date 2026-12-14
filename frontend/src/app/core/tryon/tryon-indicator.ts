import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { TryOnJobs } from './tryon-jobs';

/**
 * Aviso flotante sobre la barra inferior: mientras se genera una prueba del probador enseña el progreso, y cuando
 * termina avisa de que está lista. Lleva al probador. No sale dentro del propio probador (allí ya se ve todo).
 */
@Component({
  selector: 'app-tryon-indicator',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink],
  template: `
    @if (visible(); as kind) {
      <a class="pill" [class.ready]="kind === 'ready'" routerLink="/probador" aria-live="polite">
        <span aria-hidden="true">🪞</span>
        @if (kind === 'ready') {
          <span>¡Tu prueba está lista!</span>
        } @else {
          <span>Probando… {{ percent() }} %</span>
          <span class="bar" aria-hidden="true"><span [style.width.%]="percent()"></span></span>
        }
      </a>
    }
  `,
  styles: `
    .pill {
      position: fixed;
      left: 18px;
      bottom: calc(var(--tabbar-h) + 18px + env(safe-area-inset-bottom));
      z-index: 12;
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 10px 14px;
      border-radius: 999px;
      background: var(--c-primary-dark);
      color: #fff;
      font-size: 14px;
      text-decoration: none;
      box-shadow: var(--shadow-lg);
    }
    .pill.ready { background: var(--c-primary); }
    .bar { width: 60px; height: 6px; border-radius: 3px; background: rgb(255 255 255 / 25%); overflow: hidden; }
    .bar span { display: block; height: 100%; background: #fff; transition: width 0.6s ease; }
  `,
})
export class TryOnIndicator {
  private readonly jobs = inject(TryOnJobs);
  private readonly router = inject(Router);

  private readonly url = toSignal(
    this.router.events.pipe(filter(e => e instanceof NavigationEnd), map(e => e.urlAfterRedirects)),
    { initialValue: this.router.url },
  );

  readonly percent = computed(() => Math.round(this.jobs.progress() * 100));
  readonly visible = computed<'running' | 'ready' | null>(() => {
    if (this.url().startsWith('/probador')) return null;
    if (this.jobs.running()) return 'running';
    if (this.jobs.job()?.status === 'DONE' && !this.jobs.seen()) return 'ready';
    return null;
  });
}
