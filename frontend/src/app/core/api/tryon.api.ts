import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

/** Modelo ficticio (persona generada por IA) sobre el que se prueban las prendas. */
export interface TryOnModel {
  id: string;
  name: string;
  description: string;
}

export interface TryOnRequest {
  modelId: string;
  garmentIds: string[];
  /** Otra semilla = otra variante del mismo resultado. */
  seed: number;
}

export type TryOnJobStatus = 'QUEUED' | 'RUNNING' | 'DONE' | 'FAILED' | 'CANCELLED';

/** Una prueba en marcha o terminada (se genera en segundo plano en el servidor). */
export interface TryOnJob {
  id: string;
  status: TryOnJobStatus;
  /** Pruebas por delante en la cola (incluida la que se está generando). */
  queuePosition: number;
  /** Prenda que se está poniendo (1, 2, 3...) de `garments`. */
  garment: number;
  garments: number;
  /** Paso de la IA en la prenda actual (0 si no se sabe). */
  step: number;
  steps: number;
  elapsedSeconds: number;
  /** URL firmada y temporal (1 h) de la imagen, cuando está DONE. */
  resultUrl: string | null;
  /** Por qué ha fallado (FAILED). */
  messageKey: string | null;
}

/** Probador virtual (PROTOTIPO): viste un modelo con las fotos de tus prendas. */
@Injectable({ providedIn: 'root' })
export class TryOnApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tryon`;

  /** Máximo de prendas por prueba (el servidor hace una pasada por prenda). */
  static readonly MAX_GARMENTS = 3;

  models(): Observable<TryOnModel[]> {
    return this.http.get<TryOnModel[]>(`${this.url}/models`);
  }

  modelImageUrl(id: string): string {
    return `${this.url}/models/${encodeURIComponent(id)}/image`;
  }

  /** Pide una prueba: responde al momento con el trabajo; la imagen se genera en segundo plano. */
  start(request: TryOnRequest): Observable<TryOnJob> {
    return this.http.post<TryOnJob>(this.url, request);
  }

  job(id: string): Observable<TryOnJob> {
    return this.http.get<TryOnJob>(`${this.url}/jobs/${encodeURIComponent(id)}`);
  }

  cancel(id: string): Observable<TryOnJob> {
    return this.http.delete<TryOnJob>(`${this.url}/jobs/${encodeURIComponent(id)}`);
  }
}
