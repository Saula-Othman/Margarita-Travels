import { DatePipe } from '@angular/common';
import { Component, inject, input, numberAttribute } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { UserNamePipe } from '../../../shared/pipes/user-name.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { Logo } from '../../../shared/ui/logo';
import { BookingService } from '../../booking/booking.service';
import { OfferService } from '../../cataloge/offer.service';
import { PAYMENT_METHODS } from '../payment.models';
import { PaymentService } from '../payment.service';

@Component({
  selector: 'app-invoice-page',
  imports: [RouterLink, DatePipe, Badge, Empty, Icon, Logo, TndPipe, UserNamePipe],
  templateUrl: './invoice-page.html',
  styleUrl: './invoice-page.scss',
})
export class InvoicePage {
  private readonly paymentService = inject(PaymentService);
  private readonly bookingService = inject(BookingService);
  private readonly offerService = inject(OfferService);

  readonly id = input.required({ transform: numberAttribute });

  protected readonly data = toSignal(
    toObservable(this.id).pipe(
      switchMap((id) =>
        this.paymentService.invoice(id).pipe(
          switchMap((invoice) =>
            this.bookingService.get(invoice.payment.bookingId).pipe(
              switchMap((booking) =>
                forkJoin({
                  booking: of(booking),
                  // the offer may have been deleted since: the invoice must still open
                  offer: this.offerService.get(booking.offerId).pipe(catchError(() => of(null))),
                }),
              ),
              map((rest) => ({
                invoice,
                ...rest,
                method: PAYMENT_METHODS.find((m) => m.value === invoice.payment.method)!.label,
              })),
            ),
          ),
          catchError(() => of(null)),
        ),
      ),
    ),
  );

  protected print(): void {
    window.print();
  }
}
