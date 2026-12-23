import { Routes } from '@angular/router';

/** Clients read and write reviews inside the page of an offer, with <app-review-list [offerId]="..." />. */
export const REVIEWS_ADMIN_ROUTES: Routes = [
  {
    path: 'reviews',
    title: 'Reviews | Back office',
    loadComponent: () => import('./admin/review-admin').then((m) => m.ReviewAdmin),
  },
];
