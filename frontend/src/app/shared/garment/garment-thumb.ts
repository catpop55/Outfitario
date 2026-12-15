import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { Garment, swatchOf } from '../../core/api/garment.api';

/**
 * Siluetas de prenda (viewBox 0 0 100 100, relleno evenodd: los huecos dejan ver el fondo y dibujan detalles como la
 * tapeta de una camisa o la suela de una zapatilla). Hechas a mano para Outfitario: sin imágenes de terceros.
 */
const SHAPES = {
  tshirt: 'M35 12 L20 18 L6 34 L18 45 L26 37 L26 90 L74 90 L74 37 L82 45 L94 34 L80 18 L65 12 Q50 24 35 12 Z',
  longsleeve: 'M35 12 L20 18 L12 42 L8 80 L18 82 L26 48 L26 90 L74 90 L74 48 L82 82 L92 80 L88 42 L80 18 L65 12 Q50 24 35 12 Z',
  tank: 'M34 8 L41 8 Q50 32 59 8 L66 8 L67 30 Q75 38 75 50 L75 92 L25 92 L25 50 Q25 38 33 30 Z',
  polo: 'M35 12 L20 18 L6 34 L18 45 L26 37 L26 90 L74 90 L74 37 L82 45 L94 34 L80 18 L65 12 L57 12 L50 22 L43 12 Z'
    + ' M49 22 L51 22 L51 40 L49 40 Z',
  shirt: 'M35 12 L20 18 L12 42 L8 80 L18 82 L26 48 L26 90 L74 90 L74 48 L82 82 L92 80 L88 42 L80 18 L65 12 L57 12 L50 24 L43 12 Z'
    + ' M49.2 26 L50.8 26 L50.8 88 L49.2 88 Z',
  sweater: 'M36 12 L20 18 L12 42 L8 78 L18 80 L26 50 L26 84 L24 90 L76 90 L74 84 L74 50 L82 80 L92 78 L88 42 L80 18 L64 12 Q50 20 36 12 Z'
    + ' M27 84 L73 84 L73 85.5 L27 85.5 Z',
  hoodie: 'M36 16 Q36 2 50 2 Q64 2 64 16 L80 20 L88 42 L92 78 L82 80 L74 50 L74 84 L76 90 L24 90 L26 84 L26 50 L18 80 L8 78 L12 42 L20 20 Z'
    + ' M42 18 Q42 8 50 8 Q58 8 58 18 Q50 24 42 18 Z M38 56 L62 56 L64 72 L36 72 Z',
  cardigan: 'M36 12 L20 18 L12 42 L8 78 L18 80 L26 50 L26 90 L74 90 L74 50 L82 80 L92 78 L88 42 L80 18 L64 12 L50 46 Z'
    + ' M49.2 48 L50.8 48 L50.8 90 L49.2 90 Z',
  vest: 'M34 10 L42 10 L50 40 L58 10 L66 10 Q70 26 76 32 L76 90 L24 90 L24 32 Q30 26 34 10 Z M49.2 42 L50.8 42 L50.8 90 L49.2 90 Z',
  jacket: 'M36 10 L20 16 L12 42 L8 82 L18 84 L26 52 L26 92 L74 92 L74 52 L82 84 L92 82 L88 42 L80 16 L64 10 L50 44 Z'
    + ' M36 10 L44 36 L40 40 Z M64 10 L56 36 L60 40 Z M49.2 46 L50.8 46 L50.8 92 L49.2 92 Z',
  coat: 'M38 4 L20 10 L12 40 L8 80 L18 82 L26 50 L24 97 L76 97 L74 50 L82 82 L92 80 L88 40 L80 10 L62 4 L50 40 Z'
    + ' M49.2 42 L50.8 42 L50.8 97 L49.2 97 Z',
  puffer: 'M36 10 L20 16 L10 42 L8 80 L20 82 L26 52 L26 90 L74 90 L74 52 L80 82 L92 80 L90 42 L80 16 L64 10 Q50 18 36 10 Z'
    + ' M26 36 L74 36 L74 38 L26 38 Z M26 54 L74 54 L74 56 L26 56 Z M26 72 L74 72 L74 74 L26 74 Z M49.2 18 L50.8 18 L50.8 90 L49.2 90 Z',
  trousers: 'M28 6 L72 6 L77 95 L57 95 L50 32 L43 95 L23 95 Z M28 12 L72 12 L72 13.5 L28 13.5 Z',
  jeans: 'M28 6 L72 6 L77 95 L57 95 L50 32 L43 95 L23 95 Z M28 12 L72 12 L72 13.5 L28 13.5 Z'
    + ' M32 16 Q38 24 44 16 L44 17.5 Q38 26 32 17.5 Z M56 16 Q62 24 68 16 L68 17.5 Q62 26 56 17.5 Z',
  joggers: 'M28 6 L72 6 L75 86 L73 94 L57 94 L56 86 L50 34 L44 86 L43 94 L27 94 L25 86 Z M28 13 L72 13 L72 14.5 L28 14.5 Z'
    + ' M26 86 L44 86 L44 87.5 L26 87.5 Z M56 86 L74 86 L74 87.5 L56 87.5 Z',
  leggings: 'M32 6 L68 6 L68 60 L64 95 L54 95 L50 36 L46 95 L36 95 L32 60 Z',
  shorts: 'M25 16 L75 16 L81 66 L56 68 L50 40 L44 68 L19 66 Z M25 22 L75 22 L75 23.5 L25 23.5 Z',
  skirtMini: 'M33 22 L67 22 L82 72 L18 72 Z M33 28 L67 28 L67 29.5 L33 29.5 Z',
  skirt: 'M34 10 L66 10 L84 90 L16 90 Z M34 16 L66 16 L66 17.5 L34 17.5 Z',
  dress: 'M37 4 L43 4 Q50 16 57 4 L63 4 L65 30 L60 40 L84 95 L16 95 L40 40 L35 30 Z',
  gown: 'M38 2 L43 2 Q50 14 57 2 L62 2 L63 26 L58 36 Q62 70 90 98 L10 98 Q38 70 42 36 L37 26 Z',
  jumpsuit: 'M36 4 L42 4 Q50 16 58 4 L64 4 L66 40 L72 95 L54 95 L50 56 L46 95 L28 95 L34 40 Z M34 40 L66 40 L66 41.5 L34 41.5 Z',
  sneaker: 'M6 70 L8 50 Q12 44 20 46 L32 50 Q42 32 54 36 L60 42 Q82 50 92 58 Q96 62 94 74 L8 76 Z'
    + ' M8 68 L94 66 L94 68.5 L8 70.5 Z M40 44 L46 52 L44.5 53 L38.5 45 Z M46 40 L52 48 L50.5 49 L44.5 41 Z',
  shoe: 'M6 72 Q4 52 20 50 Q34 56 46 50 Q78 50 92 62 Q96 68 94 76 L8 78 Z M8 70 L94 68 L94 70.5 L8 72.5 Z',
  flat: 'M8 66 Q6 52 22 52 Q30 60 42 60 Q54 60 60 54 Q84 56 92 64 Q96 70 92 74 L12 74 Z',
  sandal: 'M6 70 Q6 62 18 62 L82 62 Q94 62 94 70 Q94 76 82 76 L18 76 Q6 76 6 70 Z M30 62 Q50 34 70 62 L63 62 Q50 44 37 62 Z',
  heel: 'M8 46 Q12 40 20 44 Q40 62 68 64 Q86 64 92 70 Q94 76 88 76 L58 76 Q44 74 30 66 L26 92 L20 92 L20 62 Q12 56 8 46 Z',
  ankleBoot: 'M26 22 L52 22 L54 56 Q78 60 88 70 Q92 74 90 82 L24 82 Z M24 78 L90 76 L90 78 L24 80 Z',
  tallBoot: 'M30 4 L56 4 L54 60 Q78 64 88 74 Q90 78 88 84 L28 84 Z M28 80 L88 78 L88 80 L28 82 Z',
  handbag: 'M18 40 L82 40 L88 88 L12 88 Z M34 40 Q34 14 50 14 Q66 14 66 40 L61 40 Q61 20 50 20 Q39 20 39 40 Z',
  tote: 'M16 36 L84 36 L80 92 L20 92 Z M30 36 Q30 8 40 8 Q46 8 46 36 L42 36 Q42 13 40 13 Q34 13 34 36 Z'
    + ' M54 36 Q54 8 60 8 Q70 8 70 36 L66 36 Q66 13 60 13 Q58 13 58 36 Z',
  crossbody: 'M22 50 L78 50 L78 86 L22 86 Z M22 62 L50 70 L78 62 L78 64.5 L50 72.5 L22 64.5 Z M21 50 L50 6 L79 50 L76 50 L50 11 L24 50 Z',
  backpack: 'M24 26 Q24 14 36 14 L64 14 Q76 14 76 26 L78 92 L22 92 Z M42 14 Q42 4 50 4 Q58 4 58 14 L54 14 Q54 8 50 8 Q46 8 46 14 Z'
    + ' M32 58 L68 58 L68 82 L32 82 Z',
  clutch: 'M10 36 L90 36 L90 72 L10 72 Z M10 36 L50 58 L90 36 L90 38.5 L50 60.5 L10 38.5 Z',
  cap: 'M18 64 Q16 28 50 26 Q82 26 82 58 L97 64 Q98 70 92 70 L18 70 Z M49 26 L51 26 L51 60 L49 60 Z',
  beanie: 'M20 74 Q20 26 50 26 Q80 26 80 74 Z M50 10 A8 8 0 1 1 50 26 A8 8 0 1 1 50 10 Z M20 64 L80 64 L80 66 L20 66 Z',
  hat: 'M4 66 Q4 58 30 58 L32 34 Q34 26 50 26 Q66 26 68 34 L70 58 Q96 58 96 66 Q96 74 50 74 Q4 74 4 66 Z M31 50 L69 50 L69 54 L31 54 Z',
  belt: 'M4 42 L96 42 L96 58 L4 58 Z M62 38 L80 38 L80 62 L62 62 Z M66 42 L76 42 L76 58 L66 58 Z',
  scarf: 'M20 10 L80 10 L80 30 L62 30 L66 92 L50 92 L46 30 L20 30 Z M50 86 L66 86 L66 87.5 L50 87.5 Z',
  tie: 'M42 6 L58 6 L56 18 L44 18 Z M44 20 L56 20 L64 78 L50 94 L36 78 Z',
  sunglasses: 'M4 40 L96 40 L94 46 L88 46 Q86 68 70 68 Q56 68 54 50 L46 50 Q44 68 30 68 Q14 68 12 46 L6 46 Z',
  watch: 'M38 4 L62 4 L62 32 L38 32 Z M38 68 L62 68 L62 96 L38 96 Z M50 28 A22 22 0 1 1 50 72 A22 22 0 1 1 50 28 Z'
    + ' M50 34 A16 16 0 1 0 50 66 A16 16 0 1 0 50 34 Z M49 38 L51 38 L51 51 L49 51 Z',
  jewelry: 'M18 10 Q50 66 82 10 L78 10 Q50 58 22 10 Z M50 56 L60 68 L50 86 L40 68 Z',
  generic: 'M50 14 Q56 14 56 20 Q56 24 52 26 L52 30 L92 70 Q94 76 88 76 L12 76 Q6 76 8 70 L48 30 L48 25 Q53 24 53 20 Q53 17 50 17 Q47 17 47 20 L44 20 Q44 14 50 14 Z',
} as const;

