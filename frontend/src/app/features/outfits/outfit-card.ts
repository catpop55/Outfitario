import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { swatchOf } from '../../core/api/garment.api';
import { FeedbackReason, FeedbackType, Outfit } from '../../core/api/outfit.api';
import { ReasonPipe } from '../../shared/i18n/reason.pipe';

export interface FeedbackEvent {
  outfit: Outfit;
  type: FeedbackType;
  reason?: FeedbackReason;
}

const CRITERIA = ['color', 'taste', 'formality', 'style', 'pattern', 'weather', 'rotation'];
const WEIGHTS: Record<string, number> = { color: 25, taste: 20, formality: 15, style: 15, pattern: 10, weather: 10, rotation: 5 };

/** Tarjeta de un outfit: sus prendas, la puntuación del motor, los motivos y las acciones de valoración. */
@Component({
  selector: 'app-outfit-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, ReasonPipe],
  template: `
    @let o = outfit();
    <article class="card outfit" [class.discarded]="o.status === 'DISCARDED'">
      @if (o.status === 'DISCARDED') {
        <p class="gone">Descartado. No te lo volveremos a proponer en 30 días.</p>
      } @else {
        <ul class="pieces">
          @for (g of o.garments; track g.id) {
            <li>
              <a [routerLink]="['/armario', g.id]" [title]="g.name || ('catalog.category.' + g.categoryCode | transloco)">
                @if (g.thumbnailUrl) {
                  <img [src]="g.thumbnailUrl" alt="" loading="lazy" />
                } @else {
                  <span class="swatch" [style.background]="swatch(g)"></span>
                }
                <span class="label">{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
              </a>
            </li>
          }
        </ul>

        <div class="meta">
          <span class="score" [class.good]="o.score >= 75" [class.low]="o.score < 60"
                [attr.aria-label]="'Puntuación ' + score() + ' de 100'">{{ score() }}<small>/100</small></span>
          @if (o.occasionCode) { <span class="badge">{{ 'catalog.occasion.' + o.occasionCode | transloco }}</span> }
          @if (o.status === 'SAVED') { <span class="badge saved">Guardado</span> }
        </div>

        @if (o.reasons.length) {
          <ul class="reasons">
            @for (r of o.reasons; track r) { <li>{{ r | reason }}</li> }
          </ul>
        }

        @if (o.breakdown) {
          <details>
            <summary>¿Por qué esta puntuación?</summary>
            <dl class="criteria">
              @for (c of criteria; track c) {
                <div>
                  <dt>{{ 'criteria.' + c | transloco }} <small>{{ weights[c] }} %</small></dt>
                  <dd><span class="bar" [style.--v]="o.breakdown[c] ?? 0"></span>{{ percent(o.breakdown[c]) }}</dd>
                </div>
              }
            </dl>
          </details>
        }

        @if (askingReason()) {
          <div class="why" role="group" aria-label="¿Qué no te gusta?">
            <p>¿Qué no te convence? <small>(así aprendemos)</small></p>
            <div class="chips">
              @for (r of dislikeReasons; track r) {
                <button type="button" class="chip" (click)="send('DISLIKE', r)">{{ 'feedbackReason.' + r | transloco }}</button>
              }
            </div>
            <button type="button" class="btn btn-ghost small" (click)="askingReason.set(false)">Cancelar</button>
          </div>
        } @else {
          <div class="actions">
            @if (mode() === 'idea') {
              <button type="button" class="icon" [class.on]="liked()" [attr.aria-pressed]="liked()"
                      (click)="like()" [disabled]="busy()" aria-label="Me gusta" title="Me gusta">👍</button>
              <button type="button" class="icon" (click)="askingReason.set(true)" [disabled]="busy()"
                      aria-label="No me gusta" title="No me gusta">👎</button>
              @if (o.status !== 'SAVED') {
                <button type="button" class="btn btn-ghost" (click)="send('SAVE')" [disabled]="busy()">Guardar</button>
              }
            } @else {
              <button type="button" class="icon fav" [class.on]="o.favorite" [attr.aria-pressed]="o.favorite"
                      (click)="favoriteToggled.emit(o)" [disabled]="busy()"
                      [attr.aria-label]="o.favorite ? 'Quitar de favoritos' : 'Marcar como favorito'">♥</button>
              <button type="button" class="btn btn-ghost" (click)="removed.emit(o)" [disabled]="busy()">Eliminar</button>
            }
            <button type="button" class="btn btn-primary" (click)="send('WEAR')" [disabled]="busy()">Me lo pongo hoy</button>
          </div>
        }
      }
    </article>
  `,
  styles: `
    .outfit { padding: 12px; }
    .outfit.discarded { background: var(--c-bg); border-style: dashed; }
    .gone { margin: 0; font-size: 14px; color: var(--c-text-2); text-align: center; }
    .pieces {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(84px, 1fr)); gap: 8px; margin: 0; padding: 0; list-style: none;
      a { display: grid; gap: 4px; color: inherit; text-decoration: none; text-align: center; }
      img, .swatch { display: block; width: 100%; aspect-ratio: 1; border: 1px solid var(--c-border); border-radius: var(--radius-s); object-fit: cover; }
      .label { overflow: hidden; font-size: 11px; line-height: 1.2; white-space: nowrap; text-overflow: ellipsis; }
    }
    .meta { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 12px; }
    .score {
      padding: 2px 10px; border-radius: 999px; background: var(--c-bg); border: 1px solid var(--c-border);
      font-size: 18px; font-weight: 800; color: var(--c-primary-dark);
      small { font-size: 12px; font-weight: 600; color: var(--c-text-2); }
      &.good { background: #e8f5e9; border-color: #b9dcbb; color: var(--c-success); }
      &.low { background: var(--c-warning-bg); border-color: #ecd9a4; color: var(--c-warning); }
    }
    .saved { color: var(--c-success); border-color: #b9dcbb; }
    .reasons {
      display: grid; gap: 4px; margin: 10px 0 0; padding: 0; list-style: none; font-size: 14px;
      li::before { content: '✓ '; color: var(--c-success); font-weight: 700; }
    }
    details { margin-top: 8px; font-size: 13px; }
    summary { min-height: 32px; color: var(--c-primary); cursor: pointer; }
    .criteria {
      display: grid; gap: 6px; margin: 4px 0 0;
      div { display: grid; grid-template-columns: 120px 1fr; gap: 8px; align-items: center; }
      dt small { color: var(--c-text-2); }
      dd { display: flex; align-items: center; gap: 8px; margin: 0; }
    }
    .bar { flex: 1; height: 8px; border-radius: 4px; background: linear-gradient(90deg, var(--c-primary) calc(var(--v) * 100%), var(--c-border) 0); }
    .actions, .why .chips { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 12px; }
    .actions .btn-primary { margin-left: auto; }
    .icon {
      width: var(--tap); height: var(--tap); border: 1px solid var(--c-border-strong); border-radius: 50%;
      background: var(--c-surface); font-size: 18px; cursor: pointer;
      &.on { border-color: var(--c-primary); background: #f4eff9; }
      &.fav { color: var(--c-border-strong); }
      &.fav.on { color: var(--c-accent); border-color: var(--c-accent); background: var(--c-surface); }
    }
    .why { margin-top: 12px; p { margin: 0; font-size: 14px; font-weight: 600; } small { font-weight: 400; color: var(--c-text-2); } }
    .small { min-height: 36px; margin-top: 8px; padding: 0 12px; font-size: 13px; }
  `,
})
export class OutfitCard {
  readonly outfit = input.required<Outfit>();
  /** idea = sugerencia del motor · saved = outfit guardado */
  readonly mode = input<'idea' | 'saved'>('idea');
  readonly busy = input(false);

  readonly feedback = output<FeedbackEvent>();
  readonly removed = output<Outfit>();
  readonly favoriteToggled = output<Outfit>();

  readonly criteria = CRITERIA;
  readonly weights = WEIGHTS;
  readonly dislikeReasons: FeedbackReason[] = ['COLORS', 'STYLE', 'FORMALITY', 'WEATHER', 'COMFORT', 'REPEATED', 'OTHER'];
  readonly askingReason = signal(false);
  readonly liked = signal(false);
  readonly score = computed(() => Math.round(this.outfit().score));

  swatch = swatchOf;

  percent(value: number | undefined): string {
    return `${Math.round((value ?? 0) * 100)}`;
  }

  like(): void {
    if (this.liked()) return;
    this.liked.set(true);
    this.send('LIKE');
  }

  send(type: FeedbackType, reason?: FeedbackReason): void {
    this.askingReason.set(false);
    this.feedback.emit({ outfit: this.outfit(), type, reason });
  }
}
