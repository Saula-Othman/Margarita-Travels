import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { LoyaltyAccount, PromoCode, PromoRequest } from './loyalty.models';

/** Microservice Loyalty-Promotions. Gateway path: /loyalty-promotions. */
@Injectable({ providedIn: 'root' })
export class LoyaltyService {
  private readonly db = inject(DemoDb);

  /** GET /loyalty-promotions/loyalty/{userId} */
  account(userId: string): Observable<LoyaltyAccount> {
    return respond(this.db.loyalty.find((l) => l.userId === userId) ?? { userId, points: 0 });
  }

  /** GET /loyalty-promotions/promos. NOT IN THE CONTRACT YET: the admin page needs it (ADMIN). */
  promos(): Observable<PromoCode[]> {
    return respond([...this.db.promos].reverse());
  }

  /** POST /loyalty-promotions/promos (ADMIN) */
  createPromo(request: PromoRequest): Observable<PromoCode> {
    if (this.db.promos.some((p) => p.code === request.code)) {
      return fail(400, `The code ${request.code} already exists.`);
    }
    const promo = { ...request, active: true };
    this.db.promos.push(promo);
    return respond(promo);
  }

  /** POST /loyalty-promotions/promos/validate. 404 if unknown, 410 if expired. */
  validate(code: string): Observable<PromoCode> {
    const promo = this.db.promos.find((p) => p.code === code.trim().toUpperCase());
    if (!promo) {
      return fail(404, 'This code does not exist. Check the spelling.');
    }
    if (!promo.active || new Date(promo.expiresAt) < new Date()) {
      return fail(410, 'This code has expired.');
    }
    return respond(promo);
  }
}
