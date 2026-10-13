import { HttpClient } from '@angular/common/http';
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
}
