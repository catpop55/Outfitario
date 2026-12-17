import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { Garment } from '../../core/api/garment.api';
import { Outfit } from '../../core/api/outfit.api';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { ReasonPipe } from '../../shared/i18n/reason.pipe';

/** Fondos suaves de las láminas, como en las páginas de producto de una revista. */
const TONES = ['#efe6df', '#e7e3ee', '#e5ebe4', '#f1e7da', '#e3e9ef', '#efe2e6'];

/**
 * Look del día en Inicio, con estilo de revista de moda: cabecera, titular serif, cada prenda en su lámina
 * (mismo tamaño, fondo de color suave, numerada) y el motivo como cita destacada. Solo pinta: la lógica
 * (ideas, «me lo pongo», «otra») está en Inicio.
 */
@Component({
  selector: 'app-today-look',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, GarmentThumb, ReasonPipe],
  template: `
    <article class="mag" aria-labelledby="look-title">
      <header class="masthead">
        <span>Outfitario · Edición diaria</span>
        <span>{{ counter() ? 'Idea ' + counter() : issue }}</span>
      </header>

      <div class="spread">
        <div class="copy">
          <h2 id="look-title">El look <em>{{ worn() ? 'que llevas' : 'de hoy' }}</em></h2>
          @if (loading()) {
            <p class="lead">Eligiendo qué ponerte…</p>
          } @else if (outfit(); as o) {
            @if (o.reasons.length) {
              <blockquote>{{ o.reasons[0] | reason }}</blockquote>
            }
            @if (worn()) {
              <p class="done"><span aria-hidden="true">✓</span> Apuntado. ¡Que lo disfrutes!</p>
            } @else {
              <div class="actions">
                <button type="button" class="wear" (click)="wear.emit()" [disabled]="busy()">Me lo pongo</button>
                <button type="button" class="again" (click)="again.emit()" [disabled]="busy()">Otra idea</button>
              </div>
            }
          } @else {
            <p class="lead">Cuando tengas algo de arriba, de abajo (o un vestido) y calzado, aquí verás tu look del día.</p>
          }
        </div>

        <ol class="plates" [style.--cols]="columns()" [class.loading]="loading()" aria-label="Prendas del look">
          @if (loading()) {
            @for (n of [1, 2, 3]; track n) { <li class="plate"><span class="frame"></span></li> }
          } @else {
            @for (g of pieces(); track g.id; let i = $index) {
              <li class="plate" [style.animation-delay]="i * 80 + 'ms'">
                <a [routerLink]="['/armario', g.id]">
                  <span class="frame" [style.background]="tone(i)">
                    <span class="num">{{ i + 1 < 10 ? '0' + (i + 1) : i + 1 }}</span>
                    @if (g.cutoutUrl; as url) { <img [src]="url" alt="" /> } @else { <app-garment-thumb class="flat" [garment]="g" /> }
                  </span>
                  <span class="caption">{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
                </a>
              </li>
            }
          }
        </ol>
      </div>
    </article>
  `,
  styles: `
    :host { display: block; margin-top: 20px; }
    .mag {
      padding: 18px 18px 22px; border-radius: 24px; background: #fbf8f4;
      border: 1px solid #ece4dc; box-shadow: 0 18px 40px -24px rgb(60 40 30 / 35%);
      --serif: 'Didot', 'Bodoni 72', 'Playfair Display', 'Times New Roman', Georgia, serif;
    }
    .masthead {
      display: flex; justify-content: space-between; gap: 12px; padding-bottom: 10px; border-bottom: 1px solid #1f1a24;
      font-size: 11px; font-weight: 700; letter-spacing: .16em; text-transform: uppercase; color: #1f1a24;
    }
    /* En el móvil: titular, láminas, cita y botones (primero se ven las prendas) */
    .spread { display: grid; gap: 16px; margin-top: 16px; }
    .copy { display: contents; }
    h2 { order: 0; } .plates { order: 1; } blockquote, .lead { order: 2; } .actions, .done { order: 3; }
    blockquote, .lead, .actions, .done { margin-top: 0; }
    h2 {
      margin: 0; font-family: var(--serif); font-weight: 400; font-size: 44px; line-height: .95; letter-spacing: -.01em;
      em { display: block; font-style: italic; color: var(--c-accent); }
    }
    .lead { margin: 12px 0 0; color: var(--c-text-2); font-style: italic; }
    blockquote {
      position: relative; margin: 16px 0 0; padding-left: 26px;
      font-family: var(--serif); font-style: italic; font-size: 19px; line-height: 1.35; color: #3a3140;
      &::before { content: '“'; position: absolute; left: 0; top: -10px; font-size: 48px; line-height: 1; color: var(--c-accent); }
    }
    .actions { display: flex; gap: 10px; margin-top: 18px; }
    .wear, .again {
      min-height: 48px; padding: 0 20px; border-radius: 999px; cursor: pointer; font: inherit; font-weight: 700;
      letter-spacing: .02em;
    }
    .wear { flex: 1; border: 1px solid #1f1a24; background: #1f1a24; color: #fff; &:hover { background: var(--c-primary-dark); } }
    .again { border: 1px solid #1f1a24; background: transparent; color: #1f1a24; &:hover { background: #f1ebe5; } }
    .wear:disabled, .again:disabled { opacity: .5; cursor: default; }
    .done {
      display: flex; gap: 8px; margin: 18px 0 0; padding: 12px 14px; border-radius: 14px;
      background: #eef6ee; color: var(--c-success); font-weight: 700;
    }
    /* Láminas: todas iguales, la prenda centrada y entera */
    .plates {
      display: grid; grid-template-columns: repeat(var(--cols, 3), minmax(0, 1fr)); gap: 10px;
      margin: 0; padding: 0; list-style: none;
    }
    .plate { animation: rise .45s cubic-bezier(.2, .8, .2, 1) both; a { display: block; color: inherit; text-decoration: none; } }
    .frame {
      position: relative; display: grid; place-items: center; aspect-ratio: 3 / 4; padding: 14%;
      border-radius: 14px; background: #efe9e3; overflow: hidden;
      img, .flat { width: 100%; height: 100%; }
      img { object-fit: contain; filter: drop-shadow(0 8px 10px rgb(50 35 30 / 20%)); transition: transform .3s; }
      .flat { aspect-ratio: auto; border: 0; background: transparent; }
    }
    a:hover .frame img { transform: scale(1.05); }
    .num { position: absolute; top: 8px; left: 10px; font-family: var(--serif); font-size: 15px; color: rgb(31 26 36 / 55%); }
    .caption {
      display: block; margin-top: 8px; text-align: center; font-size: 11px; font-weight: 700; letter-spacing: .12em;
      text-transform: uppercase; color: #1f1a24; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
    }
    .plates.loading .frame {
      background: linear-gradient(100deg, #efe9e3 30%, #f8f4f0 50%, #efe9e3 70%) 0 0 / 300% 100%;
      animation: sweep 1.3s ease-in-out infinite;
    }
    /* Con sitio, doble página: texto a la izquierda, láminas a la derecha (y de tamaño limitado) */
    @media (min-width: 720px) {
      .mag { padding: 24px 28px 28px; }
      .spread { grid-template-columns: minmax(0, 5fr) minmax(0, 7fr); align-items: center; gap: 32px; }
      .copy { display: block; }
      blockquote { margin-top: 16px; } .lead { margin-top: 12px; } .actions, .done { margin-top: 18px; }
      h2 { font-size: 56px; }
      .plates { max-width: 560px; justify-self: end; width: 100%; }
    }
    @keyframes rise { from { opacity: 0; transform: translateY(10px); } }
    @keyframes sweep { from { background-position: 100% 0; } to { background-position: 0 0; } }
    @media (prefers-reduced-motion: reduce) { .plate { animation: none; } }
  `,
})
export class TodayLook {
  readonly outfit = input<Outfit | null>(null);
  /** Prendas principales del outfit, de arriba a abajo. */
  readonly pieces = input<Garment[]>([]);
  readonly loading = input(false);
  readonly worn = input(false);
  readonly busy = input(false);
  /** «2/5» cuando hay varias ideas; null si no hay que enseñarlo. */
  readonly counter = input<string | null>(null);
  readonly wear = output<void>();
  readonly again = output<void>();

  /** «Nº 17 · Dic», como el número de una revista. */
  readonly issue = (() => {
    const d = new Date();
    return `Nº ${d.getDate()} · ${d.toLocaleDateString('es-ES', { month: 'short' }).replace('.', '')}`;
  })();

  /** 3 láminas por fila; con 4 prendas, 2 × 2 para que no queden pequeñas; con 5 o más, 3 por fila. */
  readonly columns = computed(() => {
    const n = this.pieces().length;
    return n === 4 ? 2 : n === 1 ? 1 : n === 2 ? 2 : 3;
  });

  tone(i: number): string {
    return TONES[i % TONES.length];
  }
}
