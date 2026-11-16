import { HttpClient, HttpResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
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
    return this.http.post(`${this.url}/export`, null, { observe: 'response', responseType: 'blob' });
  }

  requestDeletion(password: string): Observable<Me> {
    return this.http.delete<Me>(this.url, { body: { password } });
  }

  cancelDeletion(): Observable<Me> {
    return this.http.post<Me>(`${this.url}/cancel-deletion`, null);
  }
}
