import { Routes } from '@angular/router';
import { requireRole } from '../../core/auth/role.guard';

export const BOOKING_ROUTES: Routes = [
  {
    path: 'bookings',
    title: 'My bookings | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/booking-list').then((m) => m.BookingList),
  },
  {
    path: 'bookings/new/:offerId',
    title: 'Book | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/booking-new').then((m) => m.BookingNew),
  },
];
