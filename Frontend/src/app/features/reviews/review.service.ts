import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Review, ReviewRequest } from './review.models';

/** Microservice Reviews. Gateway path: /reviews. */
@Injectable({ providedIn: 'root' })
export class ReviewService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /reviews/offers/{offerId}/reviews (public) */
  forOffer(offerId: number): Observable<Review[]> {
    return respond(this.db.reviews.filter((r) => r.offerId === offerId).reverse());
  }

  /** GET /reviews/reviews. NOT IN THE CONTRACT YET: the moderation page needs it (AGENT, ADMIN). */
  list(): Observable<Review[]> {
    return respond([...this.db.reviews].reverse());
  }

  /** POST /reviews/reviews. 403 without a completed booking for this offer. */
  create(request: ReviewRequest): Observable<Review> {
    const userId = this.auth.userId();
    const traveled = this.db.bookings.some(
      (b) => b.userId === userId && b.offerId === request.offerId && b.status === 'COMPLETED',
    );
    if (!traveled) {
      return fail(403, 'You can review this offer after your trip.');
    }
    const review = { id: this.db.nextId(this.db.reviews), userId, ...request };
    this.db.reviews.push(review);
    return respond(review);
  }

  /** DELETE /reviews/reviews/{id} */
  delete(id: number): Observable<void> {
    this.db.reviews.splice(
      this.db.reviews.findIndex((r) => r.id === id),
      1,
    );
    return respond(undefined);
  }
}
