import { HttpErrorResponse, HttpInterceptorFn, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { switchMap } from 'rxjs';
import { ToastService } from '../../shared/ui/toast';
import { AuthService } from '../auth/auth.service';
import { ApiError } from '../demo/demo-response';

/** The API gateway. Every microservice is behind it: `${API_URL}/cataloge/offers`. */
export const API_URL = 'http://localhost:8080';

/** Adds the Keycloak token to every call to the gateway. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(API_URL)) {
    return next(request);
  }
  return inject(AuthService)
    .accessToken()
    .pipe(
      switchMap((token) =>
        next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request),
      ),
    );
};

/** Filters to ?a=1&b=2, without the empty ones. */
export function toParams(filters: object): HttpParams {
  const used = Object.entries(filters).filter(
    ([, value]) => value != null && value !== '' && value !== false,
  );
  return new HttpParams({ fromObject: Object.fromEntries(used) });
}

/** True when the service did not answer: gateway off, service off, or not in Eureka yet. */
export function isOff(error: HttpErrorResponse): boolean {
  // our services always send a message; the 404 of the gateway for an unknown service has none
  return (
    error.status === 0 || error.status >= 500 || (error.status === 404 && !error.error?.message)
  );
}

/** The JSON error of the services, or a sentence when nothing answered. */
export function toApiError(error: HttpErrorResponse): ApiError {
  if (isOff(error)) {
    return { status: error.status, message: 'The server does not answer. Nothing was saved.' };
  }
  if (error.status === 401) {
    return { status: 401, message: 'Your session has ended. Sign in again.' };
  }
  return {
    status: error.status,
    message: error.error?.message ?? 'Your account does not allow this action.',
  };
}

/** Says once that the pages show sample data because the backend is off. */
@Injectable({ providedIn: 'root' })
export class SampleNotice {
  private readonly toast = inject(ToastService);
  private shown = false;

  show(): void {
    if (!this.shown) {
      this.shown = true;
      this.toast.error('The server is off. You are looking at sample data.');
    }
  }
}
