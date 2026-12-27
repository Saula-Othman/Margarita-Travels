import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, of, throwError } from 'rxjs';
import { API_URL, SampleNotice, isOff, toApiError, toParams } from '../../core/api/api';

/**
 * Calls to the microservice Cataloge, through the gateway.
 * When it is off, reading falls back to the sample data, so the site still works. Saving never does.
 */
@Injectable({ providedIn: 'root' })
export class CatalogeApi {
  private readonly http = inject(HttpClient);
  private readonly notice = inject(SampleNotice);

  list<T>(path: string, filters: object, sample: () => Observable<T[]>): Observable<T[]> {
    return this.http
      .get<T[]>(this.url(path), { params: toParams(filters) })
      .pipe(catchError((e: HttpErrorResponse) => (isOff(e) ? this.sample(sample) : of([]))));
  }

  get<T>(path: string, sample: () => Observable<T>): Observable<T> {
    return this.http
      .get<T>(this.url(path))
      .pipe(
        catchError((e: HttpErrorResponse) =>
          isOff(e) ? this.sample(sample) : throwError(() => toApiError(e)),
        ),
      );
  }

  save<T>(method: 'POST' | 'PUT' | 'DELETE', path: string, body?: object): Observable<T> {
    return this.http
      .request<T>(method, this.url(path), { body })
      .pipe(catchError((e: HttpErrorResponse) => throwError(() => toApiError(e))));
  }

  private url(path: string): string {
    return `${API_URL}/cataloge/${path}`;
  }

  private sample<T>(sample: () => Observable<T>): Observable<T> {
    this.notice.show();
    return sample();
  }
}
