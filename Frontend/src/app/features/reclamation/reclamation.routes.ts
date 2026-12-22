import { Routes } from '@angular/router';
import { requireRole } from '../../core/auth/role.guard';

/** The same two pages serve the client (their claims) and the agency (all claims). */
export const RECLAMATION_ROUTES: Routes = [
  {
    path: 'claims',
    title: 'Claims | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/ticket-list').then((m) => m.TicketList),
  },
  {
    path: 'claims/:id',
    title: 'Claim | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/ticket-details').then((m) => m.TicketDetails),
  },
];

export const RECLAMATION_ADMIN_ROUTES: Routes = [
  {
    path: 'claims',
    title: 'Claims | Back office',
    loadComponent: () => import('./pages/ticket-list').then((m) => m.TicketList),
  },
  {
    path: 'claims/:id',
    title: 'Claim | Back office',
    loadComponent: () => import('./pages/ticket-details').then((m) => m.TicketDetails),
  },
];
