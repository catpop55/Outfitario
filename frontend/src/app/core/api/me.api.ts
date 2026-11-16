import { HttpClient, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { catchError, from, Observable, switchMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';

export type FashionPreference = 'MENSWEAR' | 'WOMENSWEAR' | 'BOTH';
export type EditableConsent = 'AI_GARMENT_ANALYSIS' | 'PERSONALIZATION' | 'MARKETING_EMAIL';

export interface Me {
  id: string;
  email: string;
  displayName: string;
  birthDate: string;
  fashionPreference: FashionPreference;
  roles: string[];
  emailVerified: boolean;
  createdAt: string | null;
  status: 'ACTIVE' | 'PENDING_DELETION' | 'PENDING_VERIFICATION' | 'SUSPENDED';
  /** Solo si la cuenta está pendiente de baja: cuándo se borrará todo. */
  deletionScheduledAt: string | null;
  stats: { garments: number; favorites: number; drafts: number; timesWorn: number; savedOutfits: number };
  consents: Record<EditableConsent, boolean>;
}

/** Cuenta del usuario que ha iniciado sesión (GET/PATCH /me y sus subrecursos). */
@Injectable({ providedIn: 'root' })
export class MeApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/me`;

  get(): Observable<Me> {
    return this.http.get<Me>(this.url);
  }

  update(changes: { displayName?: string; fashionPreference?: FashionPreference }): Observable<Me> {
    return this.http.patch<Me>(this.url, changes);
  }

  setConsent(type: EditableConsent, granted: boolean): Observable<Me> {
    return this.http.put<Me>(`${this.url}/consents/${type}`, { granted });
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.url}/password`, { currentPassword, newPassword });
  }

  /** ZIP con todos los datos y fotos. Se pide con HttpClient (no con un enlace) porque necesita el token. */
  exportData(): Observable<HttpResponse<Blob>> {
    return this.http
      .post(`${this.url}/export`, null, { observe: 'response', responseType: 'blob' })
      .pipe(catchError((e: unknown) => from(blobErrorToJson(e)).pipe(switchMap(err => throwError(() => err)))));
  }

  requestDeletion(password: string): Observable<Me> {
    return this.http.delete<Me>(this.url, { body: { password } });
  }

  cancelDeletion(): Observable<Me> {
    return this.http.post<Me>(`${this.url}/cancel-deletion`, null);
  }
}

/**
 * Con responseType 'blob' el cuerpo de un error también llega como Blob, y messageKeyOf no podría leer su
 * "messageKey". Se convierte a JSON para que el usuario vea el mensaje real y no el genérico.
 */
export async function blobErrorToJson(error: unknown): Promise<unknown> {
  if (!(error instanceof HttpErrorResponse) || !(error.error instanceof Blob)) return error;
  try {
    const body: unknown = JSON.parse(await error.error.text());
    return new HttpErrorResponse({
      error: body,
      headers: error.headers,
      status: error.status,
      statusText: error.statusText,
      url: error.url ?? undefined,
    });
  } catch {
    return error;   // no era JSON: se queda como estaba (acabará en el mensaje genérico)
  }
}
