import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Invoice, Payment, PaymentRequest } from './payment.models';

/** Microservice Payment. Gateway path: /payment. */
@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly db = inject(DemoDb);

  /** GET /payment/payments. NOT IN THE CONTRACT YET: the refund page needs it (AGENT, ADMIN). */
  list(): Observable<Payment[]> {
    return respond([...this.db.payments].reverse());
  }

  /** GET /payment/payments/me. NOT IN THE CONTRACT YET: "My bookings" uses it to link the invoice. */
  mine(userId: string): Observable<Payment[]> {
    return respond(this.db.payments.filter((p) => p.userId === userId));
  }

  /** POST /payment/payments. Then "payment.done" gives the loyalty points. */
  pay(request: PaymentRequest): Observable<Payment> {
    const booking = this.db.bookings.find((b) => b.id === request.bookingId);
    if (!booking || booking.status !== 'PENDING') {
      return fail(409, 'This booking is already paid or cancelled.');
    }
    const promo = this.db.promos.find((p) => p.code === request.promoCode);
    const amount = Math.round(booking.totalPrice * (1 - (promo?.discountPct ?? 0) / 100));
    const invoiceId = Math.max(...this.db.payments.map((p) => p.invoiceId)) + 1;
    const payment: Payment = {
      id: this.db.nextId(this.db.payments),
      bookingId: booking.id,
      userId: booking.userId,
      amount,
      method: request.method,
      status: 'PAID',
      invoiceId,
    };
    this.db.payments.push(payment);
    this.db.invoiceDates[invoiceId] = new Date().toISOString();
    booking.status = 'CONFIRMED';
    const points = Math.floor(amount / 10);
    const account = this.db.loyalty.find((l) => l.userId === booking.userId);
    if (account) {
      account.points += points;
    } else {
      this.db.loyalty.push({ userId: booking.userId, points });
    }
    return respond(payment);
  }

  /** POST /payment/payments/{id}/refund */
  refund(id: number): Observable<Payment> {
    const payment = this.db.payments.find((p) => p.id === id);
    if (!payment) {
      return fail(404, `Payment ${id} not found`);
    }
    payment.status = 'REFUNDED';
    return respond(payment);
  }

  /** GET /payment/invoices/{id} */
  invoice(id: number): Observable<Invoice> {
    const payment = this.db.payments.find((p) => p.invoiceId === id);
    return payment
      ? respond({ id, issuedAt: this.db.invoiceDates[id], payment })
      : fail(404, `Invoice ${id} not found`);
  }
}
