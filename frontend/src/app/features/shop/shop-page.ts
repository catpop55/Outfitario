import { ChangeDetectionStrategy, Component, computed, inject, input, OnDestroy, OnInit, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { CatalogApi } from '../../core/api/catalog.api';
import { ShopApi, ShopScan } from '../../core/api/shop.api';
import { messageKeyOf } from '../../core/http/problem';
import { compressImage } from '../../shared/camera/compress-image';
import { GarmentThumb } from '../../shared/garment/garment-thumb';
import { ReasonPipe } from '../../shared/i18n/reason.pipe';

/** Modo tienda: «¿me lo compro?». Foto de la prenda + tipo + precio → veredicto con motivos. */
@Component({
  selector: 'app-shop-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe, ReasonPipe, GarmentThumb],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="logo" routerLink="/inicio">Outfit<span>ario</span></a>
    </div>

    <main class="page-content">
      <h1>Modo tienda</h1>

      @if (result(); as s) {
        <section class="verdict card" [attr.data-verdict]="s.verdict" aria-live="polite">
          <div class="head">
            @if (s.candidate?.thumbnailUrl) { <img [src]="s.candidate!.thumbnailUrl" alt="" /> }
            <div>
              <p class="label">{{ 'verdict.' + s.verdict | transloco }}</p>
              <p class="what">{{ 'catalog.category.' + s.candidate?.categoryCode | transloco }}
                @if (s.price !== null) { · {{ euros(s.price) }} } @if (s.storeName) { · {{ s.storeName }} }</p>
            </div>
          </div>
          <dl class="numbers">
            <div><dt>Compatibilidad</dt><dd>{{ round(s.compatibility) }}<small>/100</small></dd></div>
            <div><dt>Outfits nuevos</dt><dd>{{ s.newOutfits }}</dd></div>
            <div><dt>Ocasiones</dt><dd>{{ s.newOccasions.length }}<small> {{ s.newOccasions.length === 1 ? 'nueva' : 'nuevas' }}</small></dd></div>
          </dl>
          @if (s.newOccasions.length) {
            <p class="unlock">
              <strong>Ahora no tienes con qué ir a:</strong>
              @for (o of s.newOccasions; track o; let last = $last) {
                {{ 'catalog.occasion.' + o | transloco }}{{ last ? '.' : ', ' }}
              }
              Con esta prenda, sí.
            </p>
          }
          @if (s.idealFor.length) {
            <p class="uses"><strong>Ideal para:</strong>
              @for (o of s.idealFor; track o; let last = $last) {
                {{ 'catalog.occasion.' + o | transloco }}{{ last ? '' : ', ' }}
              }
            </p>
          }
          @if (s.pros.length) {
            <ul class="pros">@for (p of s.pros; track p) { <li>{{ p | reason }}</li> }</ul>
          }
          @if (s.cons.length) {
            <ul class="cons">@for (c of s.cons; track c) { <li>{{ c | reason }}</li> }</ul>
          }
        </section>

        @if (s.similar.length) {
          <h2 class="section-title">Ya tienes algo parecido</h2>
          <ul class="thumbs">
            @for (g of s.similar; track g.id) {
              <li><a [routerLink]="['/armario', g.id]">
                @if (g.thumbnailUrl) { <img [src]="g.thumbnailUrl" alt="" /> } @else { <app-garment-thumb class="swatch" [garment]="g" /> }
                <span>{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
              </a></li>
            }
          </ul>
        }

        @if (s.outfits.length) {
          <h2 class="section-title">Así lo combinarías</h2>
          <div class="outfits">
            @for (o of s.outfits; track $index) {
              <article class="card mini">
                <ul class="thumbs">
                  @for (g of o.garments; track g.id) {
                    <li>
                      @if (g.thumbnailUrl) { <img [src]="g.thumbnailUrl" alt="" /> } @else { <app-garment-thumb class="swatch" [garment]="g" /> }
                      <span>{{ g.name || ('catalog.category.' + g.categoryCode | transloco) }}</span>
                    </li>
                  }
                </ul>
                <p class="score">{{ round(o.score) }}<small>/100</small> @if (o.reasons.length) { · {{ o.reasons[0] | reason }} }</p>
              </article>
            }
          </div>
        }

        @if (problem(); as key) { <p class="alert alert-error" role="alert">{{ key | transloco }}</p> }

        <div class="decide">
          @if (s.decision === 'UNDECIDED') {
            <button type="button" class="btn btn-primary" (click)="purchase(s)" [disabled]="busy()">La he comprado</button>
            <button type="button" class="btn btn-ghost" (click)="discard(s)" [disabled]="busy()">Descartar</button>
          } @else {
            <p class="badge">{{ s.decision === 'BOUGHT' ? 'Comprada · ya está en tu armario' : 'Descartada' }}</p>
          }
          <button type="button" class="btn btn-ghost" (click)="reset()">Analizar otra prenda</button>
        </div>
      } @else {
        <p class="intro">¿Dudas si comprar algo? Hazle una foto y te decimos cuánto partido le sacarías con tu armario.</p>

        <form class="card form" [formGroup]="form" (ngSubmit)="analyze()" novalidate>
          <label class="photo" [class.has]="preview()">
            <input type="file" class="visually-hidden" accept="image/*" capture="environment" (change)="onPhoto($event)" />
            @if (preview(); as url) {
              <img [src]="url" alt="Foto de la prenda" />
              <span class="change">Cambiar foto</span>
            } @else {
              <span class="big" aria-hidden="true">📷</span>
              <span>Hacer una foto a la prenda</span>
            }
          </label>

          <div class="field">
            <label for="category">¿Qué es?</label>
            <select id="category" class="input" formControlName="categoryCode">
              <option value="" disabled>Elige el tipo de prenda…</option>
              @for (group of categoryGroups(); track group.parent.code) {
                <optgroup [label]="'catalog.category.' + group.parent.code | transloco">
                  @for (c of group.children; track c.code) {
                    <option [value]="c.code">{{ 'catalog.category.' + c.code | transloco }}</option>
                  }
                </optgroup>
              }
            </select>
          </div>

          <div class="row">
            <div class="field">
              <label for="price">Precio (€)</label>
              <input id="price" class="input" type="number" inputmode="decimal" min="0" step="0.01" formControlName="price" />
            </div>
            <div class="field">
              <label for="pattern">Estampado</label>
              <select id="pattern" class="input" formControlName="patternCode">
                @for (p of patterns(); track p.code) {
                  <option [value]="p.code">{{ 'catalog.pattern.' + p.code | transloco }}</option>
                }
              </select>
            </div>
          </div>

          <div class="field">
            <label for="store">Tienda <span class="optional">(opcional)</span></label>
            <input id="store" class="input" formControlName="storeName" maxlength="100" />
          </div>

          @if (problem(); as key) { <p class="alert alert-error" role="alert">{{ key | transloco }}</p> }

          <button type="submit" class="btn btn-accent btn-block" [disabled]="busy()">
            {{ busy() ? 'Probándola con tu armario…' : '¿Me la compro?' }}
          </button>
        </form>

        @if (history().length) {
          <h2 class="section-title">Últimos análisis</h2>
          <ul class="history">
            @for (s of history(); track s.id) {
              <li>
                <button type="button" (click)="result.set(s)">
                  @if (s.candidate?.thumbnailUrl) { <img [src]="s.candidate!.thumbnailUrl" alt="" /> }
                  <span class="name">{{ 'catalog.category.' + s.candidate?.categoryCode | transloco }}
                    @if (s.price !== null) { <small>{{ euros(s.price) }}</small> }</span>
                  <span class="badge" [attr.data-verdict]="s.verdict">{{ 'verdict.' + s.verdict | transloco }}</span>
                </button>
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
    .form { display: grid; gap: 16px; padding: 16px; }
    .row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .optional { font-weight: 400; color: var(--c-text-2); }
    .photo {
      position: relative; display: grid; place-items: center; gap: 6px; min-height: 180px; overflow: hidden;
      border: 2px dashed var(--c-border-strong); border-radius: var(--radius-l); background: var(--c-bg);
      color: var(--c-primary); font-weight: 600; text-align: center; cursor: pointer;
      &:has(input:focus-visible) { outline: 3px solid var(--c-primary); outline-offset: 2px; }
      &.has { border-style: solid; }
      img { width: 100%; max-height: 320px; object-fit: contain; }
      .big { font-size: 40px; }
      .change { position: absolute; right: 8px; bottom: 8px; padding: 4px 10px; border-radius: 999px; background: rgb(255 255 255 / 92%); font-size: 13px; }
    }
    .verdict { padding: 16px; border-width: 2px; }
    .verdict[data-verdict=RECOMMENDED] { border-color: #8fca93; background: #f3faf3; }
    .verdict[data-verdict=CONSIDER] { border-color: #e2c873; background: var(--c-warning-bg); }
    .verdict[data-verdict=NOT_RECOMMENDED] { border-color: #e7a3a3; background: #fff5f5; }
    .head { display: flex; align-items: center; gap: 12px; img { width: 72px; height: 72px; border-radius: var(--radius-m); object-fit: cover; } }
    .label { margin: 0; font-size: 24px; font-weight: 800; color: var(--c-primary-dark); }
    .what { margin: 2px 0 0; color: var(--c-text-2); }
    .uses { margin: 12px 0 0; font-size: 14px; line-height: 1.45; color: var(--c-text); }
    .unlock {
      margin: 12px 0 0; padding: 10px 12px; border-radius: var(--radius-m); font-size: 14px; line-height: 1.45;
      background: rgb(255 255 255 / 80%); border-left: 4px solid var(--c-accent);
    }
    .numbers {
      display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin: 14px 0 0;
      div { padding: 8px; border-radius: var(--radius-m); background: rgb(255 255 255 / 70%); text-align: center; }
      dt { font-size: 12px; color: var(--c-text-2); }
      dd { margin: 2px 0 0; font-size: 20px; font-weight: 800; color: var(--c-primary-dark); }
      small { font-size: 12px; font-weight: 600; color: var(--c-text-2); }
    }
    .pros, .cons { display: grid; gap: 4px; margin: 12px 0 0; padding: 0; list-style: none; font-size: 14px; }
    .pros li::before { content: '✓ '; color: var(--c-success); font-weight: 700; }
    .cons li::before { content: '✗ '; color: var(--c-error); font-weight: 700; }
    .thumbs {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(76px, 1fr)); gap: 8px; margin: 0; padding: 0; list-style: none;
      li, a { display: grid; gap: 4px; color: inherit; font-size: 11px; text-align: center; text-decoration: none; }
      span:last-child { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
      img, .swatch { width: 100%; aspect-ratio: 1; border: 1px solid var(--c-border); border-radius: var(--radius-s); object-fit: cover; }
    }
    .outfits { display: grid; gap: 10px; }
    .mini { padding: 10px; }
    .score { margin: 8px 0 0; font-size: 14px; font-weight: 700; small { color: var(--c-text-2); } }
    .decide { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 20px; }
    .alert { margin-top: 12px; }
    .history {
      display: grid; gap: 8px; margin: 0; padding: 0; list-style: none;
      button { display: flex; align-items: center; gap: 10px; width: 100%; padding: 8px; border: 1px solid var(--c-border);
               border-radius: var(--radius-m); background: var(--c-surface); text-align: left; cursor: pointer; }
      img { width: 48px; height: 48px; border-radius: var(--radius-s); object-fit: cover; }
      .name { flex: 1; small { display: block; color: var(--c-text-2); } }
    }
    .badge[data-verdict=RECOMMENDED] { color: var(--c-success); }
    .badge[data-verdict=NOT_RECOMMENDED] { color: var(--c-error); }
    .badge[data-verdict=CONSIDER] { color: var(--c-warning); }
  `,
})
export class ShopPage implements OnInit, OnDestroy {
  private readonly api = inject(ShopApi);
  private readonly catalog = inject(CatalogApi);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  /** ?categoria=SHIRT: llega desde «Qué me falta» con el tipo ya elegido. */
  readonly categoria = input<string>();

  private readonly categories = toSignal(this.catalog.categories$, { initialValue: [] });
  readonly patterns = toSignal(this.catalog.patterns$, { initialValue: [] });
  readonly categoryGroups = computed(() => {
    const all = this.categories();
    return all.filter(c => c.parentCode === null).map(parent => ({ parent, children: all.filter(c => c.parentCode === parent.code) }));
  });

  readonly form = this.fb.nonNullable.group({
    categoryCode: ['', Validators.required],
    price: [null as number | null, Validators.min(0)],
    patternCode: ['SOLID'],
    storeName: [''],
  });
  readonly photo = signal<Blob | null>(null);
  readonly preview = signal<string | null>(null);
  readonly result = signal<ShopScan | null>(null);
  readonly history = signal<ShopScan[]>([]);
  readonly busy = signal(false);
  readonly problem = signal<string | null>(null);


  ngOnInit(): void {
    if (this.categoria()) this.form.controls.categoryCode.setValue(this.categoria()!);
    this.loadHistory();
  }

  ngOnDestroy(): void {
    this.revokePreview();
  }

  async onPhoto(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    try {
      const jpeg = await compressImage(file);
      this.revokePreview();
      this.photo.set(jpeg);
      this.preview.set(URL.createObjectURL(jpeg));
      this.problem.set(null);
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    }
  }

  async analyze(): Promise<void> {
    this.problem.set(null);
    const photo = this.photo();
    if (!photo) {
      this.problem.set('shopForm.photoRequired');
      return;
    }
    if (this.form.invalid) {
      this.problem.set('garment.categoryRequired');
      return;
    }
    const v = this.form.getRawValue();
    this.busy.set(true);
    try {
      const scan = await firstValueFrom(this.api.analyze({
        photo,
        categoryCode: v.categoryCode,
        price: v.price,
        storeName: v.storeName,
        patternCode: v.patternCode,
      }));
      this.result.set(scan);
      this.history.update(list => [scan, ...list]);
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(false);
    }
  }

  async purchase(scan: ShopScan): Promise<void> {
    this.busy.set(true);
    try {
      const updated = await firstValueFrom(this.api.purchase(scan.id));
      // A completar sus datos (nombre, estilo...) en la ficha de la prenda
      await this.router.navigate(['/armario', updated.candidate!.id]);
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(false);
    }
  }

  async discard(scan: ShopScan): Promise<void> {
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.discard(scan.id));
      this.history.update(list => list.filter(s => s.id !== scan.id));
      this.reset();
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.busy.set(false);
    }
  }

  reset(): void {
    this.result.set(null);
    this.problem.set(null);
    this.photo.set(null);
    this.revokePreview();
    this.form.reset({ categoryCode: '', price: null, patternCode: 'SOLID', storeName: '' });
  }

  round(value: number): number {
    return Math.round(value);
  }

  euros(value: number): string {
    return value.toLocaleString('es-ES', { style: 'currency', currency: 'EUR' });
  }

  private loadHistory(): void {
    this.api.history().subscribe({ next: list => this.history.set(list), error: () => this.history.set([]) });
  }

  private revokePreview(): void {
    const url = this.preview();
    if (url) URL.revokeObjectURL(url);
    this.preview.set(null);
  }
}
