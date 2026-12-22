import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Badge } from '../../../shared/ui/badge';
import { Icon } from '../../../shared/ui/icon';
import { Modal } from '../../../shared/ui/modal';
import { ToastService } from '../../../shared/ui/toast';
import { PromoCode } from '../loyalty.models';
import { LoyaltyService } from '../loyalty.service';

@Component({
  selector: 'app-promo-admin',
  imports: [ReactiveFormsModule, DatePipe, Badge, Icon, Modal],
  templateUrl: './promo-admin.html',
})
export class PromoAdmin {
  private readonly service = inject(LoyaltyService);
  private readonly toast = inject(ToastService);

  protected readonly today = new Date().toISOString().slice(0, 10);
  protected readonly promos = signal<PromoCode[]>([]);
  protected readonly formOpen = signal(false);

  protected readonly form = inject(NonNullableFormBuilder).group({
    code: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9]{3,15}$/)]],
    discountPct: [10, [Validators.required, Validators.min(1), Validators.max(90)]],
    expiresAt: ['', Validators.required],
  });

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.promos().subscribe((promos) => this.promos.set(promos));
  }

  protected statusOf(promo: PromoCode): string {
    return promo.active && new Date(promo.expiresAt) > new Date() ? 'ACTIVE' : 'EXPIRED';
  }

  protected add(): void {
    this.form.reset();
    this.formOpen.set(true);
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.service
      .createPromo({
        code: value.code.toUpperCase(),
        discountPct: value.discountPct,
        // valid until the end of the chosen day
        expiresAt: new Date(`${value.expiresAt}T23:59:59`).toISOString(),
      })
      .subscribe({
        next: () => {
          this.toast.success('Promo code created');
          this.formOpen.set(false);
          this.load();
        },
        error: (e) => this.toast.error(e),
      });
  }
}
