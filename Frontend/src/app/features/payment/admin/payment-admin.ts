import { Component, inject, signal } from '@angular/core';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { UserNamePipe } from '../../../shared/pipes/user-name.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Confirm } from '../../../shared/ui/confirm';
import { ToastService } from '../../../shared/ui/toast';
import { PAYMENT_METHODS, Payment, PaymentMethod } from '../payment.models';
import { PaymentService } from '../payment.service';

@Component({
  selector: 'app-payment-admin',
  imports: [Badge, Confirm, TndPipe, UserNamePipe],
  templateUrl: './payment-admin.html',
})
export class PaymentAdmin {
  private readonly service = inject(PaymentService);
  private readonly toast = inject(ToastService);

  protected readonly payments = signal<Payment[]>([]);
  protected readonly toRefund = signal<Payment | null>(null);

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.list().subscribe((payments) => this.payments.set(payments));
  }

  protected labelOf(method: PaymentMethod): string {
    return PAYMENT_METHODS.find((m) => m.value === method)!.label;
  }

  protected refund(): void {
    this.service.refund(this.toRefund()!.id).subscribe({
      next: () => {
        this.toast.success('Payment refunded');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toRefund.set(null);
  }
}
