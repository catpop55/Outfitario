import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

// Tipos que reflejan los DTO del backend (GarmentDtos.java)
export type Slot = 'TOP' | 'MIDLAYER' | 'BOTTOM' | 'ONE_PIECE' | 'OUTERWEAR' | 'FOOTWEAR' | 'BAG' | 'HEADWEAR' | 'ACCESSORY';
export type GarmentStatus = 'DRAFT' | 'ACTIVE' | 'IN_LAUNDRY' | 'ARCHIVED' | 'CANDIDATE';
export type Season = 'SPRING' | 'SUMMER' | 'AUTUMN' | 'WINTER';
export const SEASONS: Season[] = ['SPRING', 'SUMMER', 'AUTUMN', 'WINTER'];

/** hex = color del catálogo · detectedHex = tono exacto medido en la foto (null si se eligió a mano). */
export interface ColorDto { code: string; hex: string; detectedHex: string | null; percentage: number; primary: boolean; }

export interface Garment {
  id: string;
  name: string | null;
  notes: string | null;
  categoryCode: string;
  /** false mientras el borrador solo tiene un grupo genérico («Parte de arriba») y no un tipo concreto. */
  categoryConfirmed: boolean;
  slot: Slot;
  status: GarmentStatus;
  source: 'PHOTO' | 'MANUAL' | 'SHOP_SCAN';
  formality: number;
  warmth: number;
  favorite: boolean;
  timesWorn: number;
  lastWornOn: string | null;
  patternCode: string | null;
  materialCode: string | null;
  colors: ColorDto[];
  styles: string[];
  seasons: Season[];
  /** URLs firmadas y temporales (1 h): se pueden poner directamente en un <img>. */
  imageUrl: string | null;
  /** La prenda sin fondo (PNG transparente), si se ha podido recortar. La miniatura también va sin fondo. */
  cutoutUrl: string | null;
  thumbnailUrl: string | null;
  aiSuggested: boolean;
  createdAt: string | null;
}

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }

/** PATCH parcial: solo se envía lo que cambia. En patternCode y materialCode, '' borra el valor. */
export interface GarmentUpdate {
  name?: string;
  notes?: string;
  categoryCode?: string;
  patternCode?: string;
  materialCode?: string;
  colorCodes?: string[];
  styleCodes?: string[];
  formality?: number;
  warmth?: number;
  favorite?: boolean;
  seasons?: Season[];
  status?: 'ACTIVE' | 'IN_LAUNDRY' | 'ARCHIVED';
  confirm?: boolean;
}

@Injectable({ providedIn: 'root' })
export class GarmentApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/garments`;

  list(filter: { status?: GarmentStatus[]; category?: string; page?: number; size?: number } = {}): Observable<Page<Garment>> {
    let params = new HttpParams();
    if (filter.status?.length) params = params.set('status', filter.status.join(','));
    if (filter.category) params = params.set('category', filter.category);
    if (filter.page !== undefined) params = params.set('page', filter.page);
    if (filter.size !== undefined) params = params.set('size', filter.size);
    return this.http.get<Page<Garment>>(this.url, { params });
  }

  get(id: string): Observable<Garment> {
    return this.http.get<Garment>(`${this.url}/${encodeURIComponent(id)}`);
  }

  update(id: string, changes: GarmentUpdate): Observable<Garment> {
    return this.http.patch<Garment>(`${this.url}/${encodeURIComponent(id)}`, changes);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${encodeURIComponent(id)}`);
  }

  /** «Me la he puesto» (hoy si no se indica la fecha, en formato AAAA-MM-DD). */
  markWorn(id: string, date?: string): Observable<Garment> {
    return this.http.post<Garment>(`${this.url}/${encodeURIComponent(id)}/worn`, date ? { date } : {});
  }

  /** Quita el fondo a la foto (o lo vuelve a intentar). 503 si el servicio de imágenes no responde. */
  removeBackground(id: string): Observable<Garment> {
    return this.http.post<Garment>(`${this.url}/${encodeURIComponent(id)}/cutout`, {});
  }

  /** Vuelve a la foto original, con su fondo. */
  restoreOriginalPhoto(id: string): Observable<Garment> {
    return this.http.delete<Garment>(`${this.url}/${encodeURIComponent(id)}/cutout`);
  }

  /** Alta con foto: multipart/form-data (el navegador pone la cabecera Content-Type con el boundary). */
  create(photo: Blob): Observable<Garment> {
    const form = new FormData();
    form.append('photo', photo, 'prenda.jpg');
    return this.http.post<Garment>(this.url, form);
  }
}

/** Color con el que pintar una prenda sin foto: el tono medido si lo hay, si no el del catálogo. */
export function swatchOf(g: Pick<Garment, 'colors'>): string {
  const colors = g.colors.slice(0, 3);
  if (colors.length === 0) return 'var(--c-border)';
  if (colors.length === 1) return colors[0].detectedHex ?? colors[0].hex;
  const total = colors.reduce((sum, c) => sum + (c.percentage || 0), 0);
  let start = 0;
  const stops = colors.map(c => {
    const share = total > 0 ? ((c.percentage || 0) / total) * 100 : 100 / colors.length;
    const stop = `${c.detectedHex ?? c.hex} ${start}% ${start + share}%`;
    start += share;
    return stop;
  });
  return `linear-gradient(135deg, ${stops.join(', ')})`;
}
