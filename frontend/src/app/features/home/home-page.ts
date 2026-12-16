import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Garment, GarmentApi, Slot } from '../../core/api/garment.api';
import { Me, MeApi } from '../../core/api/me.api';
import { Outfit, OutfitApi } from '../../core/api/outfit.api';
import { messageKeyOf } from '../../core/http/problem';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { ReasonPipe } from '../../shared/i18n/reason.pipe';

/** Prendas que se ven en el outfit del día (los complementos se quedan en Outfits, con el detalle). */
const MAIN_SLOTS: Slot[] = ['OUTERWEAR', 'MIDLAYER', 'TOP', 'ONE_PIECE', 'BOTTOM', 'FOOTWEAR'];
/** A partir de cuántos días sin ponerse una prenda se propone «darle una vuelta». */
const FORGOTTEN_DAYS = 21;
/** Ideas que se piden de una vez para poder pasar a la siguiente con «Otro» sin esperar. */
const BATCH = 5;

/**
 * Inicio: «tu día». A diferencia de Outfits (explorar con filtros, nota y desglose), aquí hay una sola
 * propuesta en grande para hoy, con dos decisiones rápidas (me lo pongo / otro), una prenda olvidada
 * para recuperar y los accesos al resto de la app.
 */
@Component({
  selector: 'app-home-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, GarmentThumb, ReasonPipe],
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

      <section class="today" aria-labelledby="today-title">
        <p class="eyebrow" id="today-title">{{ worn() ? 'Hoy llevas' : 'Hoy te pondría…' }}</p>
        @if (loading()) {
          <div class="loading" role="status"><div class="spinner spinner-dark"></div>Eligiendo qué ponerte…</div>
        } @else if (problem(); as key) {
          <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
        } @else if (current(); as o) {
          <ul class="look" [class.many]="pieces().length > 4" aria-label="Prendas del outfit de hoy">
            @for (g of pieces(); track g.id) {
              <li>
                <a [routerLink]="['/armario', g.id]">
                  <app-garment-thumb [garment]="g" />
                  <span>{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
                </a>
              </li>
            }
          </ul>
          @if (o.reasons.length) {
            <p class="why">{{ o.reasons[0] | reason }}</p>
          }
          @if (worn()) {
            <p class="done">✓ Apuntado. ¡A disfrutarlo!</p>
          } @else {
            <div class="actions">
              <button type="button" class="btn btn-primary" (click)="wear()" [disabled]="busy()">Me lo pongo</button>
              <button type="button" class="btn btn-ghost" (click)="next()" [disabled]="busy()">Otro ↻</button>
            </div>
          }
        } @else {
          <p class="empty">Cuando tengas una parte de arriba, una de abajo (o un vestido) y calzado, aquí verás tu outfit del día.</p>
        }
      </section>
      <a class="more" routerLink="/outfits">Más ideas, por ocasión y tiempo →</a>

      @if (forgotten(); as f) {
        <h2 class="section-title">Dale una vuelta</h2>
        <a class="card forgotten" [routerLink]="['/outfits']" [queryParams]="{ prenda: f.garment.id }">
          <app-garment-thumb class="thumb" [garment]="f.garment" />
          <span class="text">
            <strong>{{ f.garment.name || ('catalog.category.' + f.garment.categoryCode | transloco) }}</strong>
            <small>{{ f.days === null ? 'Aún no la has estrenado' : 'No te la pones desde hace ' + f.days + ' días' }}</small>
            <span class="link">Ver outfits con esta prenda →</span>
          </span>
        </a>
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
        <p class="stats">
          <a routerLink="/armario"><strong>{{ m.stats.garments }}</strong> prendas</a> ·
          <a routerLink="/outfits"><strong>{{ m.stats.savedOutfits }}</strong> outfits guardados</a> ·
          <a routerLink="/perfil"><strong>{{ m.stats.timesWorn }}</strong> usos anotados</a>
        </p>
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

    /* Outfit del día: un bloque visual grande, sin nota ni desglose (eso está en Outfits) */
    .today {
      margin-top: 20px; padding: 18px 16px 16px; border-radius: var(--radius-l, 20px);
      background: linear-gradient(160deg, var(--c-primary) 0%, var(--c-primary-dark) 100%); color: #fff;
      box-shadow: 0 10px 24px rgb(0 0 0 / 12%);
    }
    .eyebrow { margin: 0 0 12px; font-size: 13px; font-weight: 700; letter-spacing: .08em; text-transform: uppercase; opacity: .85; }
    .look {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(0, 1fr)); gap: 8px; margin: 0; padding: 0; list-style: none;
      a { display: grid; gap: 6px; color: #fff; text-decoration: none; }
      app-garment-thumb { aspect-ratio: 3 / 4; border: 0; border-radius: 14px; }
      span { font-size: 12px; line-height: 1.25; text-align: center; opacity: .9;
             overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    }
    .look.many { grid-template-columns: repeat(3, 1fr); }
    .why { margin: 14px 0 0; font-size: 15px; line-height: 1.4; }
    .actions { display: grid; grid-template-columns: 1.4fr 1fr; gap: 8px; margin-top: 14px; }
    .actions .btn-primary { background: #fff; color: var(--c-primary-dark); border-color: #fff; }
    .actions .btn-ghost { color: #fff; border-color: rgb(255 255 255 / 60%); background: transparent; }
    .done { margin: 14px 0 0; padding: 10px 12px; border-radius: var(--radius-m); background: rgb(255 255 255 / 16%); font-weight: 600; }
    .today .loading { color: #fff; }
    .today .empty { margin: 0; opacity: .9; }
    .more { display: block; margin: 10px 2px 0; text-align: right; font-size: 14px; font-weight: 600; color: var(--c-primary-dark); }

    .forgotten {
      display: grid; grid-template-columns: 76px 1fr; gap: 12px; align-items: center; padding: 10px;
      color: inherit; text-decoration: none;
      .thumb { width: 76px; }
      .text { display: grid; gap: 2px; }
      strong { color: var(--c-text); }
      small { color: var(--c-text-2); }
      .link { margin-top: 4px; font-size: 13px; font-weight: 600; color: var(--c-primary-dark); }
    }
    .shortcuts { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
    .shortcut {
      display: grid; gap: 2px; padding: 12px; color: inherit; text-decoration: none;
      span { font-size: 24px; } strong { color: var(--c-primary-dark); } small { color: var(--c-text-2); font-size: 12px; }
    }
    .stats {
      margin: 20px 0 0; text-align: center; font-size: 13px; color: var(--c-text-2);
      a { color: inherit; text-decoration: none; } strong { color: var(--c-primary-dark); }
    }
    .loading { padding: 32px 0; text-align: center; color: var(--c-text-2); }
  `,
})
export class HomePage implements OnInit {
  private readonly meApi = inject(MeApi);
  private readonly outfits = inject(OutfitApi);
  private readonly garmentApi = inject(GarmentApi);

  readonly today = new Date().toLocaleDateString('es-ES', { weekday: 'long', day: 'numeric', month: 'long' });
  readonly me = signal<Me | null>(null);
  /** Inicial del nombre para el botón del perfil (arriba a la derecha). */
  readonly initial = computed(() => this.me()?.displayName?.trim().charAt(0).toUpperCase() || '👤');

  /** Tanda de ideas para hoy y cuál se está enseñando. */
  readonly ideas = signal<Outfit[]>([]);
  readonly index = signal(0);
  readonly current = computed(() => this.ideas()[this.index()] ?? null);
  /** Prendas principales del outfit, de arriba a abajo. */
  readonly pieces = computed(() => (this.current()?.garments ?? [])
    .filter(g => MAIN_SLOTS.includes(g.slot))
    .sort((a, b) => MAIN_SLOTS.indexOf(a.slot) - MAIN_SLOTS.indexOf(b.slot)));
  readonly worn = signal(false);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly problem = signal<string | null>(null);
  readonly toast = signal<string | null>(null);

  private readonly wardrobe = signal<Garment[]>([]);
  /** La prenda principal que más tiempo lleva sin ponerse (o una sin estrenar), fuera del outfit de hoy. */
  readonly forgotten = computed(() => {
    const inToday = new Set((this.current()?.garments ?? []).map(g => g.id));
    const now = Date.now();
    const candidates = this.wardrobe()
      .filter(g => g.status === 'ACTIVE' && MAIN_SLOTS.includes(g.slot) && !inToday.has(g.id))
      .map(g => ({ garment: g, days: g.lastWornOn ? Math.floor((now - Date.parse(g.lastWornOn)) / 86_400_000) : null }));
    const old = candidates.filter(c => c.days !== null && c.days >= FORGOTTEN_DAYS).sort((a, b) => b.days! - a.days!);
    return old[0] ?? candidates.find(c => c.days === null) ?? null;
  });
  private toastTimer?: ReturnType<typeof setTimeout>;

  async ngOnInit(): Promise<void> {
    this.meApi.get().subscribe({ next: m => this.me.set(m), error: () => this.me.set(null) });
    this.garmentApi.list({ status: ['ACTIVE'], size: 200 }).subscribe({ next: p => this.wardrobe.set(p.content), error: () => {} });
    await this.loadIdeas();
  }

  private async loadIdeas(): Promise<void> {
    this.loading.set(true);
    this.problem.set(null);
    try {
      const r = await firstValueFrom(this.outfits.generate({ occasionCode: 'CASUAL_DAY', count: BATCH }));
      this.ideas.set(r.outfits);
      this.index.set(0);
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.loading.set(false);
    }
  }

  /** «Otro»: pasa a la siguiente idea (y se lo cuenta al motor como «esta no»); al acabar la tanda, pide otra. */
  async next(): Promise<void> {
    const skipped = this.current();
    if (skipped) this.outfits.feedback(skipped.id, 'SKIP').subscribe({ error: () => {} });
    if (this.index() + 1 < this.ideas().length) {
      this.index.update(i => i + 1);
      return;
    }
    await this.loadIdeas();
    // Con pocas prendas puede que no haya otra combinación: mejor decirlo que repetir la misma sin avisar
    const same = (o: Outfit | null) => (o?.garments ?? []).map(g => g.id).sort().join();
    if (skipped && same(this.current()) === same(skipped)) {
      this.showToast('Con tu armario no hay más combinaciones para hoy. Prueba otra ocasión en Outfits');
    }
  }

  async wear(): Promise<void> {
    const o = this.current();
    if (!o) return;
    this.busy.set(true);
    try {
      await firstValueFrom(this.outfits.feedback(o.id, 'WEAR'));
      this.worn.set(true);
      this.showToast('Hemos sumado un uso a cada prenda');
      this.meApi.get().subscribe(m => this.me.set(m));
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
