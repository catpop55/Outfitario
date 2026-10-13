import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, input, OnInit, output, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { CatalogApi, CategoryDto } from '../../core/api/catalog.api';
import { Garment, GarmentApi, GarmentUpdate, Season, SEASONS } from '../../core/api/garment.api';
import { messageKeyOf } from '../../core/http/problem';

const MAX_COLORS = 3;
const MAX_STYLES = 5;

/**
 * Formulario para revisar un borrador o editar una prenda. Los datos sugeridos (colores detectados,
 * tipo propuesto por la IA) llegan ya rellenados; el usuario solo corrige lo que no cuadre.
 */
@Component({
  selector: 'app-garment-form',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, TranslocoPipe],
  template: `
    <form [formGroup]="form" (ngSubmit)="save()" novalidate>
      <div class="field">
        <label for="category">Tipo de prenda</label>
        <select id="category" class="input" formControlName="categoryCode" required>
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

      <div class="field">
        <label for="name">Nombre <span class="optional">(opcional)</span></label>
        <input id="name" class="input" formControlName="name" maxlength="80"
               placeholder="Ej.: Camisa azul del trabajo" autocomplete="off" />
      </div>

      <fieldset>
        <legend>Colores <span class="optional">(el primero es el principal, máx. {{ maxColors }})</span></legend>
        @if (selectedColors().length) {
          <ol class="chosen">
            @for (code of selectedColors(); track code; let i = $index) {
              <li>
                <span class="dot" [style.background]="hexOf(code)"></span>
                {{ 'catalog.color.' + code | transloco }}
                @if (i === 0) { <span class="badge">principal</span> }
              </li>
            }
          </ol>
        }
        <div class="palette">
          @for (c of colors(); track c.code) {
            <button type="button" class="color" [style.background]="c.hex"
                    [class.selected]="selectedColors().includes(c.code)"
                    [attr.aria-pressed]="selectedColors().includes(c.code)"
                    [attr.aria-label]="'catalog.color.' + c.code | transloco"
                    [title]="'catalog.color.' + c.code | transloco"
                    (click)="toggleColor(c.code)"></button>
          }
        </div>
      </fieldset>

      <div class="row">
        <div class="field">
          <label for="pattern">Estampado</label>
          <select id="pattern" class="input" formControlName="patternCode">
            @for (p of patterns(); track p.code) {
              <option [value]="p.code">{{ 'catalog.pattern.' + p.code | transloco }}</option>
            }
          </select>
        </div>
        <div class="field">
          <label for="material">Tejido</label>
          <select id="material" class="input" formControlName="materialCode">
            <option value="">No lo sé</option>
            @for (m of materials(); track m.code) {
              <option [value]="m.code">{{ 'catalog.material.' + m.code | transloco }}</option>
            }
          </select>
        </div>
      </div>

      <fieldset>
        <legend>Estilo <span class="optional">(máx. {{ maxStyles }})</span></legend>
        <div class="chips">
          @for (s of styles(); track s.code) {
            <button type="button" class="chip" [class.on]="selectedStyles().includes(s.code)"
                    [attr.aria-pressed]="selectedStyles().includes(s.code)"
                    (click)="toggleStyle(s.code)">{{ 'catalog.style.' + s.code | transloco }}</button>
          }
        </div>
      </fieldset>

      <fieldset>
        <legend>¿Cuándo te la pones?</legend>
        <div class="chips">
          @for (s of seasons; track s) {
            <button type="button" class="chip" [class.on]="selectedSeasons().includes(s)"
                    [attr.aria-pressed]="selectedSeasons().includes(s)"
                    (click)="toggleSeason(s)">{{ 'season.' + s | transloco }}</button>
          }
        </div>
      </fieldset>

      <div class="field">
        <label for="formality">Formalidad: <strong>{{ 'formality.' + form.controls.formality.value | transloco }}</strong></label>
        <input id="formality" type="range" min="1" max="5" step="1" formControlName="formality" />
      </div>

      <div class="field">
        <label for="warmth">Abrigo: <strong>{{ 'warmth.' + form.controls.warmth.value | transloco }}</strong></label>
        <input id="warmth" type="range" min="1" max="5" step="1" formControlName="warmth" />
      </div>

      <div class="field">
        <label for="notes">Notas <span class="optional">(opcional)</span></label>
        <textarea id="notes" class="input" formControlName="notes" maxlength="500"
                  placeholder="Talla, dónde la compraste, cómo lavarla…"></textarea>
      </div>

      @if (problem(); as key) {
        <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
      }

      <div class="actions">
        <button type="submit" class="btn btn-primary" [disabled]="saving()">
          {{ saving() ? 'Guardando…' : (garment().status === 'DRAFT' ? 'Guardar en mi armario' : 'Guardar cambios') }}
        </button>
        <button type="button" class="btn btn-ghost" (click)="cancelled.emit()" [disabled]="saving()">
          {{ garment().status === 'DRAFT' ? 'Descartar foto' : 'Cancelar' }}
        </button>
      </div>
    </form>
  `,
  styles: `
    form { display: grid; gap: 18px; }
    fieldset { margin: 0; padding: 0; border: 0; display: grid; gap: 8px; }
    legend { margin-bottom: 8px; padding: 0; font-size: 14px; font-weight: 600; color: var(--c-primary-dark); }
    .optional { font-weight: 400; color: var(--c-text-2); }
    .row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .chips { display: flex; flex-wrap: wrap; gap: 8px; }
    .chosen {
      display: flex; flex-wrap: wrap; gap: 6px 14px; margin: 0; padding: 0; list-style: none; font-size: 14px;
      li { display: flex; align-items: center; gap: 6px; }
    }
    .palette { display: grid; grid-template-columns: repeat(auto-fill, minmax(36px, 1fr)); gap: 8px; }
    .color {
      aspect-ratio: 1;
      min-height: 36px;
      border: 1px solid rgb(0 0 0 / 15%);
      border-radius: 50%;
      cursor: pointer;
      &.selected { outline: 3px solid var(--c-primary); outline-offset: 2px; }
    }
    .actions { display: flex; flex-wrap: wrap; gap: 10px; }
    .actions .btn-primary { flex: 1 1 200px; }
  `,
})
export class GarmentForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly catalog = inject(CatalogApi);
  private readonly api = inject(GarmentApi);
  private readonly destroyRef = inject(DestroyRef);

  readonly garment = input.required<Garment>();
  readonly saved = output<Garment>();
  readonly cancelled = output<void>();

  readonly maxColors = MAX_COLORS;
  readonly maxStyles = MAX_STYLES;
  readonly seasons = SEASONS;

  private readonly categories = toSignal(this.catalog.categories$, { initialValue: [] as CategoryDto[] });
  readonly colors = toSignal(this.catalog.colors$, { initialValue: [] });
  readonly styles = toSignal(this.catalog.styles$, { initialValue: [] });
  readonly patterns = toSignal(this.catalog.patterns$, { initialValue: [] });
  readonly materials = toSignal(this.catalog.materials$, { initialValue: [] });

  /** Categorías agrupadas por su grupo (Partes de arriba → Camiseta, Camisa...) para los <optgroup>. */
  readonly categoryGroups = computed(() => {
    const all = this.categories();
    return all
      .filter(c => c.parentCode === null)
      .map(parent => ({ parent, children: all.filter(c => c.parentCode === parent.code) }));
  });

  readonly selectedColors = signal<string[]>([]);
  readonly selectedStyles = signal<string[]>([]);
  readonly selectedSeasons = signal<Season[]>([]);
  readonly saving = signal(false);
  readonly problem = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    categoryCode: ['', Validators.required],
    name: ['', Validators.maxLength(80)],
    patternCode: ['SOLID'],
    materialCode: [''],
    formality: [3],
    warmth: [3],
    notes: ['', Validators.maxLength(500)],
  });

  ngOnInit(): void {
    const g = this.garment();
    this.form.setValue({
      categoryCode: g.categoryConfirmed ? g.categoryCode : '',
      name: g.name ?? '',
      patternCode: g.patternCode ?? 'SOLID',
      materialCode: g.materialCode ?? '',
      formality: g.formality,
      warmth: g.warmth,
      notes: g.notes ?? '',
    });
    this.selectedColors.set(g.colors.map(c => c.code));
    this.selectedStyles.set([...g.styles]);
    this.selectedSeasons.set([...g.seasons]);

    // Al elegir el tipo, si el usuario no ha tocado formalidad/abrigo se proponen los típicos de ese tipo
    this.form.controls.categoryCode.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(code => {
      const category = this.categories().find(c => c.code === code);
      if (!category) return;
      if (!this.form.controls.formality.dirty) this.form.controls.formality.setValue(category.defaultFormality);
      if (!this.form.controls.warmth.dirty) this.form.controls.warmth.setValue(category.defaultWarmth);
    });
  }

  hexOf(code: string): string {
    return this.colors().find(c => c.code === code)?.hex ?? 'var(--c-border)';
  }

  toggleColor(code: string): void {
    this.selectedColors.update(list => {
      if (list.includes(code)) return list.filter(c => c !== code);
      return list.length >= MAX_COLORS ? [...list.slice(0, MAX_COLORS - 1), code] : [...list, code];
    });
  }

  toggleStyle(code: string): void {
    this.selectedStyles.update(list =>
      list.includes(code) ? list.filter(s => s !== code) : list.length >= MAX_STYLES ? list : [...list, code],
    );
  }

  toggleSeason(season: Season): void {
    this.selectedSeasons.update(list => (list.includes(season) ? list.filter(s => s !== season) : [...list, season]));
  }

  async save(): Promise<void> {
    this.problem.set(null);
    if (this.form.controls.categoryCode.invalid) {
      this.form.markAllAsTouched();
      this.problem.set('garment.categoryRequired');
      return;
    }
    if (this.selectedColors().length === 0) {
      this.problem.set('form.colorRequired');
      return;
    }
    if (this.selectedSeasons().length === 0) {
      this.problem.set('form.seasonRequired');
      return;
    }
    const v = this.form.getRawValue();
    const changes: GarmentUpdate = {
      categoryCode: v.categoryCode,
      name: v.name,
      notes: v.notes,
      patternCode: v.patternCode,
      materialCode: v.materialCode,
      formality: Number(v.formality),
      warmth: Number(v.warmth),
      colorCodes: this.selectedColors(),
      styleCodes: this.selectedStyles(),
      seasons: this.selectedSeasons(),
      confirm: this.garment().status === 'DRAFT' ? true : undefined,
    };
    this.saving.set(true);
    try {
      this.saved.emit(await firstValueFrom(this.api.update(this.garment().id, changes)));
    } catch (e) {
      this.problem.set(messageKeyOf(e));
    } finally {
      this.saving.set(false);
    }
  }
}
