import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Garment, GarmentApi, GarmentUpdate, Season, SEASONS } from '../../core/api/garment.api';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { messageKeyOf } from '../../core/http/problem';
import { GarmentForm } from './garment-form';

/** Ficha de una prenda: ver, revisar el borrador, editar y registrar su uso. */
@Component({
  selector: 'app-garment-detail-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, GarmentForm, GarmentThumb],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="back" routerLink="/armario"><span aria-hidden="true">‹</span> Armario</a>
      @if (garment(); as g) {
        @if (g.status !== 'DRAFT') {
          <button type="button" class="fav-toggle" [class.on]="g.favorite" [attr.aria-pressed]="g.favorite"
                  [attr.aria-label]="g.favorite ? 'Quitar de favoritas' : 'Marcar como favorita'"
                  (click)="patch({ favorite: !g.favorite })" [disabled]="busy()">♥</button>
        }
      }
    </div>

    <main class="page-content">
      @if (loadError(); as key) {
        <div class="card empty">
          <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
          <a class="btn btn-ghost" routerLink="/armario">Volver al armario</a>
        </div>
      } @else if (garment(); as g) {
        <div class="layout">
          <figure class="photo">
            @if (g.cutoutUrl) {
              <span class="cutout-frame"><img class="cutout" [src]="g.cutoutUrl" [alt]="title(g)" /></span>
              <figcaption>
                <button type="button" class="link" (click)="restoreOriginalPhoto()" [disabled]="busy()">Usar la foto original (con fondo)</button>
              </figcaption>
            } @else if (g.imageUrl) {
              <img [src]="g.imageUrl" [alt]="title(g)" />
              <figcaption>
                <button type="button" class="link" (click)="removeBackground()" [disabled]="busy()">
                  {{ cuttingOut() ? 'Quitando el fondo…' : '✂ Quitar el fondo' }}
                </button>
              </figcaption>
            } @else {
              <app-garment-thumb class="swatch" [garment]="g" role="img" [attr.aria-label]="'Dibujo de ' + title(g)" />
            }
          </figure>

          <section class="info">
            @if (g.status === 'DRAFT' || editing()) {
              @if (g.status === 'DRAFT') {
                <h1>Revisa la prenda</h1>
                <p class="alert alert-info">
                  Hemos detectado sus colores. Elige qué tipo de prenda es, corrige lo que haga falta y guárdala en tu armario.
                </p>
              } @else {
                <h1>Editar prenda</h1>
              }
              <app-garment-form [garment]="g" (saved)="onSaved($event)" (cancelled)="onCancel(g)" />
            } @else {
              <h1>{{ title(g) }}</h1>
              <p class="subtitle">
                {{ 'catalog.category.' + g.categoryCode | transloco }}
                @if (g.status !== 'ACTIVE') { <span class="badge">{{ 'status.' + g.status | transloco }}</span> }
              </p>

              <div class="actions">
                @if (g.status === 'ACTIVE' || g.status === 'IN_LAUNDRY') {
                  <button type="button" class="btn btn-primary" (click)="markWorn()" [disabled]="busy()">Me la he puesto hoy</button>
                }
                @if (g.status === 'ACTIVE') {
                  <button type="button" class="btn btn-ghost" (click)="patch({ status: 'IN_LAUNDRY' })" [disabled]="busy()">🧺 A la lavadora</button>
                }
                @if (g.status === 'IN_LAUNDRY') {
                  <button type="button" class="btn btn-ghost" (click)="patch({ status: 'ACTIVE' })" [disabled]="busy()">Ya está limpia</button>
                }
                <button type="button" class="btn btn-ghost" (click)="editing.set(true)" [disabled]="busy()">Editar</button>
                @if (g.status === 'ACTIVE' || g.status === 'IN_LAUNDRY') {
                  <a class="btn btn-ghost" routerLink="/outfits" [queryParams]="{ prenda: g.id }">✦ Outfits con esta prenda</a>
                }
              </div>

              <dl class="facts">
                <div>
                  <dt>Colores</dt>
                  <dd class="colors">
                    @for (c of g.colors; track c.code) {
                      <span><span class="dot" [style.background]="c.detectedHex ?? c.hex"></span>
                        {{ 'catalog.color.' + c.code | transloco }} <small>{{ c.percentage }} %</small></span>
                    }
                  </dd>
                </div>
                <div>
                  <dt>Estampado</dt>
                  <dd>{{ g.patternCode ? ('catalog.pattern.' + g.patternCode | transloco) : '—' }}</dd>
                </div>
                <div>
                  <dt>Tejido</dt>
                  <dd>{{ g.materialCode ? ('catalog.material.' + g.materialCode | transloco) : '—' }}</dd>
                </div>
                <div>
                  <dt>Estilo</dt>
                  <dd>
                    @for (s of g.styles; track s) { <span class="badge">{{ 'catalog.style.' + s | transloco }}</span> }
                    @empty { — }
                  </dd>
                </div>
                <div>
                  <dt>Temporada</dt>
                  <dd>
                    @if (g.seasons.length === 4) { Todo el año }
                    @else {
                      @for (s of seasonsOf(g); track s; let last = $last) { {{ 'season.' + s | transloco }}{{ last ? '' : ', ' }} }
                    }
                  </dd>
                </div>
                <div>
                  <dt>Formalidad</dt>
                  <dd><span class="meter" [style.--level]="g.formality"></span> {{ 'formality.' + g.formality | transloco }}</dd>
                </div>
                <div>
                  <dt>Abrigo</dt>
                  <dd><span class="meter" [style.--level]="g.warmth"></span> {{ 'warmth.' + g.warmth | transloco }}</dd>
                </div>
                <div>
                  <dt>Uso</dt>
                  <dd>
                    @if (g.timesWorn === 0) { Aún no te la has puesto }
                    @else {
                      {{ g.timesWorn }} {{ g.timesWorn === 1 ? 'vez' : 'veces' }}
                      @if (g.lastWornOn) { · la última, {{ formatDate(g.lastWornOn) }} }
                    }
                  </dd>
                </div>
                @if (g.notes) {
                  <div class="notes"><dt>Notas</dt><dd>{{ g.notes }}</dd></div>
                }
              </dl>

              <div class="danger-zone">
                @if (g.status === 'ARCHIVED') {
                  <button type="button" class="btn btn-ghost" (click)="patch({ status: 'ACTIVE' })" [disabled]="busy()">Recuperar al armario</button>
                } @else {
                  <button type="button" class="btn btn-ghost" (click)="archive()" [disabled]="busy()">Archivar</button>
                }
                <button type="button" class="btn btn-danger" (click)="remove(g)" [disabled]="busy()">Eliminar</button>
              </div>
            }

            @if (problem(); as key) {
              <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
            }
          </section>
        </div>
      } @else {
        <div class="loading" role="status"><div class="spinner spinner-dark"></div>Cargando…</div>
      }
    </main>

    @if (toast(); as message) {
      <div class="toast" role="status">{{ message }}</div>
    }
  `,
  styles: `
    .fav-toggle {
      width: var(--tap);
      height: var(--tap);
      border: 1px solid var(--c-border);
      border-radius: 50%;
      background: var(--c-surface);
      color: var(--c-border-strong);
      font-size: 20px;
      cursor: pointer;
      &.on { color: var(--c-accent); border-color: var(--c-accent); }
    }
    .layout { display: grid; gap: 20px; }
    @media (min-width: 760px) { .layout { grid-template-columns: minmax(0, 5fr) minmax(0, 6fr); align-items: start; } }
    .photo {
      margin: 0;
      img, .swatch {
        display: block;
        width: 100%;
        max-height: 60vh;
        border: 1px solid var(--c-border);
        border-radius: var(--radius-l);
        object-fit: cover;
        background: var(--c-surface);
      }
      img { aspect-ratio: 4 / 5; }
      /* El gris de las miniaturas sin fondo; la prenda lleva la misma sombra suave que la miniatura (ImageProcessor) */
      .cutout-frame {
        display: block; aspect-ratio: 4 / 5; max-height: 60vh; padding: 16px;
        border: 1px solid var(--c-border); border-radius: var(--radius-l); background: #f3f2f5;
      }
      img.cutout {
        width: 100%; height: 100%; max-height: none; aspect-ratio: auto; border: 0; border-radius: 0;
        background: none; object-fit: contain; filter: drop-shadow(0 6px 7px rgb(0 0 0 / 20%));
      }
      figcaption { margin-top: 6px; text-align: center; }
      .link {
        padding: 4px 8px;
        border: 0;
        background: none;
        color: var(--c-text-2);
        font: inherit;
        font-size: 13px;
        text-decoration: underline;
        cursor: pointer;
        &:disabled { cursor: default; opacity: 0.6; }
      }
      .swatch { aspect-ratio: 16 / 9; max-height: 220px; background: #f3f2f5; }   /* sin foto: silueta de la prenda */
    }
    h1 { font-size: 24px; }
    .subtitle { display: flex; align-items: center; gap: 8px; margin: 4px 0 16px; color: var(--c-text-2); }
    .actions, .danger-zone { display: flex; flex-wrap: wrap; gap: 8px; }
    .danger-zone { margin-top: 24px; padding-top: 16px; border-top: 1px solid var(--c-border); }
    .facts {
      display: grid;
      gap: 12px;
      margin: 20px 0 0;
      div { display: grid; grid-template-columns: 110px 1fr; gap: 8px; align-items: center; }
      dt { font-size: 14px; color: var(--c-text-2); }
      dd { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 10px; margin: 0; }
    }
    .colors > span { display: inline-flex; align-items: center; gap: 6px; }
    small { color: var(--c-text-2); }
    .meter {
      width: 60px;
      height: 8px;
      border-radius: 4px;
      background: linear-gradient(90deg, var(--c-primary) calc(var(--level) * 20%), var(--c-border) 0);
    }
    .alert { margin-top: 16px; }
    .info > .alert-info { margin: 8px 0 16px; }
    .loading { padding: 48px 0; text-align: center; color: var(--c-text-2); }
    .empty { padding: 24px; text-align: center; .alert { margin: 0 0 12px; } }
  `,
})
export class GarmentDetailPage implements OnInit {
  private readonly api = inject(GarmentApi);
  private readonly router = inject(Router);
  private readonly transloco = inject(TranslocoService);

  /** Parámetro :id de la ruta (withComponentInputBinding). */
  readonly id = input.required<string>();

  readonly garment = signal<Garment | null>(null);
  readonly loadError = signal<string | null>(null);
  readonly problem = signal<string | null>(null);
  readonly editing = signal(false);
  readonly busy = signal(false);
  readonly cuttingOut = signal(false);
  readonly toast = signal<string | null>(null);
  private toastTimer?: ReturnType<typeof setTimeout>;

  ngOnInit(): void {
    this.api.get(this.id()).subscribe({
      next: g => this.garment.set(g),
      error: e => this.loadError.set(messageKeyOf(e)),
    });
  }

  title(g: Garment): string {
    return g.name ?? this.transloco.translate(`catalog.category.${g.categoryCode}`);
  }


  /** Temporadas en el orden del año (el backend las devuelve como conjunto, sin orden). */
  seasonsOf(g: Garment): Season[] {
    return SEASONS.filter(s => g.seasons.includes(s));
  }

  formatDate(iso: string): string {
    const date = new Date(`${iso}T12:00:00`);
    const today = new Date();
    if (date.toDateString() === today.toDateString()) return 'hoy';
    return date.toLocaleDateString('es-ES', { day: 'numeric', month: 'long' });
  }

  onSaved(g: Garment): void {
    const wasDraft = this.garment()?.status === 'DRAFT';
    this.garment.set(g);
    this.editing.set(false);
    this.showToast(wasDraft ? '¡Guardada en tu armario!' : 'Cambios guardados');
  }

  async onCancel(g: Garment): Promise<void> {
    if (g.status !== 'DRAFT') {
      this.editing.set(false);
      return;
    }
    if (!confirm('¿Descartar esta foto? La prenda no se guardará.')) return;
    await this.run(async () => {
      await firstValueFrom(this.api.delete(g.id));
      await this.router.navigate(['/armario']);
    });
  }

  async patch(changes: GarmentUpdate): Promise<void> {
    const g = this.garment();
    if (!g) return;
    await this.run(async () => {
      this.garment.set(await firstValueFrom(this.api.update(g.id, changes)));
      if (changes.status === 'IN_LAUNDRY') this.showToast('A la lavadora: no se propondrá en outfits hasta que esté limpia');
      if (changes.status === 'ACTIVE' && g.status === 'ARCHIVED') this.showToast('De vuelta en tu armario');
    });
  }

  async removeBackground(): Promise<void> {
    const g = this.garment();
    if (!g) return;
    this.cuttingOut.set(true);
    await this.run(async () => this.garment.set(await firstValueFrom(this.api.removeBackground(g.id))));
    this.cuttingOut.set(false);
  }

  async restoreOriginalPhoto(): Promise<void> {
    const g = this.garment();
    if (!g) return;
    await this.run(async () => {
      this.garment.set(await firstValueFrom(this.api.restoreOriginalPhoto(g.id)));
      this.showToast('Vuelves a tener la foto original');
    });
  }

  async markWorn(): Promise<void> {
    const g = this.garment();
    if (!g) return;
    await this.run(async () => {
      const updated = await firstValueFrom(this.api.markWorn(g.id));
      this.garment.set(updated);
      this.showToast(`¡Anotado! Te la has puesto ${updated.timesWorn} ${updated.timesWorn === 1 ? 'vez' : 'veces'}`);
    });
  }

  async archive(): Promise<void> {
    if (!confirm('¿Archivar esta prenda? Dejará de aparecer en el armario y en los outfits, pero podrás recuperarla.')) return;
    await this.patch({ status: 'ARCHIVED' });
    this.showToast('Prenda archivada');
  }

  async remove(g: Garment): Promise<void> {
    if (!confirm('¿Eliminar esta prenda y su foto para siempre? No se puede deshacer.')) return;
    await this.run(async () => {
      await firstValueFrom(this.api.delete(g.id));
      await this.router.navigate(['/armario']);
    });
  }

  private async run(action: () => Promise<void>): Promise<void> {
    this.busy.set(true);
    this.problem.set(null);
    try {
      await action();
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
