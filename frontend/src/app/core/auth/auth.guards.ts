import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthStore } from './auth.store';

/** Protege las rutas privadas. Si no hay token en memoria, intenta recuperarlo con el refresh token. */
export const authGuard: CanActivateFn = async () => {
  const auth = inject(AuthStore);
  const router = inject(Router);
  if (auth.isLoggedIn() || (await auth.refresh())) {
    return true;
  }
  return router.parseUrl('/auth/login');
};

/** Solo oculta la zona de administración en la interfaz: el backend vuelve a comprobar ROLE_ADMIN. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthStore);
  return auth.isAdmin() || inject(Router).parseUrl('/inicio');
};
