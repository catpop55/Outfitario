import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Garment, Slot } from './garment.api';

/** Prenda básica que falta en el armario y cuántos outfits nuevos permitiría. */
export interface Gap {
  code: string;
  categoryCode: string;
  slot: Slot;
  colorCode: string | null;
  colorHex: string | null;
  patternCode: string | null;
  styleCode: string | null;
  /** 1 imprescindible … 5 opcional */
  priority: number;
  newOutfits: number;
  /** Ocasiones para las que hoy no puedes vestirte y con este básico sí. */
  coversOccasions: string[];
  priorityScore: number;
}

export interface OccasionCoverage { code: string; covered: boolean; bestScore: number | null; }

@Injectable({ providedIn: 'root' })
export class InsightsApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/insights`;

  gaps(): Observable<Gap[]> {
    return this.http.get<Gap[]>(`${this.url}/gaps`);
  }

  dismiss(code: string): Observable<void> {
    return this.http.post<void>(`${this.url}/gaps/${encodeURIComponent(code)}/dismiss`, {});
  }

  occasions(): Observable<OccasionCoverage[]> {
    return this.http.get<OccasionCoverage[]>(`${this.url}/occasions`);
  }

  underused(): Observable<Garment[]> {
    return this.http.get<Garment[]>(`${this.url}/underused`);
  }
}
