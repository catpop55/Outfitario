import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { catchError, map, of, startWith } from 'rxjs';
import { Garment, GarmentApi, Slot } from '../../core/api/garment.api';
import { compressImage } from '../../shared/camera/compress-image';

/** Pantalla "Mi armario": rejilla de prendas con filtro por hueco y alta con la cámara. */
@Component({
  selector: 'app-wardrobe-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="bar">
      <h1>Mi armario</h1>
      <span>{{ garments().length }} prendas</span>
    </header>

    <nav class="filters" aria-label="Filtrar por tipo de prenda">
      @for (f of filters; track f.slot) {
        <button type="button" [class.on]="slot() === f.slot" [attr.aria-pressed]="slot() === f.slot"
                (click)="slot.set(f.slot)">{{ f.label }}</button>
      }
    </nav>

    @if (loading()) {
      <p role="status">Cargando…</p>
    } @else if (visible().length === 0) {
      <p>Todavía no hay prendas aquí. ¡Hazle una foto a la primera!</p>
    } @else {
      <ul class="grid">
        @for (g of visible(); track g.id) {
          <li>
            <button type="button" class="tile" (click)="open(g)">
              <span class="swatch" [style.background]="g.colors[0]?.hex ?? '#ddd'" aria-hidden="true"></span>
              <span>{{ g.name ?? g.categoryCode }}</span>
            </button>
          </li>
        }
      </ul>
    }

    <label class="fab">
      <span class="visually-hidden">Añadir prenda con la cámara</span>
      <input type="file" accept="image/*" capture="environment" (change)="onPhoto($event)" hidden />
      +
    </label>
  `,
})
export class WardrobePage {
  private readonly api = inject(GarmentApi);
  private readonly router = inject(Router);

  readonly filters: { slot: Slot | null; label: string }[] = [
    { slot: null, label: 'Todo' },
    { slot: 'TOP', label: 'Arriba' },
    { slot: 'BOTTOM', label: 'Abajo' },
    { slot: 'FOOTWEAR', label: 'Calzado' },
    { slot: 'OUTERWEAR', label: 'Abrigo' },
  ];
  readonly slot = signal<Slot | null>(null);

  private readonly page = toSignal(
    this.api.list({ status: 'ACTIVE', size: 200 }).pipe(
      map(p => ({ loading: false, items: p.content })),
      startWith({ loading: true, items: [] as Garment[] }),
      catchError(() => of({ loading: false, items: [] as Garment[] })),
    ),
    { initialValue: { loading: true, items: [] as Garment[] } },
  );

  readonly loading = computed(() => this.page().loading);
  readonly garments = computed(() => this.page().items);
  readonly visible = computed(() => {
    const s = this.slot();
    return s ? this.garments().filter(g => g.slot === s) : this.garments();
  });

  open(g: Garment): void {
    void this.router.navigate(['/armario', g.id]);
  }

  async onPhoto(event: Event): Promise<void> {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    const jpeg = await compressImage(file);
    this.api.create(jpeg).subscribe(created => this.router.navigate(['/armario', created.id]));
  }
}
