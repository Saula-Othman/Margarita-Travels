import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { ToastService } from '../../shared/ui/toast';
import { AuthService, Role } from './auth.service';

/**
 * Protects a route: canActivate: [requireRole('AGENT', 'ADMIN')].
 * It only hides pages. The real protection is on the gateway and in each service.
 */
export function requireRole(...roles: Role[]): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const user = auth.user();
    if (!user) {
      return router.createUrlTree(['/sign-in'], { queryParams: { next: state.url } });
    }
    if (!roles.includes(user.role)) {
      inject(ToastService).error('Your account cannot open that page.');
      return router.parseUrl(auth.panel().path);
    }
    return true;
  };
}

/** For the sign-in page: someone already signed in goes to their panel. */
export const visitorOnly: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.user() ? inject(Router).parseUrl(auth.panel().path) : true;
};
