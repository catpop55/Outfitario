import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './core/auth/auth.guards';

/** Cada pantalla se carga bajo demanda (loadComponent): la primera carga de la PWA es más ligera. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },
  {
    path: 'auth/login',
    loadComponent: () => import('./features/auth/login-page').then(m => m.LoginPage),
  },
  {
    path: '',
    canActivate: [authGuard],
    children: [
      { path: 'inicio', loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage) },
      { path: 'armario', loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage) },
      {
        path: 'admin',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage),
      },
    ],
  },
  { path: '**', redirectTo: 'inicio' },
];
