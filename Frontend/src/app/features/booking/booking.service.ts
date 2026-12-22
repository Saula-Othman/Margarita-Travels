import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Booking, BookingRequest } from './booking.models';

/** Microservice Booking. Gateway path: /booking/bookings. */
@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /booking/bookings/me. NOT IN THE CONTRACT YET: the page "My bookings" needs it. */
  mine(): Observable<Booking[]> {
    return respond(this.db.bookings.filter((b) => b.userId === this.auth.userId()).reverse());
  }

  /** GET /booking/bookings/{id} */
  get(id: number): Observable<Booking> {
    const booking = this.db.bookings.find((b) => b.id === id);
    return booking ? respond(booking) : fail(404, `Booking ${id} not found`);
  }

  /** POST /booking/bookings. The Booking service asks Cataloge to reserve the seats. */
  create(request: BookingRequest): Observable<Booking> {
    const offer = this.db.offers.find((o) => o.id === request.offerId);
    const seats = request.travelers.length;
    if (!offer) {
      return fail(404, `Offer ${request.offerId} not found`);
    }
    if (offer.availableSeats < seats) {
      return fail(
        409,
        `Only ${offer.availableSeats} seats left. Remove a traveler or choose another offer.`,
      );
    }
    offer.availableSeats -= seats;
    const booking: Booking = {
      id: this.db.nextId(this.db.bookings),
      userId: this.auth.userId(),
      offerId: offer.id,
      status: 'PENDING',
      totalPrice: offer.price * seats,
      travelers: request.travelers.map((t, i) => ({ id: Date.now() + i, ...t })),
    };
    this.db.bookings.push(booking);
    return respond(booking);
  }

  /** PATCH /booking/bookings/{id}/cancel. The seats go back to the offer. */
  cancel(id: number): Observable<Booking> {
    const booking = this.db.bookings.find((b) => b.id === id);
    if (!booking) {
      return fail(404, `Booking ${id} not found`);
    }
    if (booking.status === 'CANCELLED' || booking.status === 'COMPLETED') {
      return fail(409, 'This booking can no longer be cancelled.');
    }
    booking.status = 'CANCELLED';
    const offer = this.db.offers.find((o) => o.id === booking.offerId);
    if (offer) {
      offer.availableSeats += booking.travelers.length;
    }
    return respond(booking);
  }
}