type Shape = keyof typeof SHAPES;

const BY_CATEGORY: Record<string, Shape> = {
  TOPS: 'tshirt', TSHIRT: 'tshirt', SPORTS_TOP: 'tshirt', CROP_TOP: 'tank', TANK_TOP: 'tank',
  LONGSLEEVE_TSHIRT: 'longsleeve', POLO: 'polo', SHIRT: 'shirt', BLOUSE: 'shirt', OVERSHIRT: 'shirt',
  MIDLAYERS: 'sweater', SWEATER: 'sweater', SWEATSHIRT: 'sweater', HOODIE: 'hoodie', CARDIGAN: 'cardigan', VEST: 'vest',
  BOTTOMS: 'trousers', JEANS: 'jeans', CHINOS: 'trousers', TAILORED_TROUSERS: 'trousers', CARGO_PANTS: 'trousers',
  JOGGERS: 'joggers', LEGGINGS: 'leggings', SHORTS: 'shorts', SKIRT_MINI: 'skirtMini', SKIRT_MIDI: 'skirt',
  ONE_PIECES: 'dress', CASUAL_DRESS: 'dress', COCKTAIL_DRESS: 'dress', EVENING_GOWN: 'gown', JUMPSUIT: 'jumpsuit',
  OUTERWEAR: 'jacket', BLAZER: 'jacket', SUIT_JACKET: 'jacket', DENIM_JACKET: 'jacket', LEATHER_JACKET: 'jacket',
  BOMBER_JACKET: 'puffer', PUFFER_JACKET: 'puffer', TRENCH_COAT: 'coat', WOOL_COAT: 'coat', PARKA: 'coat', RAINCOAT: 'coat',
  FOOTWEAR: 'sneaker', SNEAKERS: 'sneaker', RUNNING_SHOES: 'sneaker', LOAFERS: 'shoe', OXFORD_SHOES: 'shoe',
  BALLET_FLATS: 'flat', SANDALS: 'sandal', HIGH_HEELS: 'heel', CHELSEA_BOOTS: 'ankleBoot', ANKLE_BOOTS: 'ankleBoot',
  TALL_BOOTS: 'tallBoot',
  BAGS: 'handbag', HANDBAG: 'handbag', TOTE_BAG: 'tote', CROSSBODY_BAG: 'crossbody', BACKPACK: 'backpack', CLUTCH: 'clutch',
  HEADWEAR: 'cap', CAP: 'cap', BEANIE: 'beanie', HAT: 'hat',
  ACCESSORIES: 'generic', BELT: 'belt', SCARF: 'scarf', TIE: 'tie', SUNGLASSES: 'sunglasses', WATCH: 'watch', JEWELRY: 'jewelry',
};

