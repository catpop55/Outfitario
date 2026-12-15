import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

interface Tab {
  path: string;
  label: string;
  icon: 'home' | 'wardrobe' | 'outfits' | 'tryon' | 'shop';
  /** false = pantalla aún no disponible (se muestra en gris). */
  ready: boolean;
}

/**
 * Barra de navegación inferior (patrón de app móvil): siempre visible en las pantallas privadas.
 * El perfil no tiene pestaña (para que quepan en un móvil): se abre desde el botón redondo de arriba en Inicio.
 */
@Component({
  selector: 'app-tab-bar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgTemplateOutlet, RouterLink, RouterLinkActive],
  template: `
    <nav class="tabbar" aria-label="Secciones">
      @for (t of tabs; track t.path) {
        @if (t.ready) {
          <a class="tab" [routerLink]="t.path" routerLinkActive="active" ariaCurrentWhenActive="page">
            <ng-container [ngTemplateOutlet]="icon" [ngTemplateOutletContext]="{ $implicit: t.icon }" />
            {{ t.label }}
          </a>
        } @else {
          <button type="button" class="tab" disabled title="Próximamente">
            <ng-container [ngTemplateOutlet]="icon" [ngTemplateOutletContext]="{ $implicit: t.icon }" />
            {{ t.label }}
          </button>
        }
      }
    </nav>

    <ng-template #icon let-name>
      <svg viewBox="0 0 24 24" aria-hidden="true">
        @switch (name) {
          @case ('home') { <path d="M3 10.5 12 3l9 7.5" /><path d="M5 9v11h5v-6h4v6h5V9" /> }
          @case ('wardrobe') { <path d="M10 5a2 2 0 1 1 2 2v1.5" /><path d="M12 8.5 3.4 14.6a1 1 0 0 0 .6 1.8h16a1 1 0 0 0 .6-1.8z" /> }
          @case ('outfits') { <path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z" /><path d="M19 16v4m-2-2h4" /> }
          @case ('tryon') { <rect x="6" y="3" width="12" height="18" rx="6" /><path d="M10 8.5c.6-.8 1.3-1.2 2-1.2" /> }
          @case ('shop') { <path d="M5 8h14l-1 13H6z" /><path d="M9 8V6a3 3 0 0 1 6 0v2" /> }
        }
      </svg>
    </ng-template>
  `,
})
export class TabBar {
  readonly tabs: Tab[] = [
    { path: '/inicio', label: 'Inicio', icon: 'home', ready: true },
    { path: '/armario', label: 'Armario', icon: 'wardrobe', ready: true },
    { path: '/outfits', label: 'Outfits', icon: 'outfits', ready: true },
    { path: '/probador', label: 'Probador', icon: 'tryon', ready: true },
    { path: '/tienda', label: 'Tienda', icon: 'shop', ready: true },
  ];
}
