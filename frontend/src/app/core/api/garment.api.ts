import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

// Tipos que reflejan los DTO del backend (GarmentDtos.java)
export type Slot = 'TOP' | 'MIDLAYER' | 'BOTTOM' | 'ONE_PIECE' | 'OUTERWEAR' | 'FOOTWEAR' | 'BAG' | 'HEADWEAR' | 'ACCESSORY';
export type GarmentStatus = 'DRAFT' | 'ACTIVE' | 'IN_LAUNDRY' | 'ARCHIVED' | 'CANDIDATE';
export type Season = 'SPRING' | 'SUMMER' | 'AUTUMN' | 'WINTER';

export interface ColorDto { code: string; hex: string; percentage: number; primary: boolean; }

export interface Garment {
  id: string;
  name: string | null;
  categoryCode: string;
  slot: Slot;
  status: GarmentStatus;
  formality: number;
  warmth: number;
  favorite: boolean;
  timesWorn: number;
  colors: ColorDto[];
  styles: string[];
  seasons: Season[];
}

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }

export interface GarmentUpdate {
  name?: string; notes?: string; formality?: number; warmth?: number;
  favorite?: boolean; seasons?: Season[]; confirm?: boolean;
}

@Injectable({ providedIn: 'root' })
export class GarmentApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/garments`;

  list(filter: { status?: GarmentStatus; category?: string; page?: number; size?: number } = {}): Observable<Page<Garment>> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filter)) {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    }
    return this.http.get<Page<Garment>>(this.url, { params });
  }

  get(id: string): Observable<Garment> {
    return this.http.get<Garment>(`${this.url}/${id}`);
  }

  update(id: string, changes: GarmentUpdate): Observable<Garment> {
    return this.http.patch<Garment>(`${this.url}/${id}`, changes);
  }

  /** Alta con foto: multipart/form-data (el navegador pone la cabecera Content-Type con el boundary). */
  create(photo: Blob): Observable<Garment> {
    const form = new FormData();
    form.append('photo', photo, 'prenda.jpg');
    return this.http.post<Garment>(this.url, form);
  }
}
