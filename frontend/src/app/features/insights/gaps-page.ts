import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Garment } from '../../core/api/garment.api';
import { Gap, InsightsApi, OccasionCoverage } from '../../core/api/insights.api';
import { messageKeyOf } from '../../core/http/problem';
import { GarmentThumb } from '../../shared/garment/garment-thumb';

/** «¿Qué me falta?»: básicos que más outfits nuevos darían, ocasiones cubiertas y prendas olvidadas. */
@Component({
  selector: 'app-gaps-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, GarmentThumb],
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
                <p class="unlock">+{{ g.newOutfits }} outfits nuevos</p>
                @if (g.coversOccasions.length) {
                  <p class="covers">Te permitiría vestirte para:
                    @for (o of g.coversOccasions; track o; let last = $last) {
                      {{ ('catalog.occasion.' + o | transloco).toLowerCase() }}{{ last ? '' : ', ' }}
                    }
                  </p>
                }
                <div class="actions">
                  <a class="btn btn-ghost" routerLink="/tienda" [queryParams]="{ categoria: g.categoryCode }">Mirar en tienda</a>
                  <button type="button" class="btn btn-ghost quiet" (click)="dismiss(g)">No me interesa</button>
                </div>
              </div>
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
        <ul class="occasions">
          @for (o of list; track o.code) {
            <li [class.no]="!o.covered">
              <span aria-hidden="true">{{ o.covered ? '✓' : '✗' }}</span>
              {{ 'catalog.occasion.' + o.code | transloco }}
              @if (o.bestScore !== null) { <small>{{ round(o.bestScore) }}/100</small> }
              @else { <span class="visually-hidden">(sin outfit posible)</span> }
            </li>
          }
        </ul>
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
    .gap { display: flex; gap: 14px; padding: 14px; }
    .gap > .photo {
      flex: none; width: 88px; height: 88px; border: 1px solid var(--c-border); border-radius: var(--radius-m);
      background: #f3f2f5; object-fit: contain;
    }
    .info { flex: 1; min-width: 0; }
    .info h2 { font-size: 17px; }
    .details, .covers { margin: 2px 0 0; font-size: 14px; color: var(--c-text-2); }
    .unlock { display: inline-block; margin: 8px 0 0; padding: 2px 10px; border-radius: 999px; background: #e8f5e9; color: var(--c-success); font-size: 14px; font-weight: 700; }
    .actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; .btn { min-height: 38px; padding: 0 14px; font-size: 14px; } }
    .quiet { border-color: var(--c-border-strong); color: var(--c-text-2); }
    .occasions {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 6px; margin: 0; padding: 0; list-style: none;
      li { display: flex; align-items: center; gap: 6px; padding: 8px 10px; border: 1px solid #b9dcbb; border-radius: var(--radius-m); background: #f3faf3; font-size: 14px; }
      li span { color: var(--c-success); font-weight: 700; }
      li.no { border-color: var(--c-border); background: var(--c-surface); color: var(--c-text-2); }
      li.no span { color: var(--c-error); }
      small { margin-left: auto; color: var(--c-text-2); }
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

  onPhotoError(code: string): void {
    this.photoFailed.update(s => new Set(s).add(code));
  }

  /** Sin foto del básico, su silueta pintada con su color. */
  thumbOf(g: Gap) {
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
