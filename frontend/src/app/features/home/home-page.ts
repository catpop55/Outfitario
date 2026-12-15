import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Me, MeApi } from '../../core/api/me.api';
import { GenerateResult, OutfitApi } from '../../core/api/outfit.api';
import { messageKeyOf } from '../../core/http/problem';
import { FeedbackEvent, OutfitCard } from '../outfits/outfit-card';

/** Inicio: saludo, outfit del día y accesos rápidos. */
@Component({
  selector: 'app-home-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, OutfitCard],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="logo" routerLink="/inicio">Outfit<span>ario</span></a>
      <a class="profile-link" routerLink="/perfil">
        <span class="label">Mi perfil</span>
        <span class="avatar" aria-hidden="true">{{ initial() }}</span>
      </a>
    </div>

    <main class="page-content">
      <header class="hello">
        <h1>Hola{{ me() ? ', ' + me()!.displayName : '' }} 👋</h1>
        <p>{{ today }}</p>
      </header>

      @if (me(); as m) {
        @if (m.stats.garments < 3) {
          <section class="card start">
            <h2>Empieza por tu armario</h2>
            <p>Hazle una foto a algo de arriba, algo de abajo y unos zapatos, y te propondremos tu primer outfit.</p>
            <a class="btn btn-primary" routerLink="/armario">Añadir prendas</a>
          </section>
        }
        @if (m.stats.drafts > 0) {
          <a class="alert alert-info drafts" routerLink="/armario">
            Tienes {{ m.stats.drafts }} {{ m.stats.drafts === 1 ? 'prenda' : 'prendas' }} sin terminar de revisar →
          </a>
        }
      }

      <h2 class="section-title">Tu outfit de hoy</h2>
      @if (loading()) {
        <div class="loading" role="status"><div class="spinner spinner-dark"></div>Eligiendo qué ponerte…</div>
      } @else if (problem(); as key) {
        <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
      } @else if (todayOutfit(); as r) {
        @if (r.outfits.length) {
          <app-outfit-card [outfit]="r.outfits[0]" mode="idea" [busy]="busy()" (feedback)="onFeedback($event)" />
          <a class="btn btn-ghost btn-block more" routerLink="/outfits">Ver más ideas</a>
        } @else {
          <div class="card empty">
            <p>Cuando tengas una parte de arriba, una de abajo (o un vestido) y calzado, aquí verás tu outfit del día.</p>
          </div>
        }
      }

      <h2 class="section-title">Te puede interesar</h2>
      <div class="shortcuts">
        <a class="card shortcut" routerLink="/que-me-falta">
          <span aria-hidden="true">🧩</span>
          <strong>¿Qué me falta?</strong>
          <small>Los básicos que más outfits nuevos te darían</small>
        </a>
        <a class="card shortcut" routerLink="/tienda">
          <span aria-hidden="true">🛍️</span>
          <strong>Modo tienda</strong>
          <small>Hazle una foto antes de comprar</small>
        </a>
      </div>

      @if (me(); as m) {
        <h2 class="section-title">Tu armario</h2>
        <ul class="stats">
          <li><a routerLink="/armario"><strong>{{ m.stats.garments }}</strong> prendas</a></li>
          <li><a routerLink="/outfits"><strong>{{ m.stats.savedOutfits }}</strong> outfits guardados</a></li>
          <li><a routerLink="/perfil"><strong>{{ m.stats.timesWorn }}</strong> usos anotados</a></li>
        </ul>
      }
    </main>

    @if (toast(); as message) {
      <div class="toast" role="status">{{ message }}</div>
    }
  `,
  styles: `
    .hello h1 { font-size: 26px; }
    .hello p { margin: 4px 0 0; color: var(--c-text-2); }
    .hello p::first-letter { text-transform: uppercase; }
    .profile-link {
      display: flex; align-items: center; gap: 8px; color: var(--c-primary-dark); font-weight: 600;
      font-size: 14px; text-decoration: none;
    }
    .avatar {
      display: grid; place-items: center; width: 38px; height: 38px; border-radius: 50%;
      background: var(--c-primary); color: #fff; font-weight: 700; font-size: 16px;
    }
    .start { margin-top: 16px; padding: 16px; h2 { font-size: 18px; } p { margin: 6px 0 12px; color: var(--c-text-2); } }
    .drafts { display: block; margin-top: 16px; text-decoration: none; }
    .more { margin-top: 10px; }
    .shortcuts { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
    .shortcut {
      display: grid; gap: 2px; padding: 12px; color: inherit; text-decoration: none;
      span { font-size: 24px; } strong { color: var(--c-primary-dark); } small { color: var(--c-text-2); font-size: 12px; }
    }
    .stats {
      display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin: 0; padding: 0; list-style: none;
      a { display: block; padding: 12px; border: 1px solid var(--c-border); border-radius: var(--radius-m);
          background: var(--c-surface); color: var(--c-text-2); font-size: 13px; text-decoration: none; }
      strong { display: block; font-size: 22px; color: var(--c-primary-dark); }
    }
    .empty { padding: 16px; p { margin: 0; color: var(--c-text-2); } }
    .loading { padding: 32px 0; text-align: center; color: var(--c-text-2); }
  `,
})
export class HomePage implements OnInit {
  private readonly meApi = inject(MeApi);
  private readonly outfits = inject(OutfitApi);

  readonly today = new Date().toLocaleDateString('es-ES', { weekday: 'long', day: 'numeric', month: 'long' });
  readonly me = signal<Me | null>(null);
  /** Inicial del nombre para el botón del perfil (arriba a la derecha). */
  readonly initial = computed(() => this.me()?.displayName?.trim().charAt(0).toUpperCase() || '👤');
  readonly todayOutfit = signal<GenerateResult | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly problem = signal<string | null>(null);
  readonly toast = signal<string | null>(null);
  private toastTimer?: ReturnType<typeof setTimeout>;

  async ngOnInit(): Promise<void> {
    this.meApi.get().subscribe({ next: m => this.me.set(m), error: () => this.me.set(null) });
    try {
      this.todayOutfit.set(await firstValueFrom(this.outfits.generate({ occasionCode: 'CASUAL_DAY', count: 1 })));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.loading.set(false);
    }
  }

  async onFeedback(event: FeedbackEvent): Promise<void> {
    this.busy.set(true);
    try {
      const updated = await firstValueFrom(this.outfits.feedback(event.outfit.id, event.type, event.reason));
      this.todayOutfit.update(r => r && { ...r, outfits: [updated] });
      this.showToast(event.type === 'WEAR' ? '¡A disfrutarlo! Hemos sumado un uso a cada prenda'
        : event.type === 'SAVE' ? 'Guardado en tus outfits' : '¡Gracias! Así aprendemos lo que te gusta');
      if (event.type === 'WEAR' || event.type === 'SAVE') {
        this.meApi.get().subscribe(m => this.me.set(m));
      }
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(false);
    }
  }

  private showToast(message: string): void {
    clearTimeout(this.toastTimer);
    this.toast.set(message);
    this.toastTimer = setTimeout(() => this.toast.set(null), 3500);
  }
}
