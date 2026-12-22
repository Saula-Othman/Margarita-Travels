import { Routes } from '@angular/router';
import { requireRole } from '../../core/auth/role.guard';

export const PAYMENT_ROUTES: Routes = [
  {
    path: 'checkout/:bookingId',
    title: 'Payment | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/checkout').then((m) => m.Checkout),
  },
  {
    path: 'invoices/:id',
    title: 'Invoice | Margarita',
    canActivate: [requireRole('CLIENT', 'AGENT', 'ADMIN')],
    loadComponent: () => import('./pages/invoice-page').then((m) => m.InvoicePage),
  },
];

export const PAYMENT_ADMIN_ROUTES: Routes = [
  {
    path: 'payments',
    title: 'Payments | Back office',
    loadComponent: () => import('./admin/payment-admin').then((m) => m.PaymentAdmin),
  },
];
