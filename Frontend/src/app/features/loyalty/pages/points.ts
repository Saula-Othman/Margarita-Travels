import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { Icon } from '../../../shared/ui/icon';
import { PromoCode } from '../loyalty.models';
import { LoyaltyService } from '../loyalty.service';

@Component({
  selector: 'app-points',
  imports: [RouterLink, DatePipe, DecimalPipe, Icon],
  templateUrl: './points.html',
  styleUrl: './points.scss',
})
export class Points {
  private readonly service = inject(LoyaltyService);

  protected readonly account = toSignal(this.service.account(inject(AuthService).userId()));
  protected readonly promo = signal<PromoCode | null>(null);
  protected readonly error = signal('');

  protected check(event: Event, code: string): void {
    event.preventDefault();
    this.promo.set(null);
    this.error.set('');
    if (!code.trim()) {
      this.error.set('Write a code first.');
      return;
    }
    this.service.validate(code).subscribe({
      next: (promo) => this.promo.set(promo),
      error: (e) => this.error.set(e.message),
    });
  }
}
