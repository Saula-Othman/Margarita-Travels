import { Routes } from '@angular/router';
import { requireRole } from './core/auth/role.guard';
import { BOOKING_ADMIN_ROUTES, BOOKING_ROUTES } from './features/booking/booking.routes';
import { CATALOGE_ADMIN_ROUTES, CATALOGE_ROUTES } from './features/cataloge/cataloge.routes';
import { LOYALTY_ADMIN_ROUTES, LOYALTY_ROUTES } from './features/loyalty/loyalty.routes';
import { PAYMENT_ADMIN_ROUTES, PAYMENT_ROUTES } from './features/payment/payment.routes';
import {
  RECLAMATION_ADMIN_ROUTES,
  RECLAMATION_ROUTES,
} from './features/reclamation/reclamation.routes';
import { REVIEWS_ADMIN_ROUTES } from './features/reviews/reviews.routes';
import { USER_ADMIN_ROUTES, USER_ROUTES } from './features/user/user.routes';

/** Each module keeps its own routes file. To add a page, edit the file of your module, not this one. */
export const routes: Routes = [
  {
    path: 'admin',
    canActivate: [requireRole('AGENT', 'ADMIN')],
    loadComponent: () => import('./layouts/admin-layout').then((m) => m.AdminLayout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Dashboard | Margarita',
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      ...CATALOGE_ADMIN_ROUTES,
      ...BOOKING_ADMIN_ROUTES,
      ...PAYMENT_ADMIN_ROUTES,
      ...REVIEWS_ADMIN_ROUTES,
      ...RECLAMATION_ADMIN_ROUTES,
      ...LOYALTY_ADMIN_ROUTES,
      ...USER_ADMIN_ROUTES,
    ],
  },
  {
    path: '',
    loadComponent: () => import('./layouts/client-layout').then((m) => m.ClientLayout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Margarita Agency',
        loadComponent: () => import('./features/home/home').then((m) => m.Home),
      },
      ...CATALOGE_ROUTES,
      ...BOOKING_ROUTES,
      ...PAYMENT_ROUTES,
      ...RECLAMATION_ROUTES,
      ...LOYALTY_ROUTES,
      ...USER_ROUTES,
      {
        path: 'ui-kit',
        title: 'UI kit | Margarita',
        loadComponent: () => import('./features/ui-kit/ui-kit').then((m) => m.UiKit),
      },
      {
        path: '**',
        title: 'Page not found | Margarita',
        loadComponent: () => import('./features/home/not-found').then((m) => m.NotFound),
      },
    ],
  },
];
