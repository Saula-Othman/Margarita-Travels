import { Routes } from '@angular/router';
import { requireRole, visitorOnly } from '../../core/auth/role.guard';

export const USER_ROUTES: Routes = [
  {
    path: 'sign-in',
    title: 'Sign in | Margarita',
    canActivate: [visitorOnly],
    loadComponent: () => import('./pages/sign-in').then((m) => m.SignIn),
  },
  {
    path: 'profile',
    title: 'My profile | Margarita',
    canActivate: [requireRole('CLIENT', 'AGENT', 'ADMIN')],
    loadComponent: () => import('./pages/profile').then((m) => m.Profile),
  },
];

export const USER_ADMIN_ROUTES: Routes = [
  {
    path: 'users',
    title: 'Users | Back office',
    canActivate: [requireRole('ADMIN')],
    loadComponent: () => import('./admin/user-admin').then((m) => m.UserAdmin),
  },
];
