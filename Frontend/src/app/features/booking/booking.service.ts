import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Booking, BookingRequest, CancellationPolicy, PolicyRequest } from './booking.models';
import { canComplete, refundAmount, today } from './refund';

export const POLICY_IN_USE =
  'Clients have booked with this policy, so it cannot change. Add a new one instead.';

/** Microservice Booking. Gateway path: /booking/bookings. */
@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /booking/bookings/me. NOT IN THE CONTRACT YET: the page "My bookings" needs it. */
  mine(): Observable<Booking[]> {
    return respond(this.db.bookings.filter((b) => b.userId === this.auth.userId()).reverse());
  }

  /** GET /booking/bookings (AGENT, ADMIN). NOT IN THE CONTRACT YET: the back office needs it. */
  list(): Observable<Booking[]> {
    return respond([...this.db.bookings].reverse());
  }

  /** GET /booking/cancellation-policies */
  policies(): Observable<CancellationPolicy[]> {
    return respond(this.db.cancellationPolicies);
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
    if (request.startDate < today()) {
      return fail(400, 'Choose a date that is not in the past.');
    }
    if (!this.db.cancellationPolicies.some((p) => p.id === request.cancellationPolicyId)) {
      return fail(404, 'This cancellation policy no longer exists. Choose another one.');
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
      startDate: request.startDate,
      cancellationPolicyId: request.cancellationPolicyId,
    };
    this.db.bookings.push(booking);
    return respond(booking);
  }

  /** PATCH /booking/bookings/{id}/cancel. The seats go back to the offer, and the refund is calculated. */
  cancel(id: number): Observable<Booking> {
    const booking = this.db.bookings.find((b) => b.id === id);
    if (!booking) {
      return fail(404, `Booking ${id} not found`);
    }
    if (booking.status === 'CANCELLED' || booking.status === 'COMPLETED') {
      return fail(409, 'This booking can no longer be cancelled.');
    }
    // before the status changes, because the refund depends on it
    const policy = this.db.cancellationPolicies.find((p) => p.id === booking.cancellationPolicyId);
    const paid = this.db.payments.find((p) => p.bookingId === booking.id)?.amount ?? 0;
    booking.refundAmount = policy ? refundAmount(booking, policy, paid) : 0;
    booking.status = 'CANCELLED';
    const offer = this.db.offers.find((o) => o.id === booking.offerId);
    if (offer) {
      offer.availableSeats += booking.travelers.length;
    }
    return respond(booking);
  }

  /** PATCH /booking/bookings/{id}/status (AGENT, ADMIN). After that, the client can write a review. */
  complete(id: number): Observable<Booking> {
    const booking = this.db.bookings.find((b) => b.id === id);
    if (!booking) {
      return fail(404, `Booking ${id} not found`);
    }
    if (!canComplete(booking)) {
      return fail(409, 'Only a confirmed trip that has started can be completed.');
    }
    booking.status = 'COMPLETED';
    return respond(booking);
  }

  /** POST /booking/cancellation-policies (AGENT, ADMIN) */
  createPolicy(request: PolicyRequest): Observable<CancellationPolicy> {
    const policy = { id: this.db.nextId(this.db.cancellationPolicies), ...request };
    this.db.cancellationPolicies.push(policy);
    return respond(policy);
  }

  /** PUT /booking/cancellation-policies/{id} (AGENT, ADMIN). 409 if a booking uses it. */
  updatePolicy(id: number, request: PolicyRequest): Observable<CancellationPolicy> {
    const policy = this.db.cancellationPolicies.find((p) => p.id === id);
    if (!policy) {
      return fail(404, `Cancellation policy ${id} not found`);
    }
    return this.isUsed(id) ? fail(409, POLICY_IN_USE) : respond(Object.assign(policy, request));
  }

  /** DELETE /booking/cancellation-policies/{id} (AGENT, ADMIN). 409 if a booking uses it. */
  deletePolicy(id: number): Observable<void> {
    const index = this.db.cancellationPolicies.findIndex((p) => p.id === id);
    if (index < 0) {
      return fail(404, `Cancellation policy ${id} not found`);
    }
    if (this.isUsed(id)) {
      return fail(409, POLICY_IN_USE);
    }
    this.db.cancellationPolicies.splice(index, 1);
    return respond(undefined);
  }

  private isUsed(policyId: number): boolean {
    return this.db.bookings.some((b) => b.cancellationPolicyId === policyId);
  }
}
