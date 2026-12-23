import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Empty } from '../../../shared/ui/empty';
import { Offer } from '../../cataloge/cataloge.models';
import { OfferService } from '../../cataloge/offer.service';
import { Payment } from '../../payment/payment.models';
import { PaymentService } from '../../payment/payment.service';
import { Booking, BOOKING_STATUSES, CancellationPolicy } from '../booking.models';
import { BookingService } from '../booking.service';
import { CancelBooking } from '../components/cancel-booking';

@Component({
  selector: 'app-booking-list',
  imports: [RouterLink, DatePipe, Badge, CancelBooking, Empty, TndPipe],
  templateUrl: './booking-list.html',
  styleUrl: './booking-list.scss',
})
export class BookingList {
  private readonly bookingService = inject(BookingService);
  private readonly offerService = inject(OfferService);
  private readonly paymentService = inject(PaymentService);
  private readonly auth = inject(AuthService);

  private readonly bookings = signal<Booking[] | undefined>(undefined);
  private readonly offers = signal<Offer[]>([]);
  private readonly payments = signal<Payment[]>([]);
  protected readonly policies = signal<CancellationPolicy[]>([]);
  protected readonly statuses = BOOKING_STATUSES;
  /** '' shows every booking */
  protected readonly status = signal('');
  protected readonly toCancel = signal<Booking | null>(null);

  /** Each booking with its offer and invoice, found by ID in the other services. */
  protected readonly rows = computed(() =>
    this.bookings()?.map((booking) => ({
      booking,
      offer: this.offers().find((o) => o.id === booking.offerId),
      invoiceId: this.payments().find((p) => p.bookingId === booking.id)?.invoiceId,
      names: booking.travelers.map((t) => t.fullName).join(', '),
    })),
  );

  protected readonly visible = computed(() =>
    this.rows()?.filter((row) => !this.status() || row.booking.status === this.status()),
  );
  protected readonly paid = computed(
    () => this.payments().find((p) => p.bookingId === this.toCancel()?.id)?.amount ?? 0,
  );

  constructor() {
    this.load();
  }

  protected load(): void {
    forkJoin({
      bookings: this.bookingService.mine(),
      offers: this.offerService.search(),
      payments: this.paymentService.mine(this.auth.userId()),
      policies: this.bookingService.policies(),
    }).subscribe(({ bookings, offers, payments, policies }) => {
      this.policies.set(policies);
      this.offers.set(offers);
      this.payments.set(payments);
      this.bookings.set(bookings);
    });
  }

  protected setStatus(event: Event): void {
    this.status.set((event.target as HTMLSelectElement).value);
  }
}
