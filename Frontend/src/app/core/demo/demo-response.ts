import { Observable, delay, of, throwError } from 'rxjs';

/** Same shape as the JSON errors of the backend (see Documentation/API-Contracts.md). */
export interface ApiError {
  status: number;
  message: string;
}

/** Answers like HttpClient would: a copy of the data, a little later. */
export function respond<T>(value: T): Observable<T> {
  return of(structuredClone(value)).pipe(delay(120));
}

export function fail(status: number, message: string): Observable<never> {
  return throwError((): ApiError => ({ status, message }));
}
