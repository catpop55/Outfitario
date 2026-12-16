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

/** Una prenda de un outfit de ejemplo: o es del armario (garment) o es el básico que falta (essentialCode). */
export interface GapPiece { garment: Garment | null; essentialCode: string | null; }
/** Outfit posible si tuviera el básico (no se guarda: es solo para enseñarlo). */
export interface GapOutfit { score: number; reasons: string[]; pieces: GapPiece[]; }

/** Un básico, con lo justo para enseñarlo (foto, nombre y color). */
export type EssentialRef = Pick<Gap, 'code' | 'categoryCode' | 'slot' | 'colorCode' | 'colorHex'>;

/** missingBasic: si no está cubierta, un básico que bastaría para cubrirla (null si haría falta más de uno). */
export interface OccasionCoverage { code: string; covered: boolean; bestScore: number | null; missingBasic: EssentialRef | null; }

@Injectable({ providedIn: 'root' })
export class InsightsApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/insights`;

  gaps(): Observable<Gap[]> {
    return this.http.get<Gap[]>(`${this.url}/gaps`);
  }

  /** Hasta 5 outfits con el básico combinado con lo que ya tiene. */
  outfits(code: string): Observable<GapOutfit[]> {
    return this.http.get<GapOutfit[]>(`${this.url}/gaps/${encodeURIComponent(code)}/outfits`);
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
