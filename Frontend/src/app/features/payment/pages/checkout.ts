import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { catchError, map, of, switchMap } from 'rxjs';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { ToastService } from '../../../shared/ui/toast';
import { BookingService } from '../../booking/booking.service';
import { OfferService } from '../../cataloge/offer.service';
import { PromoCode } from '../../loyalty/loyalty.models';
import { LoyaltyService } from '../../loyalty/loyalty.service';
import { PAYMENT_METHODS, PaymentMethod } from '../payment.models';
import { PaymentService } from '../payment.service';

@Component({
  selector: 'app-checkout',
  imports: [RouterLink, Icon, Empty, TndPipe],
  templateUrl: './checkout.html',
  styleUrl: './checkout.scss',
})
export class Checkout {
  private readonly bookingService = inject(BookingService);
  private readonly offerService = inject(OfferService);
  private readonly loyaltyService = inject(LoyaltyService);
  private readonly paymentService = inject(PaymentService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);

  readonly bookingId = input.required({ transform: numberAttribute });

  protected readonly methods = PAYMENT_METHODS;
  protected readonly method = signal<PaymentMethod>('CARD');
  protected readonly promo = signal<PromoCode | null>(null);
  protected readonly promoError = signal('');
  protected readonly sending = signal(false);

  /** null when there is nothing to pay */
  protected readonly data = toSignal(
    toObservable(this.bookingId).pipe(
      switchMap((id) =>
        this.bookingService.get(id).pipe(
          switchMap((booking) =>
            booking.status === 'PENDING'
              ? this.offerService.get(booking.offerId).pipe(map((offer) => ({ booking, offer })))
              : of(null),
          ),
          catchError(() => of(null)),
        ),
      ),
    ),
  );

  protected readonly discount = computed(() =>
    Math.round(((this.data()?.booking.totalPrice ?? 0) * (this.promo()?.discountPct ?? 0)) / 100),
  );
  protected readonly total = computed(
    () => (this.data()?.booking.totalPrice ?? 0) - this.discount(),
  );

  protected applyPromo(event: Event, code: string): void {
    event.preventDefault();
    this.promoError.set('');
    this.promo.set(null);
    if (!code.trim()) {
      this.promoError.set('Write a code first.');
      return;
    }
    this.loyaltyService.validate(code).subscribe({
      next: (promo) => this.promo.set(promo),
      error: (e) => this.promoError.set(e.message),
    });
  }

  protected pay(): void {
    this.sending.set(true);
    this.paymentService
      .pay({ bookingId: this.bookingId(), method: this.method(), promoCode: this.promo()?.code })
      .subscribe({
        next: (payment) => {
          this.toast.success(`Payment done. You earned ${Math.floor(payment.amount / 10)} points.`);
          this.router.navigate(['/invoices', payment.invoiceId]);
        },
        error: (e) => {
          this.sending.set(false);
          this.toast.error(e);
        },
      });
  }
}
