import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { messageKeyOf } from '../../core/http/problem';

/** Fecha de hoy menos `years` años, en formato AAAA-MM-DD (para el atributo max del calendario). */
function yearsAgo(years: number): string {
  const d = new Date();
  d.setFullYear(d.getFullYear() - years);
  return d.toISOString().slice(0, 10);
}

/** RN-01: solo mayores de 18 años. El backend lo vuelve a comprobar; aquí solo se avisa antes de enviar. */
function adult(control: AbstractControl<string>): ValidationErrors | null {
  return control.value && control.value > yearsAgo(18) ? { underage: true } : null;
}

@Component({
  selector: 'app-register-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe],
  template: `
    <main class="auth-page">
      <div class="auth-brand">
        <a class="logo" routerLink="/auth/login">Outfit<span>ario</span></a>
      </div>

      @if (checkEmail()) {
        <section class="card auth-panel" aria-labelledby="done-title">
          <h1 id="done-title">Revisa tu email</h1>
          <p>Te hemos enviado un enlace para activar tu cuenta. Caduca en 48 horas.</p>
          <a class="btn btn-primary btn-block" routerLink="/auth/login">Ir a iniciar sesión</a>
        </section>
      } @else {
        <section class="card auth-panel" aria-labelledby="register-title">
          <h1 id="register-title">Crear una cuenta</h1>
          <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
            <div class="field">
              <label for="displayName">¿Cómo te llamamos?</label>
              <input id="displayName" class="input" formControlName="displayName" autocomplete="given-name" maxlength="60" />
            </div>

            <div class="field">
              <label for="email">Email</label>
              <input id="email" class="input" type="email" formControlName="email" autocomplete="email"
                     inputmode="email" placeholder="tu@email.com" />
              @if (form.controls.email.touched && form.controls.email.invalid) {
                <p class="field-error">Escribe un email válido.</p>
              }
            </div>

            <div class="field">
              <label for="password">Contraseña</label>
              <div class="password">
                <input id="password" class="input" [type]="showPassword() ? 'text' : 'password'"
                       formControlName="password" autocomplete="new-password" maxlength="128"
                       aria-describedby="password-hint" />
                <button type="button" class="toggle" (click)="showPassword.set(!showPassword())"
                        [attr.aria-pressed]="showPassword()">{{ showPassword() ? 'Ocultar' : 'Ver' }}</button>
              </div>
              <p id="password-hint" class="hint">
                Mínimo 12 caracteres. Mejor una frase fácil de recordar, como «me gusta el café con leche».
              </p>
            </div>

            <div class="field">
              <label for="birthDate">Fecha de nacimiento</label>
              <input id="birthDate" class="input" type="date" formControlName="birthDate" [max]="maxBirthDate" />
              @if (form.controls.birthDate.hasError('underage')) {
                <p class="field-error">Outfitario es solo para mayores de 18 años.</p>
              } @else {
                <p class="hint">Solo la usamos para comprobar que eres mayor de edad.</p>
              }
            </div>

            <fieldset class="field">
              <legend>¿Qué moda quieres ver?</legend>
              <div class="options">
                @for (o of fashionOptions; track o.value) {
                  <label class="option" [class.on]="form.controls.fashionPreference.value === o.value">
                    <input type="radio" formControlName="fashionPreference" [value]="o.value" />
                    {{ o.label }}
                  </label>
                }
              </div>
            </fieldset>

            <div class="consents">
              <label class="check">
                <input type="checkbox" formControlName="acceptTerms" />
                <span>Acepto los <a routerLink="/legal/terminos" target="_blank">términos de uso</a>.</span>
              </label>
              <label class="check">
                <input type="checkbox" formControlName="acceptPrivacy" />
                <span>He leído la <a routerLink="/legal/privacidad" target="_blank">política de privacidad</a>.</span>
              </label>
              <p class="hint">Opcional (puedes cambiarlo cuando quieras en tu perfil):</p>
              <label class="check">
                <input type="checkbox" formControlName="consentPersonalization" />
                <span>Aprender de mis valoraciones para mejorar las recomendaciones.
                  <small>Guardamos qué combinaciones te gustan y cuáles no.</small></span>
              </label>
              <label class="check">
                <input type="checkbox" formControlName="consentAiAnalysis" />
                <span>Analizar las fotos de mis prendas con IA para rellenar sus datos solo.
                  <small>Solo la foto de la prenda; <a routerLink="/legal/aviso-ia" target="_blank">más información</a>.</small></span>
              </label>
            </div>

            @if (error(); as key) {
              <p class="alert alert-error" role="alert">{{ key | transloco }}</p>
            }

            <button type="submit" class="btn btn-primary btn-block" [disabled]="sending()">
              {{ sending() ? 'Creando tu cuenta…' : 'Crear cuenta' }}
            </button>
          </form>
        </section>
        <p>¿Ya tienes cuenta? <a routerLink="/auth/login"><strong>Inicia sesión</strong></a></p>
      }
    </main>
  `,
  styles: `
    fieldset { margin: 0; padding: 0; border: 0; }
    legend { margin-bottom: 6px; padding: 0; font-size: 14px; font-weight: 600; color: var(--c-primary-dark); }
    .password { position: relative; }
    .password .input { padding-right: 84px; }
    .toggle {
      position: absolute; top: 50%; right: 6px; transform: translateY(-50%);
      min-height: 36px; padding: 0 12px; border: 0; border-radius: var(--radius-s);
      background: var(--c-bg); color: var(--c-primary); font-size: 13px; font-weight: 600; cursor: pointer;
    }
    .options { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
    .option {
      display: grid; place-items: center; min-height: var(--tap); padding: 6px;
      border: 1.5px solid var(--c-border-strong); border-radius: var(--radius-m);
      font-size: 14px; text-align: center; cursor: pointer;
      input { position: absolute; opacity: 0; pointer-events: none; }
      &.on { border-color: var(--c-primary); background: #f4eff9; color: var(--c-primary); font-weight: 600; }
      &:has(input:focus-visible) { outline: 3px solid var(--c-primary); outline-offset: 2px; }
    }
    .consents { display: grid; gap: 12px; }
  `,
})
export class RegisterPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);

  readonly maxBirthDate = yearsAgo(18);
  readonly fashionOptions = [
    { value: 'WOMENSWEAR', label: 'De mujer' },
    { value: 'MENSWEAR', label: 'De hombre' },
    { value: 'BOTH', label: 'Las dos' },
  ] as const;

  readonly sending = signal(false);
  readonly error = signal<string | null>(null);
  readonly showPassword = signal(false);
  readonly checkEmail = signal(false);

  readonly form = this.fb.nonNullable.group({
    displayName: ['', [Validators.required, Validators.maxLength(60)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(128)]],
    birthDate: ['', [Validators.required, adult]],
    fashionPreference: ['BOTH' as 'MENSWEAR' | 'WOMENSWEAR' | 'BOTH'],
    acceptTerms: [false, Validators.requiredTrue],
    acceptPrivacy: [false, Validators.requiredTrue],
    consentPersonalization: [false],
    consentAiAnalysis: [false],
  });

  async submit(): Promise<void> {
    this.error.set(null);
    const c = this.form.controls;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set(
        c.displayName.invalid ? 'register.nameRequired'
          : c.email.invalid ? 'register.emailInvalid'
          : c.password.invalid ? 'auth.weakPassword'
          : c.birthDate.hasError('underage') ? 'auth.underage'
          : c.birthDate.invalid ? 'register.birthDateRequired'
          : 'register.acceptRequired',
      );
      return;
    }
    this.sending.set(true);
    try {
      const data = this.form.getRawValue();
      const mustVerify = await this.auth.register(data);
      if (mustVerify) {
        this.checkEmail.set(true);
      } else {
        await this.auth.login(data.email, data.password);
        await this.router.navigateByUrl('/inicio');
      }
    } catch (e) {
      this.error.set(messageKeyOf(e));
    } finally {
      this.sending.set(false);
    }
  }
}
