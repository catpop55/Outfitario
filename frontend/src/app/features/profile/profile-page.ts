import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { EditableConsent, FashionPreference, Me, MeApi } from '../../core/api/me.api';
import { AuthStore } from '../../core/auth/auth.store';
import { messageKeyOf } from '../../core/http/problem';

/** Perfil: datos de la cuenta, estadísticas, privacidad (consentimientos), contraseña y cierre de sesión. */
@Component({
  selector: 'app-profile-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe],
  host: { class: 'page' },
  template: `
    <div class="topbar">
      <a class="logo" routerLink="/inicio">Outfit<span>ario</span></a>
      <button type="button" class="btn btn-ghost" (click)="logout()">Cerrar sesión</button>
    </div>

    <main class="page-content">
      @if (me(); as m) {
        <header class="hello">
          <span class="avatar" aria-hidden="true">{{ initial() }}</span>
          <div>
            <h1>{{ m.displayName }}</h1>
            <p>{{ m.email }} @if (m.roles.includes('ROLE_ADMIN')) { <span class="badge">Admin</span> }</p>
          </div>
        </header>

        <ul class="stats">
          <li><strong>{{ m.stats.garments }}</strong> prendas</li>
          <li><strong>{{ m.stats.favorites }}</strong> favoritas</li>
          <li><strong>{{ m.stats.timesWorn }}</strong> usos anotados</li>
          <li><strong>{{ m.stats.savedOutfits }}</strong> outfits guardados</li>
        </ul>

        <h2 class="section-title">Tus datos</h2>
        <form class="card box" [formGroup]="profileForm" (ngSubmit)="saveProfile()">
          <div class="field">
            <label for="displayName">Nombre</label>
            <input id="displayName" class="input" formControlName="displayName" maxlength="60" />
          </div>
          <div class="field">
            <label for="fashion">Moda que quieres ver</label>
            <select id="fashion" class="input" formControlName="fashionPreference">
              <option value="WOMENSWEAR">De mujer</option>
              <option value="MENSWEAR">De hombre</option>
              <option value="BOTH">Las dos</option>
            </select>
          </div>
          <button type="submit" class="btn btn-primary" [disabled]="busy() || profileForm.pristine">Guardar</button>
        </form>

        <h2 class="section-title">Privacidad</h2>
        <div class="card box">
          @for (c of consentOptions; track c.type) {
            <label class="switch">
              <span>
                <strong>{{ c.title }}</strong>
                <small>{{ c.help }}</small>
              </span>
              <input type="checkbox" role="switch" [checked]="m.consents[c.type]"
                     (change)="setConsent(c.type, $any($event.target).checked)" [disabled]="busy()" />
            </label>
          }
          <p class="hint">
            Más información en la <a routerLink="/legal/privacidad">política de privacidad</a>
            y el <a routerLink="/legal/aviso-ia">aviso sobre IA</a>.
          </p>
        </div>

        <h2 class="section-title">Seguridad</h2>
        <form class="card box" [formGroup]="passwordForm" (ngSubmit)="changePassword()">
          <div class="field">
            <label for="current">Contraseña actual</label>
            <input id="current" class="input" type="password" formControlName="currentPassword" autocomplete="current-password" />
          </div>
          <div class="field">
            <label for="new">Contraseña nueva</label>
            <input id="new" class="input" type="password" formControlName="newPassword" autocomplete="new-password"
                   maxlength="128" aria-describedby="new-hint" />
            <p id="new-hint" class="hint">Mínimo 12 caracteres. Se cerrarán tus sesiones en otros dispositivos.</p>
          </div>
          <button type="submit" class="btn btn-ghost" [disabled]="busy() || passwordForm.invalid">Cambiar contraseña</button>
        </form>

        @if (problem(); as key) {
          <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
        }

        <nav class="legal" aria-label="Textos legales">
          <a routerLink="/legal/terminos">Términos</a> · <a routerLink="/legal/privacidad">Privacidad</a> ·
          <a routerLink="/legal/cookies">Cookies</a> · <a routerLink="/legal/aviso-ia">Aviso de IA</a>
        </nav>
      } @else if (problem(); as key) {
        <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
      } @else {
        <div class="loading" role="status"><div class="spinner spinner-dark"></div>Cargando…</div>
      }
    </main>

    @if (toast(); as message) {
      <div class="toast" role="status">{{ message }}</div>
    }
  `,
  styles: `
    .hello { display: flex; align-items: center; gap: 14px; }
    .hello h1 { font-size: 24px; }
    .hello p { display: flex; align-items: center; gap: 8px; margin: 2px 0 0; color: var(--c-text-2); word-break: break-all; }
    .avatar {
      display: grid; place-items: center; flex: none; width: 56px; height: 56px; border-radius: 50%;
      background: var(--c-primary); color: #fff; font-size: 24px; font-weight: 700;
    }
    .stats {
      display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px; margin: 20px 0 0; padding: 0; list-style: none;
      li { padding: 12px; border: 1px solid var(--c-border); border-radius: var(--radius-m); background: var(--c-surface);
           font-size: 13px; color: var(--c-text-2); }
      strong { display: block; font-size: 22px; color: var(--c-primary-dark); }
    }
    @media (min-width: 600px) { .stats { grid-template-columns: repeat(4, 1fr); } }
    .box { display: grid; gap: 16px; padding: 16px; }
    .box .btn { justify-self: start; }
    .switch {
      display: flex; align-items: center; justify-content: space-between; gap: 16px; cursor: pointer;
      span { display: grid; gap: 2px; font-size: 14px; }
      small { color: var(--c-text-2); }
      input { flex: none; width: 44px; height: 26px; accent-color: var(--c-primary); }
    }
    .alert { margin-top: 16px; }
    .legal { margin-top: 28px; font-size: 14px; color: var(--c-text-2); }
    .loading { padding: 48px 0; text-align: center; color: var(--c-text-2); }
  `,
})
export class ProfilePage implements OnInit {
  private readonly api = inject(MeApi);
  private readonly auth = inject(AuthStore);
  private readonly fb = inject(FormBuilder);

