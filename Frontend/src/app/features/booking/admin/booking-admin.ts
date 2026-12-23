import { DatePipe } from '@angular/common';
import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { UserNamePipe } from '../../../shared/pipes/user-name.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Confirm } from '../../../shared/ui/confirm';
import { Icon } from '../../../shared/ui/icon';
import { Pagination } from '../../../shared/ui/pagination';
import { ToastService } from '../../../shared/ui/toast';
import { Offer } from '../../cataloge/cataloge.models';
import { OfferService } from '../../cataloge/offer.service';
import { Payment } from '../../payment/payment.models';
import { PaymentService } from '../../payment/payment.service';
import { Booking, BOOKING_STATUSES, CancellationPolicy } from '../booking.models';
import { BookingService } from '../booking.service';
import { CancelBooking } from '../components/cancel-booking';
import { canCancel, canComplete } from '../refund';

@Component({
  selector: 'app-booking-admin',
  imports: [DatePipe, Badge, CancelBooking, Confirm, Icon, Pagination, TndPipe, UserNamePipe],
  providers: [UserNamePipe],
  templateUrl: './booking-admin.html',
  styleUrl: './booking-admin.scss',
})
export class BookingAdmin {
  private readonly bookingService = inject(BookingService);
  private readonly offerService = inject(OfferService);
  private readonly paymentService = inject(PaymentService);
  private readonly userName = inject(UserNamePipe);
  private readonly toast = inject(ToastService);

  protected readonly statuses = BOOKING_STATUSES;
  protected readonly canCancel = canCancel;
  protected readonly canComplete = canComplete;
  protected readonly pageSize = 10;

  private readonly bookings = signal<Booking[]>([]);
  private readonly offers = signal<Offer[]>([]);
  private readonly payments = signal<Payment[]>([]);
  protected readonly policies = signal<CancellationPolicy[]>([]);

  protected readonly query = signal('');
  /** '' shows every booking */
  protected readonly status = signal('');
  protected readonly found = computed(() => {
    const q = this.query().trim().toLowerCase();
    return this.bookings()
      .map((booking) => ({
        booking,
        client: this.userName.transform(booking.userId),
        offer: this.offers().find((o) => o.id === booking.offerId)?.title ?? 'Offer removed',
      }))
      .filter(
        (row) =>
          (!this.status() || row.booking.status === this.status()) &&
          `${row.booking.id} ${row.client} ${row.offer}`.toLowerCase().includes(q),
      );
  });
  protected readonly page = linkedSignal({
    source: () => `${this.query()}|${this.status()}`,
    computation: () => 1,
  });
  protected readonly visible = computed(() =>
    this.found().slice((this.page() - 1) * this.pageSize, this.page() * this.pageSize),
  );

  protected readonly toCancel = signal<Booking | null>(null);
  protected readonly toComplete = signal<Booking | null>(null);
  protected readonly paid = computed(
    () => this.payments().find((p) => p.bookingId === this.toCancel()?.id)?.amount ?? 0,
  );

  constructor() {
    this.load();
  }

  protected load(): void {
    forkJoin({
      bookings: this.bookingService.list(),
      offers: this.offerService.search(),
      payments: this.paymentService.list(),
      policies: this.bookingService.policies(),
    }).subscribe(({ bookings, offers, payments, policies }) => {
      this.offers.set(offers);
      this.payments.set(payments);
      this.policies.set(policies);
      this.bookings.set(bookings);
    });
  }

  protected complete(): void {
    this.bookingService.complete(this.toComplete()!.id).subscribe({
      next: () => {
        this.toast.success('Trip completed');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toComplete.set(null);
  }
}
