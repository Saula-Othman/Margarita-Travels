import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, combineLatest, forkJoin, map, of, switchMap } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { Scene } from '../../../shared/ui/scene';
import { OfferService } from '../../cataloge/offer.service';
import { PaymentService } from '../../payment/payment.service';
import { Booking } from '../booking.models';
import { BookingService } from '../booking.service';
import { CancelBooking } from '../components/cancel-booking';
import { isRefundable, policyLabel, refundDeadline } from '../refund';

@Component({
  selector: 'app-booking-details',
  imports: [RouterLink, DatePipe, Badge, CancelBooking, Empty, Icon, Scene, TndPipe],
  templateUrl: './booking-details.html',
  styleUrl: './booking-details.scss',
})
export class BookingDetails {
  private readonly bookingService = inject(BookingService);
  private readonly offerService = inject(OfferService);
  private readonly paymentService = inject(PaymentService);
  private readonly auth = inject(AuthService);

  readonly id = input.required({ transform: numberAttribute });

  protected readonly policyLabel = policyLabel;
  protected readonly toCancel = signal<Booking | null>(null);
  /** Changes after a cancellation, to load the booking again. */
  private readonly version = signal(0);

  /** null when the booking does not exist or belongs to someone else */
  protected readonly data = toSignal(
    combineLatest([toObservable(this.id), toObservable(this.version)]).pipe(
      switchMap(([id]) => this.load(id).pipe(catchError(() => of(null)))),
    ),
  );

  protected readonly policy = computed(() => {
    const data = this.data();
    return data?.policies.find((p) => p.id === data.booking.cancellationPolicyId);
  });
  /** Last moment to be refunded, or null when it has passed. */
  protected readonly refundUntil = computed(() => {
    const policy = this.policy();
    const startDate = this.data()?.booking.startDate;
    return policy && startDate && policy.refundPercent > 0 && isRefundable(startDate, policy)
      ? refundDeadline(startDate, policy)
      : null;
  });

  private load(id: number) {
    return this.bookingService.get(id).pipe(
      switchMap((booking) =>
        booking.userId !== this.auth.userId()
          ? of(null)
          : forkJoin({
              booking: of(booking),
              // the offer may have been deleted since: the booking must still open
              offer: this.offerService.get(booking.offerId).pipe(catchError(() => of(null))),
              policies: this.bookingService.policies(),
              payment: this.paymentService
                .mine(booking.userId)
                .pipe(map((list) => list.find((p) => p.bookingId === booking.id))),
            }),
      ),
    );
  }

  protected reload(): void {
    this.version.update((v) => v + 1);
  }
}
