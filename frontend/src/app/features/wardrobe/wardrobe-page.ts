import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Garment, GarmentApi } from '../../core/api/garment.api';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { messageKeyOf } from '../../core/http/problem';
import { compressImage } from '../../shared/camera/compress-image';

interface Filter {
  key: string;
  label: string;
  matches: (g: Garment) => boolean;
}

const IN_USE = (g: Garment) => g.status === 'ACTIVE' || g.status === 'IN_LAUNDRY';

/** Pantalla "Mi armario": rejilla de prendas con filtros, borradores pendientes y alta con la cámara. */
@Component({
  selector: 'app-wardrobe-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, GarmentThumb],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="logo" routerLink="/inicio">Outfit<span>ario</span></a>
    </div>

    <main class="page-content">
      <header class="bar">
        <h1>Mi armario</h1>
        <span>{{ inWardrobe().length }} {{ inWardrobe().length === 1 ? 'prenda' : 'prendas' }}</span>
      </header>

      @if (uploadError(); as key) {
        <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
      }

      @if (drafts().length) {
        <section class="card drafts" aria-labelledby="drafts-title">
          <h2 id="drafts-title">Sin terminar ({{ drafts().length }})</h2>
          <p>Revisa estas fotos y guárdalas en tu armario.</p>
          <ul>
            @for (g of drafts(); track g.id) {
              <li>
                <a [routerLink]="['/armario', g.id]" class="draft" [attr.aria-label]="'Revisar prenda sin terminar'">
                  @if (g.thumbnailUrl) {
                    <img [src]="g.thumbnailUrl" alt="" />
                  } @else {
                    <app-garment-thumb class="swatch" [garment]="g" />
                  }
                </a>
              </li>
            }
          </ul>
        </section>
      }

      <nav class="filters" aria-label="Filtrar por tipo de prenda">
        @for (f of filters; track f.key) {
          <button type="button" class="chip" [class.on]="filter() === f.key" [attr.aria-pressed]="filter() === f.key"
                  (click)="filter.set(f.key)">{{ f.label }}</button>
        }
      </nav>

      @if (state().loading) {
        <p role="status" class="visually-hidden">Cargando…</p>
        <div class="grid" aria-hidden="true">
          @for (i of [1, 2, 3, 4, 5, 6]; track i) {
            <span class="skeleton"></span>
          }
        </div>
      } @else if (state().error; as key) {
        <div class="card empty">
          <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
          <button type="button" class="btn btn-ghost" (click)="load()">Reintentar</button>
        </div>
      } @else if (visible().length === 0) {
        <div class="card empty">
          <span class="empty-icon" aria-hidden="true">👕</span>
          @if (filter() === 'all') {
            <p>Todavía no hay prendas aquí. ¡Hazle una foto a la primera!</p>
            <p class="hint">Pulsa el botón <strong>+</strong> de abajo a la derecha.</p>
          } @else {
            <p>No hay prendas en este filtro.</p>
          }
        </div>
      } @else {
        <ul class="grid">
          @for (g of visible(); track g.id) {
            <li>
              <a class="tile" [routerLink]="['/armario', g.id]" [class.dimmed]="g.status !== 'ACTIVE'">
                @if (g.thumbnailUrl) {
                  <img class="thumb" [src]="g.thumbnailUrl" alt="" loading="lazy" />
                } @else {
                  <app-garment-thumb class="swatch" [garment]="g" aria-hidden="true" />
                }
                <span class="name">{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
                @if (g.favorite) {
                  <span class="corner fav" title="Favorita"><span aria-hidden="true">♥</span><span class="visually-hidden">(favorita)</span></span>
                }
                @if (g.status === 'IN_LAUNDRY') {
                  <span class="corner laundry" title="En la lavadora"><span aria-hidden="true">🧺</span><span class="visually-hidden">(en la lavadora)</span></span>
                }
              </a>
            </li>
          }
        </ul>
      }
    </main>

    <label class="fab" title="Añadir prenda">
      <input type="file" class="visually-hidden" accept="image/*" capture="environment" (change)="onPhoto($event)" />
      <span class="visually-hidden">Añadir prenda con la cámara</span>
      <span aria-hidden="true">+</span>
    </label>

    @if (uploading()) {
      <div class="overlay" role="status" aria-live="polite">
        <div>
          <div class="spinner"></div>
          <p><strong>Analizando la foto…</strong><br />Quitamos los datos de ubicación y detectamos los colores.</p>
        </div>
      </div>
    }
  `,
  styles: `
    .bar {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 12px;
      h1 { font-size: 26px; }
      span { font-size: 14px; color: var(--c-text-2); }
    }
    .alert { margin-bottom: 12px; }
    .drafts {
      margin-bottom: 16px;
      padding: 14px 16px;
      border-color: #e7c9a8;
      background: #fff8f0;
      h2 { font-size: 16px; }
      p { margin: 2px 0 10px; font-size: 14px; color: var(--c-text-2); }
      ul { display: flex; gap: 8px; margin: 0; padding: 0; list-style: none; overflow-x: auto; }
    }
    .draft {
      display: block;
      width: 64px;
      height: 64px;
      overflow: hidden;
      border: 2px dashed var(--c-accent);
      border-radius: var(--radius-m);
      img, .swatch { display: block; width: 100%; height: 100%; object-fit: cover; }
      .swatch { border: 0; border-radius: 0; }
    }
    .filters {
      display: flex;
      gap: 8px;
      margin: 0 -16px 12px;
      padding: 4px 16px 8px;
      overflow-x: auto;
      scrollbar-width: none;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      gap: 8px;
      margin: 0;
      padding: 0;
      list-style: none;
    }
    @media (min-width: 600px) {
      .grid { grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 12px; }
    }
    .tile {
      position: relative;
      height: 100%;
      display: flex;
      flex-direction: column;
      gap: 6px;
      padding: 6px;
      border: 1px solid var(--c-border);
      border-radius: var(--radius-m);
      background: var(--c-surface);
      color: inherit;
      text-align: center;
      text-decoration: none;
      transition: border-color 0.15s, box-shadow 0.15s, transform 0.1s;
      &:hover { border-color: var(--c-border-strong); box-shadow: var(--shadow); }
      &:active { transform: scale(0.97); }
      &.dimmed .thumb, &.dimmed .swatch { opacity: 0.55; }
    }
    .thumb, .swatch {
      display: block;
      width: 100%;
      aspect-ratio: 1;
      border: 1px solid var(--c-border);
      border-radius: var(--radius-s);
      object-fit: cover;
      background: var(--c-bg);
    }
    .swatch { background: #f3f2f5; }   /* el gris de las miniaturas sin fondo */
    .name {
      display: -webkit-box;
      overflow: hidden;
      font-size: 12px;
      font-weight: 500;
      line-height: 1.3;
      -webkit-box-orient: vertical;
      -webkit-line-clamp: 2;
      line-clamp: 2;
    }
    .corner {
      position: absolute;
      top: 10px;
      display: grid;
      place-items: center;
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: rgb(255 255 255 / 92%);
      font-size: 12px;
    }
    .fav { right: 10px; color: var(--c-accent); }
    .laundry { left: 10px; }
    .skeleton {
      aspect-ratio: 4 / 5;
      border-radius: var(--radius-m);
      background: linear-gradient(90deg, #efeaf3 25%, #f8f5fa 50%, #efeaf3 75%) 0 0 / 200% 100%;
      animation: shimmer 1.2s linear infinite;
    }
    @keyframes shimmer { to { background-position: -200% 0; } }
    .empty {
      padding: 32px 20px;
      text-align: center;
      p { margin: 0; font-weight: 600; }
      .hint { margin-top: 6px; font-size: 14px; font-weight: 400; color: var(--c-text-2); }
      .alert { margin-bottom: 12px; font-weight: 400; }
    }
    .empty-icon { display: block; margin-bottom: 8px; font-size: 40px; }
  `,
})
export class WardrobePage {
  private readonly api = inject(GarmentApi);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly filters: Filter[] = [
    { key: 'all', label: 'Todo', matches: IN_USE },
    { key: 'top', label: 'Arriba', matches: g => IN_USE(g) && (g.slot === 'TOP' || g.slot === 'MIDLAYER') },
    { key: 'bottom', label: 'Abajo', matches: g => IN_USE(g) && g.slot === 'BOTTOM' },
    { key: 'onepiece', label: 'Vestidos y monos', matches: g => IN_USE(g) && g.slot === 'ONE_PIECE' },
    { key: 'outer', label: 'Abrigos', matches: g => IN_USE(g) && g.slot === 'OUTERWEAR' },
    { key: 'shoes', label: 'Calzado', matches: g => IN_USE(g) && g.slot === 'FOOTWEAR' },
    { key: 'acc', label: 'Complementos', matches: g => IN_USE(g) && ['BAG', 'HEADWEAR', 'ACCESSORY'].includes(g.slot) },
    { key: 'fav', label: '♥ Favoritas', matches: g => IN_USE(g) && g.favorite },
    { key: 'laundry', label: 'En la lavadora', matches: g => g.status === 'IN_LAUNDRY' },
    { key: 'archived', label: 'Archivadas', matches: g => g.status === 'ARCHIVED' },
  ];
  readonly filter = signal('all');

  readonly state = signal<{ loading: boolean; error: string | null; items: Garment[] }>({
    loading: true,
    error: null,
    items: [],
  });
  readonly uploading = signal(false);
  readonly uploadError = signal<string | null>(null);

  readonly inWardrobe = computed(() => this.state().items.filter(IN_USE));
  readonly drafts = computed(() => this.state().items.filter(g => g.status === 'DRAFT'));
  readonly visible = computed(() => {
    const f = this.filters.find(x => x.key === this.filter()) ?? this.filters[0];
    return this.state().items.filter(f.matches);
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.state.update(s => ({ ...s, loading: true, error: null }));
    this.api
      .list({ status: ['DRAFT', 'ACTIVE', 'IN_LAUNDRY', 'ARCHIVED'], size: 500 })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: page => this.state.set({ loading: false, error: null, items: page.content }),
        error: e => this.state.set({ loading: false, error: messageKeyOf(e), items: [] }),
      });
  }


  async onPhoto(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = ''; // permite volver a elegir la misma foto si algo falla
    if (!file) return;
    this.uploading.set(true);
    this.uploadError.set(null);
    try {
      const jpeg = await compressImage(file);
      const created = await firstValueFrom(this.api.create(jpeg));
      await this.router.navigate(['/armario', created.id]);
    } catch (e) {
      this.uploadError.set(messageKeyOf(e));
    } finally {
      this.uploading.set(false);
    }
  }
}
