import { inject, Pipe, PipeTransform } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';

/**
 * De dónde sale el texto de cada parámetro del motivo: un catálogo i18n (en minúscula dentro de la frase)
 * o un número que se formatea en español. Si hay varios parámetros, cada uno puede ser de un tipo.
 */
type ParamKind = string | 'number';
const PARAMS: Record<string, ParamKind[]> = {
  'color.neutralsWithAccent': ['catalog.color'],
  'color.echo': ['catalog.color'],
  'color.monochrome': ['catalog.color', 'catalog.color'],
  'color.analogous': ['catalog.color', 'catalog.color'],
  'color.complementary': ['catalog.color', 'catalog.color'],
  'color.triadic': ['catalog.color', 'catalog.color'],
  'color.clash': ['catalog.color', 'catalog.color'],
  'style.coherent': ['catalog.style'],
  'pairing.classic': ['catalog.category', 'catalog.category'],
  'formality.fitsOccasion': ['catalog.occasion'],
  'weather.season': ['season'],
  'pattern.statement': ['catalog.pattern'],
  'rotation.forgotten': ['catalog.category'],
  'shop.coversGap': ['catalog.category', 'catalog.color'],
  'shop.lowCostPerUse': ['number'],
  'shop.highCostPerUse': ['number'],
};

/**
 * Traduce un motivo del motor: «color.analogous:NAVY+LIGHT_BLUE» → «Colores vecinos: azul marino y celeste…».
 * Las traducciones se cargan al arrancar la app, así que el pipe puede ser puro y síncrono.
 */
@Pipe({ name: 'reason' })
export class ReasonPipe implements PipeTransform {
  private readonly transloco = inject(TranslocoService);

  transform(raw: string): string {
    const [key, param] = raw.split(':');
    const kinds = PARAMS[key] ?? [];
    const labels = (param ? param.split('+') : []).map((value, i) => {
      const kind = kinds[i];
      if (!kind) return value;
      if (kind === 'number') return Number(value).toLocaleString('es-ES', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      return this.transloco.translate(`${kind}.${value}`).toLowerCase();
    });
    return this.transloco.translate(`reason.${key}`, { a: labels[0], b: labels[1] });
  }
}
