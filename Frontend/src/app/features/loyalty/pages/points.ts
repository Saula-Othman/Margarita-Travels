import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { Citrus } from '../../../shared/ui/citrus';
import { PromoCode } from '../loyalty.models';
import { LoyaltyService } from '../loyalty.service';

@Component({
  selector: 'app-points',
  imports: [RouterLink, DatePipe, DecimalPipe, Citrus],
  templateUrl: './points.html',
  styleUrl: './points.scss',
})
export class Points {
  private readonly service = inject(LoyaltyService);

  protected readonly account = toSignal(this.service.account(inject(AuthService).userId()));
  /** The number runs up to the real balance, and the slice fills with it. */
  protected readonly shown = signal(0);
  protected readonly segments = computed(() => Math.floor((this.shown() % 100) / 10));
  protected readonly slices = computed(() =>
    Array.from({ length: Math.floor(this.shown() / 100) }),
  );

  protected readonly promo = signal<PromoCode | null>(null);
  protected readonly error = signal('');

  constructor() {
    let frame = 0;
    inject(DestroyRef).onDestroy(() => cancelAnimationFrame(frame));
    effect(() => {
      const points = this.account()?.points;
      if (points === undefined) return;
      if (matchMedia('(prefers-reduced-motion: reduce)').matches) {
        this.shown.set(points);
        return;
      }
      const start = performance.now();
      const tick = (time: number) => {
        const p = Math.min(1, (time - start) / 1300);
        this.shown.set(Math.round(points * (1 - (1 - p) ** 3)));
        if (p < 1) frame = requestAnimationFrame(tick);
      };
      frame = requestAnimationFrame(tick);
    });
  }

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