const BY_SLOT: Record<string, Shape> = {
  TOP: 'tshirt', MIDLAYER: 'sweater', BOTTOM: 'trousers', ONE_PIECE: 'dress', OUTERWEAR: 'jacket',
  FOOTWEAR: 'sneaker', BAG: 'handbag', HEADWEAR: 'cap', ACCESSORY: 'generic',
};

/** La silueta como máscara CSS (se calcula una vez por forma). */
const MASKS = new Map<Shape, string>();
function maskOf(shape: Shape): string {
  let mask = MASKS.get(shape);
  if (!mask) {
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><path fill-rule="evenodd" d="${SHAPES[shape]}"/></svg>`;
    mask = `url("data:image/svg+xml,${encodeURIComponent(svg)}")`;
    MASKS.set(shape, mask);
  }
  return mask;
}

export function shapeOf(g: Pick<Garment, 'categoryCode' | 'slot'>): Shape {
  return BY_CATEGORY[g.categoryCode] ?? BY_SLOT[g.slot] ?? 'generic';
}

/**
 * Miniatura de una prenda: su foto si la tiene; si no, la silueta de su tipo (camiseta, vaqueros, zapatillas…)
 * pintada con sus colores, para que no salga solo un cuadrado de color.
 */
@Component({
  selector: 'app-garment-thumb',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'garment-thumb' },
  template: `
    @if (garment().thumbnailUrl; as url) {
      <img [src]="url" alt="" loading="lazy" />
    } @else {
      <span class="outline"><span class="shape" [style.background]="fill()" [style.mask-image]="mask()"
                                  [style.-webkit-mask-image]="mask()"></span></span>
    }
  `,
  styles: `
    :host {
      display: block; aspect-ratio: 1; overflow: hidden;
      border: 1px solid var(--c-border); border-radius: var(--radius-s); background: #f3f2f5;
    }
    img { display: block; width: 100%; height: 100%; object-fit: cover; }
    /* El contorno se nota también en prendas blancas o muy claras sobre el fondo gris */
    .outline { display: block; width: 100%; height: 100%; padding: 12%; filter: drop-shadow(0 0 0.6px rgb(0 0 0 / 55%)); }
    .shape {
      display: block; width: 100%; height: 100%;
      mask-size: contain; mask-repeat: no-repeat; mask-position: center;
      -webkit-mask-size: contain; -webkit-mask-repeat: no-repeat; -webkit-mask-position: center;
    }
  `,
})
export class GarmentThumb {
  readonly garment = input.required<Pick<Garment, 'categoryCode' | 'slot' | 'colors' | 'thumbnailUrl'>>();

  readonly mask = computed(() => maskOf(shapeOf(this.garment())));
  /** Sin colores conocidos se pinta en un gris medio (el de la paleta de bordes es casi invisible). */
  readonly fill = computed(() => this.garment().colors.length ? swatchOf(this.garment()) : '#9a96a3');
}
