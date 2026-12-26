import { Component, computed, inject, input, output } from '@angular/core';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Confirm } from '../../../shared/ui/confirm';
import { ToastService } from '../../../shared/ui/toast';
import { Booking, CancellationPolicy } from '../booking.models';
import { BookingService } from '../booking.service';
import { refundAmount } from '../refund';

const tnd = new TndPipe();

/** Popup that shows the refund, then cancels. Open while [booking] is not null. */
@Component({
  selector: 'app-cancel-booking',
  imports: [Confirm],
  template: `
    <app-confirm
      heading="Cancel this booking?"
      [text]="text()"
      action="Cancel the booking"
      [keep]="client() ? 'Keep the booking' : 'Keep my booking'"
      [open]="!!booking()"
      (confirmed)="cancel()"
      (cancelled)="closed.emit()"
    />
  `,
})
export class CancelBooking {
  private readonly bookingService = inject(BookingService);
  private readonly toast = inject(ToastService);

  readonly booking = input.required<Booking | null>();
  readonly policies = input.required<CancellationPolicy[]>();
  /** Amount really paid, after the promo code. */
  readonly paid = input(0);
  /** Name of the client, in the back office only. Empty: the client is reading. */
  readonly client = input('');
  readonly closed = output<void>();
  readonly done = output<void>();

  protected readonly text = computed(() => {
    const booking = this.booking();
    const policy = this.policies().find((p) => p.id === booking?.cancellationPolicyId);
    const client = this.client();
    if (client) {
      return this.staffText(client, booking, policy);
    }
    if (!booking || booking.status === 'PENDING') {
      return 'You have not paid yet, so there is nothing to refund. Your seats go back on sale right away.';
    }
    const refund = policy ? refundAmount(booking, policy, this.paid()) : 0;
    return refund > 0
      ? `You will get ${tnd.transform(refund)} back (${policy!.refundPercent}% of what you paid). Your seats go back on sale right away.`
      : 'It is too late for a refund: you will not get any money back. Your seats go back on sale right away.';
  });

  private staffText(client: string, booking: Booking | null, policy?: CancellationPolicy): string {
    if (!booking || booking.status === 'PENDING') {
      return `${client} has not paid yet, so there is nothing to refund. The seats go back on sale right away.`;
    }
    const refund = policy ? refundAmount(booking, policy, this.paid()) : 0;
    return refund > 0
      ? `${client} gets ${tnd.transform(refund)} back (${policy!.refundPercent}% of the amount paid). The seats go back on sale right away.`
      : `The deadline has passed: ${client} gets no refund. The seats go back on sale right away.`;
  }

  protected cancel(): void {
    this.bookingService.cancel(this.booking()!.id).subscribe({
      next: ({ refundAmount: refund }) => {
        this.toast.success(
          refund
            ? `Booking cancelled. ${tnd.transform(refund)} will be refunded.`
            : 'Booking cancelled',
        );
        this.done.emit();
      },
      error: (e) => this.toast.error(e),
    });
    this.closed.emit();
  }
}
