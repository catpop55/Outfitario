import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Garment, Season, Slot } from './garment.api';

export type OutfitStatus = 'SUGGESTED' | 'SAVED' | 'DISCARDED';
export type FeedbackType = 'LIKE' | 'DISLIKE' | 'SAVE' | 'WEAR' | 'SKIP';
export type FeedbackReason = 'COLORS' | 'STYLE' | 'FORMALITY' | 'WEATHER' | 'COMFORT' | 'NOT_MY_STYLE' | 'REPEATED' | 'OTHER';

export interface Outfit {
  id: string;
  name: string | null;
  status: OutfitStatus;
  source: 'GENERATED' | 'MANUAL' | 'SHOP_SCAN';
  occasionCode: string | null;
  season: Season | null;
  temperatureC: number | null;
  /** 0-100 */
  score: number;
  /** Cada criterio del motor entre 0 y 1 (color, taste, formality, style, pattern, weather, rotation). */
  breakdown: Record<string, number> | null;
  /** Claves i18n con parámetros, p. ej. «color.analogous:NAVY+LIGHT_BLUE». */
  reasons: string[];
  favorite: boolean;
  createdAt: string | null;
  garments: Garment[];
}

export interface GenerateResult {
  outfits: Outfit[];
  /** Huecos sin prendas suficientes para vestir (p. ej. FOOTWEAR). */
  missing: Slot[];
  /** Ninguna combinación llega a 60 puntos. */
  lowScores: boolean;
}

export interface GenerateOptions {
  occasionCode: string;
  temperatureC?: number | null;
  pinnedGarmentId?: string | null;
  count?: number;
}

@Injectable({ providedIn: 'root' })
export class OutfitApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/outfits`;

  generate(options: GenerateOptions): Observable<GenerateResult> {
    return this.http.post<GenerateResult>(`${this.url}/generate`, options);
  }

  list(status: OutfitStatus = 'SAVED'): Observable<Outfit[]> {
    return this.http.get<Outfit[]>(this.url, { params: new HttpParams().set('status', status) });
  }

  update(id: string, changes: { name?: string; favorite?: boolean }): Observable<Outfit> {
    return this.http.patch<Outfit>(`${this.url}/${encodeURIComponent(id)}`, changes);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${encodeURIComponent(id)}`);
  }

  feedback(id: string, type: FeedbackType, reason?: FeedbackReason): Observable<Outfit> {
    return this.http.post<Outfit>(`${this.url}/${encodeURIComponent(id)}/feedback`, { type, reason });
  }
}
