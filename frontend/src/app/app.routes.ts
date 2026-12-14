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
    path: 'auth/registro',
    loadComponent: () => import('./features/auth/register-page').then(m => m.RegisterPage),
  },
  {
    path: 'auth/verificar',
    loadComponent: () => import('./features/auth/verify-email-page').then(m => m.VerifyEmailPage),
  },
  {
    path: 'auth/olvide',
    loadComponent: () => import('./features/auth/forgot-password-page').then(m => m.ForgotPasswordPage),
  },
  {
    path: 'auth/restablecer',
    loadComponent: () => import('./features/auth/reset-password-page').then(m => m.ResetPasswordPage),
  },
  {
    path: 'legal/:doc',
    loadComponent: () => import('./features/legal/legal-page').then(m => m.LegalPage),
  },
  {
    // Pantallas privadas: comparten la barra de navegación inferior (Shell)
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./core/layout/shell').then(m => m.Shell),
    children: [
      { path: 'inicio', loadComponent: () => import('./features/home/home-page').then(m => m.HomePage) },
      { path: 'armario', loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage) },
      {
        path: 'armario/:id',
        loadComponent: () => import('./features/wardrobe/garment-detail-page').then(m => m.GarmentDetailPage),
      },
      { path: 'outfits', loadComponent: () => import('./features/outfits/outfits-page').then(m => m.OutfitsPage) },
      { path: 'tienda', loadComponent: () => import('./features/shop/shop-page').then(m => m.ShopPage) },
      { path: 'que-me-falta', loadComponent: () => import('./features/insights/gaps-page').then(m => m.GapsPage) },
      { path: 'probador', loadComponent: () => import('./features/tryon/tryon-page').then(m => m.TryOnPage) },
      { path: 'perfil', loadComponent: () => import('./features/profile/profile-page').then(m => m.ProfilePage) },
      {
        path: 'admin',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage),
      },
    ],
  },
  { path: '**', redirectTo: 'inicio' },
];
