import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, of, throwError } from 'rxjs';
import { API_URL, SampleNotice, isOff, toApiError } from '../../core/api/api';
import { DemoDb } from '../../core/demo/demo-db';
import { respond } from '../../core/demo/demo-response';
import { LoyaltyAccount, PromoCode, PromoRequest } from './loyalty.models';

/**
 * Microservice Loyalty-Promotions, through the gateway: `${API_URL}/loyalty-promotions/...`.
 * When the service is off, reading falls back to the sample data, so the site still works.
 * Saving and checking a code never do.
 */
@Injectable({ providedIn: 'root' })
export class LoyaltyService {
  private readonly http = inject(HttpClient);
  private readonly db = inject(DemoDb);
  private readonly notice = inject(SampleNotice);
  private readonly base = `${API_URL}/loyalty-promotions`;

  /**
   * GET /loyalty-promotions/loyalty/me: the points of the signed-in user (0 before the first payment).
   * The user comes from the token, so nobody can read the points of someone else.
   */
  account(userId: string): Observable<LoyaltyAccount> {
    return this.http.get<LoyaltyAccount>(`${this.base}/loyalty/me`).pipe(
      catchError((e: HttpErrorResponse) => {
        if (isOff(e)) {
          this.notice.show();
          return respond(this.db.loyalty.find((l) => l.userId === userId) ?? { userId, points: 0 });
        }
        return throwError(() => toApiError(e));
      }),
    );
  }

  /** GET /loyalty-promotions/promos (ADMIN): all the codes, the newest first. */
  promos(): Observable<PromoCode[]> {
    return this.http.get<PromoCode[]>(`${this.base}/promos`).pipe(
      catchError((e: HttpErrorResponse) => {
        if (isOff(e)) {
          this.notice.show();
          return respond([...this.db.promos].reverse());
        }
        return of([]);
      }),
    );
  }

  /** POST /loyalty-promotions/promos (ADMIN). 409 if the code already exists. */
  createPromo(request: PromoRequest): Observable<PromoCode> {
    return this.http
      .post<PromoCode>(`${this.base}/promos`, request)
      .pipe(catchError((e: HttpErrorResponse) => throwError(() => toApiError(e))));
  }

  /** POST /loyalty-promotions/promos/validate. 404 if unknown, 410 if expired or switched off. */
  validate(code: string): Observable<PromoCode> {
    return this.http.post<PromoCode>(`${this.base}/promos/validate`, { code: code.trim() }).pipe(
      catchError((e: HttpErrorResponse) => {
        if (e.status === 404 && e.error?.message) {
          return throwError(() => ({
            status: 404,
            message: 'This code does not exist. Check the spelling.',
          }));
        }
        if (e.status === 410) {
          return throwError(() => ({ status: 410, message: 'This code has expired.' }));
        }
        return throwError(() => toApiError(e));
      }),
    );
  }
}
