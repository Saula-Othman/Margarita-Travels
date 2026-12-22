import { Routes } from '@angular/router';

export const CATALOGE_ROUTES: Routes = [
  {
    path: 'offers',
    title: 'Offers | Margarita',
    loadComponent: () => import('./pages/offer-list').then((m) => m.OfferList),
  },
  {
    path: 'offers/:id',
    title: 'Offer | Margarita',
    loadComponent: () => import('./pages/offer-details').then((m) => m.OfferDetails),
  },
  {
    path: 'transport',
    title: 'Transport | Margarita',
    loadComponent: () =>
      import('./pages/transportation-search').then((m) => m.TransportationSearch),
  },
];

export const CATALOGE_ADMIN_ROUTES: Routes = [
  {
    path: 'offers',
    title: 'Offers | Back office',
    loadComponent: () => import('./admin/offer-admin').then((m) => m.OfferAdmin),
  },
  {
    path: 'destinations',
    title: 'Destinations | Back office',
    loadComponent: () => import('./admin/destination-admin').then((m) => m.DestinationAdmin),
  },
  {
    path: 'transport',
    title: 'Transport | Back office',
    loadComponent: () => import('./admin/transportation-admin').then((m) => m.TransportationAdmin),
  },
];
