import { Routes } from '@angular/router';
import { requireRole } from '../../core/auth/role.guard';

export const LOYALTY_ROUTES: Routes = [
  {
    path: 'points',
    title: 'Points | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/points').then((m) => m.Points),
  },
];

export const LOYALTY_ADMIN_ROUTES: Routes = [
  {
    path: 'promos',
    title: 'Promo codes | Back office',
    canActivate: [requireRole('ADMIN')],
    loadComponent: () => import('./admin/promo-admin').then((m) => m.PromoAdmin),
  },
];
