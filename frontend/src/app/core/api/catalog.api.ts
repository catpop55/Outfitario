import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { shareReplay } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Slot } from './garment.api';

export interface CategoryDto { code: string; parentCode: string | null; slot: Slot; defaultFormality: number; defaultWarmth: number; }
export interface ColorDto { code: string; hex: string; family: string; neutral: boolean; }
export interface CodeDto { code: string; }
export interface PatternDto { code: string; boldness: number; }
export interface MaterialDto { code: string; warmth: number; }
export interface OccasionDto { code: string; minFormality: number; maxFormality: number; icon: string | null; }

/**
 * Catálogos (datos maestros). Casi nunca cambian: se piden una vez por sesión y se comparten (shareReplay).
 * Los nombres visibles salen de i18n: catalog.<tipo>.<CODE>.
 */
@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/catalog`;

  readonly categories$ = this.http.get<CategoryDto[]>(`${this.url}/categories`).pipe(shareReplay(1));
  readonly colors$ = this.http.get<ColorDto[]>(`${this.url}/colors`).pipe(shareReplay(1));
  readonly styles$ = this.http.get<CodeDto[]>(`${this.url}/styles`).pipe(shareReplay(1));
  readonly patterns$ = this.http.get<PatternDto[]>(`${this.url}/patterns`).pipe(shareReplay(1));
  readonly materials$ = this.http.get<MaterialDto[]>(`${this.url}/materials`).pipe(shareReplay(1));
  readonly occasions$ = this.http.get<OccasionDto[]>(`${this.url}/occasions`).pipe(shareReplay(1));
}
