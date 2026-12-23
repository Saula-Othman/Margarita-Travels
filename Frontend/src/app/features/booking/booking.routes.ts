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
    path: 'bookings/:id',
    title: 'Booking | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/booking-details').then((m) => m.BookingDetails),
  },
  {
    path: 'bookings/new/:offerId',
    title: 'Book | Margarita',
    canActivate: [requireRole('CLIENT')],
    loadComponent: () => import('./pages/booking-new').then((m) => m.BookingNew),
  },
];

export const BOOKING_ADMIN_ROUTES: Routes = [
  {
    path: 'bookings',
    title: 'Bookings | Back office',
    loadComponent: () => import('./admin/booking-admin').then((m) => m.BookingAdmin),
  },
  {
    path: 'cancellation-policies',
    title: 'Cancellation policies | Back office',
    loadComponent: () => import('./admin/policy-admin').then((m) => m.PolicyAdmin),
  },
];
