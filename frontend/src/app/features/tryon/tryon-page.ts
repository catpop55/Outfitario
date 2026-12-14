import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { Garment, GarmentApi, Slot } from '../../core/api/garment.api';
import { TryOnApi, TryOnModel } from '../../core/api/tryon.api';

/** Huecos que el probador sabe vestir (zapatos, bolsos y complementos todavía no). */
const WEARABLE: Slot[] = ['TOP', 'MIDLAYER', 'OUTERWEAR', 'BOTTOM', 'ONE_PIECE'];

/**
 * Probador virtual (PROTOTIPO): eliges un modelo ficticio y hasta 3 prendas de tu armario y la IA genera una foto
 * del modelo con esas prendas puestas. Más adelante el modelo será una foto del propio usuario.
 */
@Component({
  selector: 'app-tryon-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="logo" routerLink="/inicio">Outfit<span>ario</span></a>
    </div>

    <main class="page-content">
      <header class="bar">
        <h1>Probador</h1>
        <span class="badge">Prototipo</span>
      </header>

      @if (error(); as e) {
        <p class="alert alert-error" role="alert">{{ e }}</p>
      }

      <section class="stage" aria-live="polite">
        @if (result(); as url) {
          <img [src]="url" alt="Resultado: el modelo con las prendas elegidas" />
        } @else if (model(); as m) {
          <img [src]="api.modelImageUrl(m.id)" [alt]="'Modelo ' + m.name" />
        }
        @if (busy()) {
          <div class="busy">
            <span class="spinner" aria-hidden="true"></span>
            <p>Probándote {{ selected().length === 1 ? 'la prenda' : 'las prendas' }}… {{ elapsed() }} s</p>
            <p class="hint">Tarda unos 35 segundos por prenda en este PC.</p>
          </div>
        }
      </section>

      <div class="actions">
        <button type="button" class="btn btn-primary" [disabled]="!canTry()" (click)="run()">
          {{ result() ? 'Probar de nuevo' : 'Probar' }}
        </button>
        @if (result()) {
          <button type="button" class="btn btn-ghost" [disabled]="busy()" (click)="variant()">Otra variante</button>
          <button type="button" class="btn btn-ghost" [disabled]="busy()" (click)="clear()">Ver sin prendas</button>
        }
        @if (busy()) {
          <button type="button" class="btn btn-ghost" (click)="cancel()">Cancelar</button>
        }
      </div>

      <h2 class="section-title">Modelo</h2>
      <div class="models" role="radiogroup" aria-label="Modelo">
        @for (m of models(); track m.id) {
          <button type="button" class="model" role="radio" [attr.aria-checked]="model()?.id === m.id"
                  [class.on]="model()?.id === m.id" (click)="pickModel(m)" [title]="m.description">
            <img [src]="api.modelImageUrl(m.id)" alt="" loading="lazy" />
            <span>{{ m.name }}</span>
          </button>
        } @empty {
          @if (!loadingModels()) {
            <p class="hint">El servicio del probador no está arrancado (tryon-service).</p>
          }
        }
      </div>

      <h2 class="section-title">Prendas ({{ selected().length }}/{{ max }})</h2>
      <p class="hint">Partes de arriba, de abajo y vestidos o monos. Se visten de dentro afuera.</p>
      <div class="garments">
        @for (g of garments(); track g.id) {
          <button type="button" class="garment" [class.on]="isSelected(g)" [attr.aria-pressed]="isSelected(g)"
                  [disabled]="!isSelected(g) && selected().length >= max" (click)="toggle(g)"
                  [attr.aria-label]="g.name || g.categoryCode">
            @if (g.thumbnailUrl) {
              <img [src]="g.thumbnailUrl" alt="" loading="lazy" />
            }
          </button>
        } @empty {
          <p class="hint">No tienes prendas que se puedan probar todavía.</p>
        }
      </div>

      <label class="check">
        <input type="checkbox" [checked]="flatLay()" (change)="flatLay.set($any($event.target).checked)" />
        <span>Mis fotos son de la prenda en plano (sobre la cama o el suelo)</span>
      </label>
      <p class="hint">Si el resultado sale raro, prueba a cambiar esta opción o pide otra variante.</p>
    </main>
  `,
  styles: `
    .bar { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
    .stage { position: relative; display: grid; place-items: center; min-height: 320px; aspect-ratio: 2 / 3;
             max-height: 70vh; margin: 0 auto 12px; background: var(--c-surface); border-radius: 16px; overflow: hidden; }
    .stage img { width: 100%; height: 100%; object-fit: contain; }
    .busy { position: absolute; inset: 0; display: grid; place-content: center; justify-items: center; gap: 6px;
            background: color-mix(in srgb, var(--c-bg) 78%, transparent); text-align: center; padding: 16px; }
    .actions { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 8px; }
    .models { display: flex; gap: 10px; overflow-x: auto; padding-bottom: 6px; }
    .model { flex: 0 0 84px; display: grid; gap: 4px; padding: 4px; border: 2px solid transparent; border-radius: 12px;
             background: var(--c-surface); cursor: pointer; font: inherit; color: inherit; }
    .model img { width: 100%; aspect-ratio: 2 / 3; object-fit: cover; border-radius: 8px; }
    .model.on, .garment.on { border-color: var(--c-primary); }
    .garments { display: grid; grid-template-columns: repeat(auto-fill, minmax(84px, 1fr)); gap: 8px; margin-bottom: 12px; }
    .garment { aspect-ratio: 1; padding: 0; border: 2px solid var(--c-border); border-radius: 12px; overflow: hidden;
               background: var(--c-surface); cursor: pointer; }
    .garment img { width: 100%; height: 100%; object-fit: cover; }
    .garment:disabled { opacity: 0.4; cursor: not-allowed; }
  `,
})
export class TryOnPage implements OnInit {
  readonly api = inject(TryOnApi);
  private readonly garmentApi = inject(GarmentApi);
  private readonly destroyRef = inject(DestroyRef);

  readonly max = TryOnApi.MAX_GARMENTS;
  readonly models = signal<TryOnModel[]>([]);
  readonly loadingModels = signal(true);
  readonly model = signal<TryOnModel | null>(null);
  readonly garments = signal<Garment[]>([]);
  readonly selected = signal<string[]>([]);
  readonly flatLay = signal(false);
  readonly seed = signal(42);
  readonly busy = signal(false);
  readonly elapsed = signal(0);
  readonly result = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly canTry = computed(() => !!this.model() && this.selected().length > 0 && !this.busy());

  private running?: Subscription;
  private timer?: ReturnType<typeof setInterval>;

  constructor() {
    this.destroyRef.onDestroy(() => {
      this.cancel();
      this.revoke();
    });
  }

  ngOnInit(): void {
    this.api.models().subscribe({
      next: list => {
        this.models.set(list);
        this.model.set(list[0] ?? null);
        this.loadingModels.set(false);
      },
      error: () => this.loadingModels.set(false),
    });
    this.garmentApi.list({ status: ['ACTIVE', 'IN_LAUNDRY'], size: 200 }).subscribe({
      next: page => this.garments.set(page.content.filter(g => WEARABLE.includes(g.slot) && g.thumbnailUrl)),
    });
  }

  isSelected(g: Garment): boolean {
    return this.selected().includes(g.id);
  }

  toggle(g: Garment): void {
    this.selected.update(ids => (ids.includes(g.id) ? ids.filter(i => i !== g.id) : [...ids, g.id].slice(0, this.max)));
  }

  pickModel(m: TryOnModel): void {
    this.model.set(m);
    this.clear();
  }

  variant(): void {
    this.seed.update(s => (s * 7 + 13) % 10000);
    this.run();
  }

  clear(): void {
    this.revoke();
    this.result.set(null);
  }

  run(): void {
    const m = this.model();
    if (!m || !this.selected().length) return;
    this.cancel();
    this.error.set(null);
    this.busy.set(true);
    this.elapsed.set(0);
    const start = Date.now();
    this.timer = setInterval(() => this.elapsed.set(Math.round((Date.now() - start) / 1000)), 1000);
    this.running = this.api.tryOn({ modelId: m.id, garmentIds: this.selected(), flatLay: this.flatLay(), seed: this.seed() })
      .subscribe({
        next: blob => {
          this.revoke();
          this.result.set(URL.createObjectURL(blob));
          this.stop();
        },
        error: (e: { status?: number }) => {
          this.error.set(e.status === 503
            ? 'El servicio del probador no responde. ¿Está arrancado tryon-service?'
            : 'No se ha podido generar la prueba. Inténtalo de nuevo.');
          this.stop();
        },
      });
  }

  cancel(): void {
    this.running?.unsubscribe();
    this.stop();
  }

  private stop(): void {
    clearInterval(this.timer);
    this.busy.set(false);
  }

  private revoke(): void {
    const url = this.result();
    if (url) URL.revokeObjectURL(url);
  }
}