  readonly consentOptions: { type: EditableConsent; title: string; help: string }[] = [
    { type: 'PERSONALIZATION', title: 'Aprender de mis valoraciones', help: 'Las recomendaciones se adaptan a lo que te gusta.' },
    { type: 'AI_GARMENT_ANALYSIS', title: 'Analizar mis prendas con IA', help: 'Rellena solo el tipo, tejido y estilo de cada foto.' },
    { type: 'MARKETING_EMAIL', title: 'Emails con novedades', help: 'Como mucho uno al mes. Nunca compartimos tu email.' },
  ];

  readonly me = signal<Me | null>(null);
  readonly busy = signal(false);
  readonly problem = signal<string | null>(null);
  readonly toast = signal<string | null>(null);
  readonly initial = computed(() => (this.me()?.displayName.trim()[0] ?? '?').toUpperCase());
  private toastTimer?: ReturnType<typeof setTimeout>;

  readonly profileForm = this.fb.nonNullable.group({
    displayName: ['', [Validators.required, Validators.maxLength(60)]],
    fashionPreference: ['BOTH' as FashionPreference],
  });
  readonly passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(128)]],
  });

  ngOnInit(): void {
    this.api.get().subscribe({
      next: me => this.setMe(me),
      error: e => this.problem.set(messageKeyOf(e)),
    });
  }

  async saveProfile(): Promise<void> {
    await this.run(async () => {
      this.setMe(await firstValueFrom(this.api.update(this.profileForm.getRawValue())));
      this.showToast('Datos guardados');
    });
  }

  async setConsent(type: EditableConsent, granted: boolean): Promise<void> {
    await this.run(async () => {
      this.setMe(await firstValueFrom(this.api.setConsent(type, granted)));
      this.showToast(granted ? 'Permiso activado' : 'Permiso retirado');
    });
  }

  /** Al cambiar la contraseña se cierran todas las sesiones; se vuelve a entrar con la nueva para seguir aquí. */
  async changePassword(): Promise<void> {
    const { currentPassword, newPassword } = this.passwordForm.getRawValue();
    await this.run(async () => {
      await firstValueFrom(this.api.changePassword(currentPassword, newPassword));
      await this.auth.login(this.me()!.email, newPassword);
      this.passwordForm.reset();
      this.showToast('Contraseña cambiada. Hemos cerrado tus otras sesiones.');
    });
  }

  logout(): void {
    void this.auth.logout();
  }

  private setMe(me: Me): void {
    this.me.set(me);
    this.profileForm.reset({ displayName: me.displayName, fashionPreference: me.fashionPreference });
  }

  private async run(action: () => Promise<void>): Promise<void> {
    this.busy.set(true);
    this.problem.set(null);
    try {
      await action();
    } catch (e) {
      this.problem.set(messageKeyOf(e));
      // Si el servidor rechazó el cambio de un interruptor, se vuelve a pintar su estado real
      const current = this.me();
      if (current) this.me.set({ ...current });
    } finally {
      this.busy.set(false);
    }
  }

  private showToast(message: string): void {
    clearTimeout(this.toastTimer);
    this.toast.set(message);
    this.toastTimer = setTimeout(() => this.toast.set(null), 3500);
  }
}
