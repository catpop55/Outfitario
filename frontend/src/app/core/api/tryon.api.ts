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
  /** Las fotos de las prendas están hechas en plano (sobre la cama o el suelo). */
  flatLay: boolean;
  /** Otra semilla = otra variante del mismo resultado. */
  seed: number;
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

  /** Imagen PNG del resultado. Puede tardar (de segundos a un minuto por prenda). */
  tryOn(request: TryOnRequest): Observable<Blob> {
    return this.http.post(this.url, request, { responseType: 'blob' });
  }
}
