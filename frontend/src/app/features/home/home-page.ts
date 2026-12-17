import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { Garment, GarmentApi, Slot } from '../../core/api/garment.api';
import { Me, MeApi } from '../../core/api/me.api';
import { Outfit, OutfitApi } from '../../core/api/outfit.api';
import { messageKeyOf } from '../../core/http/problem';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { TodayLook } from './today-look';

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
  imports: [RouterLink, TranslocoPipe, GarmentThumb, TodayLook],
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
        <p class="kicker">{{ today }}</p>
        <h1>Hola{{ me() ? ', ' : '' }}<em>{{ me()?.displayName }}</em></h1>
      </header>

      @if (me(); as m) {
        @if (m.stats.garments < 3) {
          <section class="paper start">
            <h2>Empieza por tu armario</h2>
            <p>Hazle una foto a algo de arriba, algo de abajo y unos zapatos, y te propondremos tu primer outfit.</p>
            <a class="ink-btn" routerLink="/armario">Añadir prendas</a>
          </section>
        }
        @if (m.stats.drafts > 0) {
          <a class="paper drafts" routerLink="/armario">
            Tienes {{ m.stats.drafts }} {{ m.stats.drafts === 1 ? 'prenda' : 'prendas' }} sin terminar de revisar <span aria-hidden="true">→</span>
          </a>
        }
      }

      @if (problem(); as key) {
        <p class="alert alert-error look-error" role="alert">{{ key | transloco }}</p>
      } @else {
        <app-today-look [outfit]="current()" [pieces]="pieces()" [loading]="loading()" [worn]="worn()" [busy]="busy()"
                        [counter]="!worn() && ideas().length > 1 ? index() + 1 + '/' + ideas().length : null"
                        (wear)="wear()" (again)="next()" />
      }
      <a class="more" routerLink="/outfits">Más ideas, por ocasión y tiempo →</a>

      @if (forgotten(); as f) {
        <h2 class="rubric">Dale una vuelta</h2>
        <a class="paper forgotten" [routerLink]="['/outfits']" [queryParams]="{ prenda: f.garment.id }">
          <span class="frame">
            @if (f.garment.cutoutUrl; as url) { <img [src]="url" alt="" /> } @else { <app-garment-thumb class="flat" [garment]="f.garment" /> }
          </span>
          <span class="text">
            <strong>{{ f.garment.name || ('catalog.category.' + f.garment.categoryCode | transloco) }}</strong>
            <small>{{ f.days === null ? 'Aún no la has estrenado' : 'No te la pones desde hace ' + f.days + ' días' }}</small>
            <span class="link">Ver outfits con esta prenda →</span>
          </span>
        </a>
      }

      <h2 class="rubric">Te puede interesar</h2>
      <div class="shortcuts">
        <a class="paper shortcut" routerLink="/que-me-falta">
          <span class="tag">Armario</span>
          <strong>¿Qué me falta?</strong>
          <small>Los básicos que más outfits nuevos te darían</small>
          <span class="arrow" aria-hidden="true">→</span>
        </a>
        <a class="paper shortcut" routerLink="/tienda">
          <span class="tag">Compras</span>
          <strong>Modo tienda</strong>
          <small>Hazle una foto antes de comprar</small>
          <span class="arrow" aria-hidden="true">→</span>
        </a>
      </div>

      @if (me(); as m) {
        <nav class="stats" aria-label="Tu armario en números">
          <a routerLink="/armario"><span class="n">{{ m.stats.garments }}</span><span class="l">Prendas</span></a>
          <a routerLink="/outfits"><span class="n">{{ m.stats.savedOutfits }}</span><span class="l">Outfits guardados</span></a>
          <a routerLink="/perfil"><span class="n">{{ m.stats.timesWorn }}</span><span class="l">Usos anotados</span></a>
        </nav>
      }
    </main>

    @if (toast(); as message) {
      <div class="toast" role="status">{{ message }}</div>
    }
  `,
  styles: `
    /* Mismo papel, tinta y letra serif que «El look de hoy», para que Inicio se lea como una sola revista */
    :host { --ink: #1f1a24; --paper: #fbf8f4; --line: #ece4dc; --serif: 'Didot', 'Bodoni 72', 'Playfair Display', 'Times New Roman', Georgia, serif; }
    .profile-link { display: flex; align-items: center; gap: 8px; color: var(--ink); font-weight: 600; font-size: 14px; text-decoration: none; }
    .avatar {
      display: grid; place-items: center; width: 38px; height: 38px; border-radius: 50%;
      background: var(--ink); color: #fff; font-family: var(--serif); font-size: 18px;
    }
    .kicker, .rubric, .tag, .stats .l, .more, .link {
      font-size: 11px; font-weight: 700; letter-spacing: .14em; text-transform: uppercase; color: var(--ink);
    }
    .kicker { margin: 0; color: var(--c-text-2); }
    .hello h1 { margin: 4px 0 0; font-family: var(--serif); font-weight: 400; font-size: 36px; line-height: 1; em { color: var(--c-accent); } }
    .paper { display: block; border: 1px solid var(--line); border-radius: 20px; background: var(--paper); color: var(--ink); text-decoration: none; }
    .start { margin-top: 16px; padding: 18px; h2 { font-family: var(--serif); font-weight: 400; font-size: 24px; } p { margin: 6px 0 14px; color: var(--c-text-2); } }
    .ink-btn {
      display: inline-flex; align-items: center; min-height: 44px; padding: 0 20px; border-radius: 999px;
      background: var(--ink); color: #fff; font-weight: 700; text-decoration: none;
    }
    .drafts { margin-top: 16px; padding: 12px 16px; font-weight: 600; background: #f1e7da; }
    .look-error { margin-top: 20px; }
    .more { display: block; margin: 12px 4px 0; text-align: right; text-decoration: underline; text-underline-offset: 4px; }
    .rubric { display: flex; align-items: center; gap: 12px; margin: 28px 0 12px; &::after { content: ''; flex: 1; border-top: 1px solid var(--ink); } }
    .forgotten {
      display: grid; grid-template-columns: 84px 1fr; gap: 14px; align-items: center; padding: 12px;
      .text { display: grid; gap: 4px; }
      strong { font-family: var(--serif); font-weight: 400; font-size: 22px; line-height: 1.1; }
      small { color: var(--c-text-2); font-style: italic; }
      .link { margin-top: 4px; color: var(--c-accent); }
    }
    .frame {
      display: grid; place-items: center; aspect-ratio: 3 / 4; padding: 12%; border-radius: 12px; background: #f1e7da;
      img, .flat { width: 100%; height: 100%; } img { object-fit: contain; filter: drop-shadow(0 6px 8px rgb(50 35 30 / 20%)); }
      .flat { aspect-ratio: auto; border: 0; background: transparent; }
    }
    .shortcuts { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
    .shortcut {
      position: relative; display: grid; align-content: start; gap: 4px; padding: 14px 14px 36px;
      &:nth-child(1) { background: #e7e3ee; } &:nth-child(2) { background: #e5ebe4; }
      strong { font-family: var(--serif); font-weight: 400; font-size: 22px; line-height: 1.1; }
      small { color: var(--c-text-2); font-size: 13px; }
      .tag { color: var(--c-text-2); font-size: 10px; }
      .arrow { position: absolute; right: 14px; bottom: 10px; font-size: 18px; }
    }
    .paper:hover { border-color: var(--ink); }
    .stats {
      display: grid; grid-template-columns: repeat(3, 1fr); margin: 28px 0 0; padding-top: 14px; border-top: 1px solid var(--ink);
      a { text-align: center; color: inherit; text-decoration: none; } a + a { border-left: 1px solid var(--line); }
      .n { display: block; font-family: var(--serif); font-size: 30px; line-height: 1; color: var(--ink); }
      .l { display: block; margin-top: 6px; font-size: 10px; color: var(--c-text-2); }
    }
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
