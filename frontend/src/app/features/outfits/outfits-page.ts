import { afterNextRender, ChangeDetectionStrategy, Component, effect, ElementRef, inject, Injector, input, OnInit, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { CatalogApi } from '../../core/api/catalog.api';
import { Garment, GarmentApi, Slot } from '../../core/api/garment.api';
import { GenerateResult, Outfit, OutfitApi } from '../../core/api/outfit.api';
import { messageKeyOf } from '../../core/http/problem';
import { FeedbackEvent, OutfitCard } from './outfit-card';

interface WeatherOption {
  label: string;
  temperatureC: number | null;
}

/** «Outfits»: pedir ideas al motor (por ocasión y tiempo) y consultar los guardados. */
@Component({
  selector: 'app-outfits-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, OutfitCard],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="logo" routerLink="/inicio">Outfit<span>ario</span></a>
    </div>

    <main class="page-content">
      <h1>Outfits</h1>

      <div class="tabs" role="tablist">
        <button type="button" role="tab" [attr.aria-selected]="tab() === 'ideas'" [class.on]="tab() === 'ideas'"
                (click)="tab.set('ideas')">Ideas</button>
        <button type="button" role="tab" [attr.aria-selected]="tab() === 'saved'" [class.on]="tab() === 'saved'"
                (click)="showSaved()">Guardados</button>
      </div>

      @if (tab() === 'ideas') {
        @if (pinned(); as p) {
          <p class="alert alert-info pinned">
            Outfits con: <strong>{{ p.name || ('catalog.category.' + p.categoryCode | transloco) }}</strong>
            <button type="button" class="btn btn-ghost" (click)="unpin()">Quitar</button>
          </p>
        }

        <h2 class="section-title">¿Para qué?</h2>
        <div class="chips scroll" role="group" aria-label="Ocasión">
          @for (o of occasions(); track o.code) {
            <button type="button" class="chip" [class.on]="occasion() === o.code" [attr.aria-pressed]="occasion() === o.code"
                    (click)="occasion.set(o.code); generate()">{{ 'catalog.occasion.' + o.code | transloco }}</button>
          }
        </div>

        <h2 class="section-title">¿Qué tiempo hace?</h2>
        <div class="chips" role="group" aria-label="Tiempo">
          @for (w of weatherOptions; track w.label) {
            <button type="button" class="chip" [class.on]="temperature() === w.temperatureC"
                    [attr.aria-pressed]="temperature() === w.temperatureC"
                    (click)="temperature.set(w.temperatureC); generate()">{{ w.label }}</button>
          }
        </div>

        <button type="button" class="btn btn-accent btn-block generate" (click)="generate()" [disabled]="loading()">
          {{ loading() ? 'Combinando tu armario…' : '✦ Proponer otros outfits' }}
        </button>

        @if (problem(); as key) {
          <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
        }

        @if (result(); as r) {
          @if (r.missing.length) {
            <div class="card empty">
              <p><strong>Aún no hay prendas suficientes para esta ocasión.</strong></p>
              <p>Falta: @for (s of r.missing; track s; let last = $last) { {{ missingLabel(s) }}{{ last ? '.' : ', ' }} }</p>
              <a class="btn btn-primary" routerLink="/armario">Añadir prendas</a>
            </div>
          } @else {
            @if (r.lowScores) {
              <p class="alert alert-info">Con tu armario actual no salen combinaciones muy redondas para esta ocasión. Estas son las mejores.</p>
            }
            <div class="list" aria-live="polite">
              @for (o of r.outfits; track o.id) {
                <app-outfit-card [outfit]="o" mode="idea" [busy]="busy() === o.id" (feedback)="onFeedback($event)" />
              }
            </div>
          }
        }
      } @else {
        @if (saved(); as list) {
          @if (list.length === 0) {
            <div class="card empty">
              <p><strong>Aún no has guardado ningún outfit.</strong></p>
              <p>Pulsa «Guardar» o «Me lo pongo hoy» en una idea que te guste.</p>
            </div>
          }
          <div class="list">
            @for (o of list; track o.id) {
              <app-outfit-card [outfit]="o" mode="saved" [busy]="busy() === o.id" (feedback)="onFeedback($event)"
                               (removed)="remove($event)" (favoriteToggled)="toggleFavorite($event)" />
            }
          </div>
        } @else {
          <div class="loading" role="status"><div class="spinner spinner-dark"></div>Cargando…</div>
        }
      }
    </main>

    @if (toast(); as message) {
      <div class="toast" role="status">{{ message }}</div>
    }
  `,
  styles: `
    h1 { font-size: 26px; }
    .tabs {
      display: grid; grid-template-columns: 1fr 1fr; gap: 4px; margin: 14px 0 4px; padding: 4px;
      border-radius: var(--radius-m); background: #efe9f5;
      button { min-height: 40px; border: 0; border-radius: 10px; background: none; font-weight: 600; color: var(--c-text-2); cursor: pointer; }
      .on { background: var(--c-surface); color: var(--c-primary-dark); box-shadow: var(--shadow); }
    }
    .section-title { margin-top: 16px; }
    .chips { display: flex; flex-wrap: wrap; gap: 8px; padding: 4px 0; }
    /* En móvil la fila se desplaza con el dedo; los bordes se difuminan para que se note que hay más ocasiones */
    .chips.scroll {
      flex-wrap: nowrap; margin: 0 -16px; padding: 4px 16px 8px; overflow-x: auto; scrollbar-width: none;
      mask-image: linear-gradient(to right, transparent 0, #000 16px, #000 calc(100% - 40px), transparent 100%);
    }
    /* Con sitio de sobra, todas las ocasiones a la vista en varias líneas: nada cortado */
    @media (min-width: 600px) {
      .chips.scroll { flex-wrap: wrap; margin: 0; padding: 4px 0; overflow: visible; mask-image: none; }
    }
    .generate { margin: 18px 0 8px; }
    .pinned { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 12px; .btn { min-height: 36px; margin-left: auto; } }
    .list { display: grid; gap: 14px; margin-top: 12px; }
    @media (min-width: 760px) { .list { grid-template-columns: 1fr 1fr; align-items: start; } }
    .empty { margin-top: 16px; padding: 20px; text-align: center; p { margin: 0 0 10px; } }
    .alert { margin-top: 12px; }
    .loading { padding: 48px 0; text-align: center; color: var(--c-text-2); }
  `,
})
export class OutfitsPage implements OnInit {
  private readonly api = inject(OutfitApi);
  private readonly garments = inject(GarmentApi);
  private readonly catalog = inject(CatalogApi);
  private readonly router = inject(Router);

  /** ?prenda=<id>: «outfits con esta prenda» (desde la ficha de una prenda). */
  readonly prenda = input<string>();
  /** ?ocasion=<código>: llega con esa ocasión ya elegida (desde «¿Para qué puedes vestirte hoy?»). */
  readonly ocasion = input<string>();

  readonly weatherOptions: WeatherOption[] = [
    { label: 'Según la temporada', temperatureC: null },
    { label: '❄ Frío', temperatureC: 8 },
    { label: '⛅ Templado', temperatureC: 18 },
    { label: '☀ Calor', temperatureC: 29 },
  ];

  readonly occasions = toSignal(this.catalog.occasions$, { initialValue: [] });
  readonly tab = signal<'ideas' | 'saved'>('ideas');
  readonly occasion = signal('CASUAL_DAY');
  readonly temperature = signal<number | null>(null);
  readonly pinned = signal<Garment | null>(null);
  readonly result = signal<GenerateResult | null>(null);
  readonly saved = signal<Outfit[] | null>(null);
  readonly loading = signal(false);
  readonly busy = signal<string | null>(null);
  readonly problem = signal<string | null>(null);
  readonly toast = signal<string | null>(null);
  private toastTimer?: ReturnType<typeof setTimeout>;
  private readonly host = inject(ElementRef<HTMLElement>);
  private readonly injector = inject(Injector);

  /** En móvil, la ocasión elegida se desplaza hasta quedar a la vista (p. ej. al llegar con ?ocasion=WEDDING_GUEST). */
  private readonly keepSelectedVisible = effect(() => {
    this.occasions();
    this.occasion();
    afterNextRender(() => {
      const row = this.host.nativeElement.querySelector('.chips.scroll') as HTMLElement | null;
      const chip = row?.querySelector('.chip.on') as HTMLElement | null;
      if (!row || !chip || row.scrollWidth <= row.clientWidth) return;
      const left = chip.offsetLeft - (row.clientWidth - chip.offsetWidth) / 2;
      row.scrollTo({ left: Math.max(0, left), behavior: 'smooth' });
    }, { injector: this.injector });
  });

  async ngOnInit(): Promise<void> {
    const occasion = this.ocasion();
    if (occasion) this.occasion.set(occasion);
    const id = this.prenda();
    if (id) {
      try {
        this.pinned.set(await firstValueFrom(this.garments.get(id)));
      } catch (e) {
        this.problem.set(messageKeyOf(e));
      }
    }
    await this.generate();
  }

  async generate(): Promise<void> {
    this.loading.set(true);
    this.problem.set(null);
    try {
      this.result.set(await firstValueFrom(this.api.generate({
        occasionCode: this.occasion(),
        temperatureC: this.temperature(),
        pinnedGarmentId: this.pinned()?.id ?? null,
      })));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.loading.set(false);
    }
  }

  async showSaved(): Promise<void> {
    this.tab.set('saved');
    this.saved.set(null);
    try {
      this.saved.set(await firstValueFrom(this.api.list('SAVED')));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
      this.saved.set([]);
    }
  }

  unpin(): void {
    this.pinned.set(null);
    void this.router.navigate([], { queryParams: {} });
    void this.generate();
  }

  async onFeedback(event: FeedbackEvent): Promise<void> {
    this.busy.set(event.outfit.id);
    try {
      const updated = await firstValueFrom(this.api.feedback(event.outfit.id, event.type, event.reason));
      this.replace(updated);
      const messages: Record<string, string> = {
        LIKE: '¡Anotado! Tendremos en cuenta que te gusta',
        DISLIKE: 'Entendido. Afinaremos las próximas propuestas',
        SAVE: 'Guardado en tus outfits',
        WEAR: '¡A disfrutarlo! Hemos sumado un uso a cada prenda',
      };
      this.showToast(messages[event.type] ?? 'Hecho');
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(null);
    }
  }

  async remove(outfit: Outfit): Promise<void> {
    if (!confirm('¿Eliminar este outfit de tus guardados?')) return;
    this.busy.set(outfit.id);
    try {
      await firstValueFrom(this.api.delete(outfit.id));
      this.saved.update(list => (list ?? []).filter(o => o.id !== outfit.id));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(null);
    }
  }

  async toggleFavorite(outfit: Outfit): Promise<void> {
    this.busy.set(outfit.id);
    try {
      this.replace(await firstValueFrom(this.api.update(outfit.id, { favorite: !outfit.favorite })));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(null);
    }
  }

  missingLabel(slot: Slot): string {
    const labels: Partial<Record<Slot, string>> = {
      TOP: 'una parte de arriba',
      BOTTOM: 'una parte de abajo (o un vestido)',
      FOOTWEAR: 'calzado',
    };
    return labels[slot] ?? slot;
  }

  private replace(updated: Outfit): void {
    this.result.update(r => r && { ...r, outfits: r.outfits.map(o => (o.id === updated.id ? updated : o)) });
    this.saved.update(list => list && list.map(o => (o.id === updated.id ? updated : o)));
  }

  private showToast(message: string): void {
    clearTimeout(this.toastTimer);
    this.toast.set(message);
    this.toastTimer = setTimeout(() => this.toast.set(null), 3500);
  }
}
