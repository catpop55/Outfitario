import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';

interface TokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface RegisterData {
  email: string;
  password: string;
  displayName: string;
  birthDate: string;
  fashionPreference: 'MENSWEAR' | 'WOMENSWEAR' | 'BOTH';
  acceptTerms: boolean;
  acceptPrivacy: boolean;
  consentAiAnalysis: boolean;
  consentPersonalization: boolean;
}

/**
 * Estado de la sesión con signals.
 * El access token vive SOLO en memoria (nunca en localStorage, para que un XSS no pueda robarlo);
 * al recargar la página se renueva con la cookie HttpOnly del refresh token.
 */
@Injectable({ providedIn: 'root' })
export class AuthStore {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly token = signal<string | null>(null);
  private readonly roles = signal<string[]>([]);

  readonly accessToken = this.token.asReadonly();
  readonly isLoggedIn = computed(() => this.token() !== null);
  readonly isAdmin = computed(() => this.roles().includes('ROLE_ADMIN'));

  async login(email: string, password: string): Promise<void> {
    const res = await firstValueFrom(
      this.http.post<TokenResponse>(`${environment.apiUrl}/auth/login`, { email, password }, { withCredentials: true }),
    );
    this.setToken(res.accessToken);
  }

  /** Crea la cuenta. Devuelve true si hay que confirmar el email antes de poder entrar. */
  async register(data: RegisterData): Promise<boolean> {
    const res = await firstValueFrom(
      this.http.post<{ verificationRequired: boolean }>(`${environment.apiUrl}/auth/register`, data),
    );
    return res.verificationRequired;
  }

  async verifyEmail(token: string): Promise<void> {
    await firstValueFrom(this.http.post<void>(`${environment.apiUrl}/auth/verify-email`, { token }));
  }

  /** Envía el enlace para restablecer la contraseña (el servidor responde igual exista o no la cuenta). */
  async forgotPassword(email: string): Promise<void> {
    await firstValueFrom(this.http.post<void>(`${environment.apiUrl}/auth/forgot-password`, { email }));
  }

  async resetPassword(token: string, newPassword: string): Promise<void> {
    await firstValueFrom(this.http.post<void>(`${environment.apiUrl}/auth/reset-password`, { token, newPassword }));
  }

  /** Pide un nuevo access token usando la cookie del refresh token. Devuelve false si la sesión caducó. */
  async refresh(): Promise<boolean> {
    try {
      const res = await firstValueFrom(
        this.http.post<TokenResponse>(`${environment.apiUrl}/auth/refresh`, {}, { withCredentials: true }),
      );
      this.setToken(res.accessToken);
      return true;
    } catch {
      this.clear();
      return false;
    }
  }

  /** Cierra la sesión y vuelve al login (queryParams permite enseñar allí un aviso, p. ej. tras pedir la baja). */
  async logout(queryParams?: Record<string, string>): Promise<void> {
    try {
      await firstValueFrom(this.http.post(`${environment.apiUrl}/auth/logout`, {}, { withCredentials: true }));
    } finally {
      this.clear();
      await this.router.navigate(['/auth/login'], { queryParams });
    }
  }

  private setToken(jwt: string): void {
    this.token.set(jwt);
    // Solo se leen los roles para pintar la interfaz; la autorización real la hace siempre el backend.
    const payload = JSON.parse(atob(jwt.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    this.roles.set(Array.isArray(payload.roles) ? payload.roles : []);
  }

  private clear(): void {
    this.token.set(null);
    this.roles.set([]);
    sessionStorage.removeItem('outfitario.tryon');   // la prueba del probador en marcha (TryOnJobs) es de esta sesión
  }
}
