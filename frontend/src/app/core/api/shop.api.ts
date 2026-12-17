import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Garment } from './garment.api';

export type Verdict = 'RECOMMENDED' | 'CONSIDER' | 'NOT_RECOMMENDED';

export interface ShopOutfit { score: number; reasons: string[]; garments: Garment[]; }

export interface ShopScan {
  id: string;
  /** La prenda fotografiada (CANDIDATE hasta que se compra). */
  candidate: Garment | null;
  price: number | null;
  storeName: string | null;
  verdict: Verdict;
  /** Media de los 5 mejores outfits con la prenda (0-100). */
  compatibility: number;
  newOutfits: number;
  /** Hasta 3 ocasiones donde mejor encaja (solo las que van con su formalidad). */
  idealFor: string[];
  /** Ocasiones para las que hoy no tiene con qué vestirse y con la prenda sí. */
  newOccasions: string[];
  similar: Garment[];
  coversGap: string | null;
  pros: string[];
  cons: string[];
  outfits: ShopOutfit[];
  decision: 'UNDECIDED' | 'BOUGHT' | 'DISCARDED';
  createdAt: string;
  expiresAt: string;
}

export interface ScanRequest {
  photo: Blob;
  categoryCode: string;
  price?: number | null;
  storeName?: string;
  patternCode?: string;
}

@Injectable({ providedIn: 'root' })
export class ShopApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/shop-scans`;

  analyze(req: ScanRequest): Observable<ShopScan> {
    const form = new FormData();
    form.append('photo', req.photo, 'tienda.jpg');
    form.append('categoryCode', req.categoryCode);
    if (req.price !== null && req.price !== undefined) form.append('price', String(req.price));
    if (req.storeName) form.append('storeName', req.storeName);
    if (req.patternCode) form.append('patternCode', req.patternCode);
    return this.http.post<ShopScan>(this.url, form);
  }

  history(): Observable<ShopScan[]> {
    return this.http.get<ShopScan[]>(this.url);
  }

  purchase(id: string): Observable<ShopScan> {
    return this.http.post<ShopScan>(`${this.url}/${encodeURIComponent(id)}/purchase`, {});
  }

  discard(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${encodeURIComponent(id)}`);
  }
}
