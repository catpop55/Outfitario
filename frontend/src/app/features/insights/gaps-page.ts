import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Garment } from '../../core/api/garment.api';
import { EssentialRef, Gap, GapOutfit, InsightsApi, OccasionCoverage } from '../../core/api/insights.api';
import { messageKeyOf } from '../../core/http/problem';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { ReasonPipe } from '../../shared/i18n/reason.pipe';

/** «¿Qué me falta?»: básicos que más outfits nuevos darían, ocasiones cubiertas y prendas olvidadas. */
@Component({
  selector: 'app-gaps-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, GarmentThumb, ReasonPipe],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="back" routerLink="/inicio"><span aria-hidden="true">‹</span> Inicio</a>
    </div>

    <main class="page-content">
      <h1>¿Qué me falta?</h1>
      <p class="intro">Hemos probado cada prenda básica de fondo de armario con lo que ya tienes.
        Estas son las que más combinaciones nuevas te darían.</p>

      @if (problem(); as key) {
        <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
      }

      @if (gaps(); as list) {
        @if (list.length === 0) {
          <div class="card empty"><p>¡Tu armario tiene todos los básicos que encajan contigo! 🎉</p></div>
        }
        <ul class="gaps">
          @for (g of list; track g.code) {
            <li class="card gap">
             <div class="row">
              @if (photoFailed().has(g.code)) {
                <app-garment-thumb class="photo" [garment]="thumbOf(g)" aria-hidden="true" />
              } @else {
                <img class="photo" [src]="'basics/' + g.code + '.jpg'" alt="" loading="lazy" (error)="onPhotoError(g.code)" />
              }
              <div class="info">
                <h2>{{ 'catalog.category.' + g.categoryCode | transloco }}</h2>
                <p class="details">
                  @if (g.colorCode) { {{ 'catalog.color.' + g.colorCode | transloco }} }
                  @if (g.styleCode) { · {{ 'catalog.style.' + g.styleCode | transloco }} }
                  @if (g.priority <= 2) { · <strong>imprescindible</strong> }
                </p>
                <p class="unlock">+{{ g.newOutfits }} {{ g.newOutfits === 1 ? 'outfit nuevo' : 'outfits nuevos' }}</p>
                @if (g.coversOccasions.length) {
                  <p class="covers">Te permitiría vestirte para:
                    @for (o of g.coversOccasions; track o; let last = $last) {
                      {{ ('catalog.occasion.' + o | transloco).toLowerCase() }}{{ last ? '' : ', ' }}
                    }
                  </p>
                }
              </div>
             </div>
              <div class="actions">
                <button type="button" class="btn btn-ghost" [attr.aria-expanded]="open() === g.code"
                        (click)="toggleOutfits(g)">
                  {{ open() === g.code ? 'Ocultar outfits' : 'Outfits sugeridos' }}
                </button>
                <button type="button" class="btn btn-ghost quiet" (click)="dismiss(g)">No me interesa</button>
              </div>

              @if (open() === g.code) {
                <section class="ideas" [attr.aria-label]="'Outfits con ' + ('catalog.category.' + g.categoryCode | transloco)">
                  @switch (outfitsState()[g.code]) {
                    @case ('loading') {
                      <div class="loading small" role="status"><div class="spinner spinner-dark"></div>Combinando con tu armario…</div>
                    }
                    @case ('error') {
                      <p class="alert alert-error" role="alert">No se han podido calcular los outfits. Inténtalo de nuevo.</p>
                    }
                    @default {
                      @let list = outfitsOf(g.code);
                      @if (list.length === 0) {
                        <p class="hint">Todavía no hay outfits completos con esta prenda: te faltan otras piezas.</p>
                      } @else {
                        <p class="legend"><span class="dash" aria-hidden="true"></span> Borde discontinuo: la prenda que aún no tienes</p>
                        @for (o of list; track $index) {
                          <article class="idea">
                            <ul class="pieces">
                              @for (p of o.pieces; track $index) {
                                @if (p.garment; as mine) {
                                  <li>
                                    <app-garment-thumb [garment]="mine" />
                                    <span class="label">{{ mine.name || ('catalog.category.' + mine.categoryCode | transloco) }}</span>
                                  </li>
                                } @else {
                                  <li class="missing">
                                    <span class="frame">
                                      @if (photoFailed().has(g.code)) {
                                        <app-garment-thumb [garment]="thumbOf(g)" />
                                      } @else {
                                        <img [src]="'basics/' + g.code + '.jpg'" alt="" (error)="onPhotoError(g.code)" />
                                      }
                                      <span class="tag">No la tienes</span>
                                    </span>
                                    <span class="label">{{ 'catalog.category.' + g.categoryCode | transloco }}</span>
                                  </li>
                                }
                              }
                            </ul>
                            <div class="idea-meta">
                              <span class="score" [class.good]="o.score >= 75">{{ round(o.score) }}<small>/100</small></span>
                              @if (o.reasons.length) { <span class="why">{{ o.reasons[0] | reason }}</span> }
                            </div>
                          </article>
                        }
                      }
                    }
                  }
                </section>
              }
            </li>
          }
        </ul>
      } @else if (!problem()) {
        <div class="loading" role="status">
          <div class="spinner spinner-dark"></div>
          Probando combinaciones con tu armario…
        </div>
      }

      @if (occasions(); as list) {
        <h2 class="section-title">¿Para qué puedes vestirte hoy?</h2>
        <p class="hint">Toca una ocasión: si ya puedes, verás tus outfits para ella; si no, qué te falta.</p>
        <ul class="occasions">
          @for (o of list; track o.code) {
            <li [class.no]="!o.covered">
              @if (o.covered) {
                <a routerLink="/outfits" [queryParams]="{ ocasion: o.code }">
                  <span class="mark" aria-hidden="true">✓</span>
                  {{ 'catalog.occasion.' + o.code | transloco }}
                  @if (o.bestScore !== null) { <small>{{ round(o.bestScore) }}/100</small> }
                </a>
              } @else {
                <button type="button" [class.on]="pickedOccasion()?.code === o.code"
                        [attr.aria-expanded]="pickedOccasion()?.code === o.code" (click)="pickOccasion(o)">
                  <span class="mark" aria-hidden="true">✗</span>
                  {{ 'catalog.occasion.' + o.code | transloco }}
                  <span class="visually-hidden">(sin outfit posible: ver qué falta)</span>
                </button>
              }
            </li>
          }
        </ul>

        @if (pickedOccasion(); as o) {
          <div class="card missing-for" role="status">
            @if (o.missingBasic; as b) {
              @if (photoFailed().has(b.code)) {
                <app-garment-thumb class="photo" [garment]="thumbOf(b)" aria-hidden="true" />
              } @else {
                <img class="photo" [src]="'basics/' + b.code + '.jpg'" alt="" (error)="onPhotoError(b.code)" />
              }
              <p>
                Para <strong>{{ ('catalog.occasion.' + o.code | transloco).toLowerCase() }}</strong> te falta:
                <strong class="what">{{ 'catalog.category.' + b.categoryCode | transloco }}</strong>{{ b.colorCode ? ' (' + ('catalog.color.' + b.colorCode | transloco).toLowerCase() + ')' : '' }}.
                <br /><small>Con eso ya tendrías un outfit completo.</small>
              </p>
            } @else {
              <p>
                Para <strong>{{ ('catalog.occasion.' + o.code | transloco).toLowerCase() }}</strong> no basta con una
                sola prenda: te faltan varias a la vez (por ejemplo, algo más arreglado arriba, abajo y de calzado).
              </p>
            }
          </div>
        }
      }

      @if (forgotten(); as list) {
        <h2 class="section-title">Prendas olvidadas</h2>
        @if (list.length === 0) {
          <p class="hint">Ninguna prenda lleva más de 3 meses sin usarse. ¡Buen trabajo rotando el armario!</p>
        } @else {
          <p class="hint">Llevan más de 3 meses sin ponerse. Prueba un outfit con ellas o plantéate donarlas.</p>
          <ul class="forgotten">
            @for (g of list; track g.id) {
              <li>
                <a routerLink="/outfits" [queryParams]="{ prenda: g.id }" [title]="'Outfits con ' + (g.name || '')">
                  <app-garment-thumb [garment]="g" />
                  <span>{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
                </a>
              </li>
            }
          </ul>
        }
      }
    </main>
  `,
  styles: `
    h1 { font-size: 26px; }
    .intro { margin: 6px 0 16px; color: var(--c-text-2); }
    .gaps { display: grid; gap: 12px; margin: 0; padding: 0; list-style: none; }
    @media (min-width: 760px) { .gaps { grid-template-columns: 1fr 1fr; } }
    .gap { padding: 14px; }
    .row { display: flex; gap: 14px; }
    .row > .photo {
      flex: none; width: 88px; height: 88px; border: 1px solid var(--c-border); border-radius: var(--radius-m);
      background: #f3f2f5; object-fit: contain;
    }
    .info { flex: 1; min-width: 0; }
    .info h2 { font-size: 17px; }
    .details, .covers { margin: 2px 0 0; font-size: 14px; color: var(--c-text-2); }
    .unlock { display: inline-block; margin: 8px 0 0; padding: 2px 10px; border-radius: 999px; background: #e8f5e9; color: var(--c-success); font-size: 14px; font-weight: 700; }
    .actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; .btn { min-height: 38px; padding: 0 14px; font-size: 14px; } }
    .ideas { display: grid; gap: 10px; margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--c-border); }
    .legend { display: flex; align-items: center; gap: 8px; margin: 0; font-size: 13px; color: var(--c-text-2); }
    .dash { width: 22px; height: 14px; border: 2px dashed var(--c-accent); border-radius: 4px; }
    .idea { padding: 10px; border: 1px solid var(--c-border); border-radius: var(--radius-m); background: var(--c-bg); }
    .pieces {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(76px, 1fr)); gap: 8px; margin: 0; padding: 0; list-style: none;
      li { display: grid; gap: 4px; text-align: center; min-width: 0; }
      .label { overflow: hidden; font-size: 11px; line-height: 1.2; white-space: nowrap; text-overflow: ellipsis; }
    }
    /* La prenda que no tiene: borde discontinuo del color de acento y etiqueta «No la tienes» */
    .missing {
      .frame {
        position: relative; display: block; aspect-ratio: 1; overflow: hidden;
        border: 2px dashed var(--c-accent); border-radius: var(--radius-s); background: #f3f2f5;
      }
      img { display: block; width: 100%; height: 100%; object-fit: contain; }
      app-garment-thumb { height: 100%; border: 0; }
      .tag {
        position: absolute; inset: auto 0 0; padding: 2px 0; background: var(--c-accent); color: #fff;
        font-size: 10px; font-weight: 700;
      }
      .label { color: var(--c-accent-dark); font-weight: 700; }
    }
    .idea-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 8px; font-size: 13px; color: var(--c-text-2); }
    .score {
      padding: 1px 8px; border-radius: 999px; border: 1px solid var(--c-border); background: var(--c-surface);
      font-weight: 800; color: var(--c-primary-dark);
      small { font-weight: 600; color: var(--c-text-2); }
      &.good { background: #e8f5e9; border-color: #b9dcbb; color: var(--c-success); }
    }
    .loading.small { padding: 12px 0; }
    .quiet { border-color: var(--c-border-strong); color: var(--c-text-2); }
    .occasions {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 6px; margin: 0; padding: 0; list-style: none;
      a, button {
        display: flex; align-items: center; gap: 6px; width: 100%; height: 100%; padding: 8px 10px;
        border: 1px solid #b9dcbb; border-radius: var(--radius-m); background: #f3faf3;
        font: inherit; font-size: 14px; color: var(--c-text); text-align: left; text-decoration: none; cursor: pointer;
      }
      a:hover { border-color: var(--c-success); }
      .mark { color: var(--c-success); font-weight: 700; }
      li.no button { border-color: var(--c-border); background: var(--c-surface); color: var(--c-text-2); }
      li.no button:hover, li.no button.on { border-color: var(--c-error); }
      li.no .mark { color: var(--c-error); }
      small { margin-left: auto; color: var(--c-text-2); }
    }
    .hint { margin: 0 0 8px; }
    .missing-for {
      display: flex; align-items: center; gap: 12px; margin-top: 10px; padding: 12px;
      .photo { flex: none; width: 72px; height: 72px; border: 2px dashed var(--c-accent); border-radius: var(--radius-m);
               background: #f3f2f5; object-fit: contain; }
      p { margin: 0; font-size: 14px; }
      .what { color: var(--c-accent-dark); }
      small { color: var(--c-text-2); }
    }
    .forgotten {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(90px, 1fr)); gap: 8px; margin: 10px 0 0; padding: 0; list-style: none;
      a { display: grid; gap: 4px; color: inherit; font-size: 12px; text-align: center; text-decoration: none; }
    }
    .empty { padding: 20px; text-align: center; p { margin: 0; } }
    .loading { padding: 32px 0; text-align: center; color: var(--c-text-2); }
  `,
})
export class GapsPage implements OnInit {
  private readonly api = inject(InsightsApi);

  readonly gaps = signal<Gap[] | null>(null);
  readonly occasions = signal<OccasionCoverage[] | null>(null);
  readonly forgotten = signal<Garment[] | null>(null);
  readonly problem = signal<string | null>(null);

  /** Básicos cuya foto (public/basics/<code>.jpg, generada con tools/basics/gen_basics.py) no se ha podido cargar. */
  readonly photoFailed = signal<ReadonlySet<string>>(new Set());

  /** Básico cuyos outfits se están enseñando (uno a la vez). */
  readonly open = signal<string | null>(null);
  /** Outfits de cada básico, ya pedidos (se guardan para no repetir la petición al volver a abrirlos). */
  readonly outfitsState = signal<Record<string, GapOutfit[] | 'loading' | 'error'>>({});

  outfitsOf(code: string): GapOutfit[] {
    const state = this.outfitsState()[code];
    return Array.isArray(state) ? state : [];
  }

  async toggleOutfits(gap: Gap): Promise<void> {
    if (this.open() === gap.code) {
      this.open.set(null);
      return;
    }
    this.open.set(gap.code);
    if (Array.isArray(this.outfitsState()[gap.code])) return;
    this.outfitsState.update(s => ({ ...s, [gap.code]: 'loading' }));
    try {
      const list = await firstValueFrom(this.api.outfits(gap.code));
      this.outfitsState.update(s => ({ ...s, [gap.code]: list }));
    } catch {
      this.outfitsState.update(s => ({ ...s, [gap.code]: 'error' }));
    }
  }

  onPhotoError(code: string): void {
    this.photoFailed.update(s => new Set(s).add(code));
  }

  /** Sin foto del básico, su silueta pintada con su color. */
  /** Ocasión sin cubrir cuyo «qué te falta» se está enseñando. */
  readonly pickedOccasion = signal<OccasionCoverage | null>(null);

  pickOccasion(o: OccasionCoverage): void {
    this.pickedOccasion.set(this.pickedOccasion()?.code === o.code ? null : o);
  }

  thumbOf(g: EssentialRef) {
    const colors = g.colorHex
      ? [{ code: g.colorCode ?? '', hex: g.colorHex, detectedHex: null, percentage: 100, primary: true }]
      : [];
    return { categoryCode: g.categoryCode, slot: g.slot, colors, thumbnailUrl: null };
  }

  async ngOnInit(): Promise<void> {
    try {
      const [gaps, occasions, forgotten] = await Promise.all([
        firstValueFrom(this.api.gaps()),
        firstValueFrom(this.api.occasions()),
        firstValueFrom(this.api.underused()),
      ]);
      this.gaps.set(gaps);
      this.occasions.set(occasions);
      this.forgotten.set(forgotten);
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    }
  }

  async dismiss(gap: Gap): Promise<void> {
    try {
      await firstValueFrom(this.api.dismiss(gap.code));
      this.gaps.update(list => (list ?? []).filter(g => g.code !== gap.code));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    }
  }

  round(value: number): number {
    return Math.round(value);
  }
}
