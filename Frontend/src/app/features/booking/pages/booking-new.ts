import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { Scene } from '../../../shared/ui/scene';
import { ToastService } from '../../../shared/ui/toast';
import { SeatsLeft } from '../../cataloge/components/seats-left';
import { OfferService } from '../../cataloge/offer.service';
import { BookingService } from '../booking.service';
import { isRefundable, policyLabel, refundDeadline, today } from '../refund';

function notInThePast(control: AbstractControl<string>): ValidationErrors | null {
  return control.value && control.value < today() ? { past: true } : null;
}

@Component({
  selector: 'app-booking-new',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, Icon, Scene, SeatsLeft, Empty, TndPipe],
  templateUrl: './booking-new.html',
  styleUrl: './booking-new.scss',
})
export class BookingNew {
  private readonly offerService = inject(OfferService);
  private readonly bookingService = inject(BookingService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly offerId = input.required({ transform: numberAttribute });

  protected readonly offer = toSignal(
    toObservable(this.offerId).pipe(
      switchMap((id) => this.offerService.get(id).pipe(catchError(() => of(null)))),
    ),
  );

  protected readonly form = this.fb.group({
    startDate: ['', [Validators.required, notInThePast]],
    policyId: [0, Validators.min(1)],
    travelers: this.fb.array([this.newTraveler()]),
  });
  protected readonly travelers = this.form.controls.travelers;
  /** Number of travelers, as a signal so the total follows. */
  protected readonly count = signal(1);
  protected readonly sending = signal(false);
  protected readonly today = today();
  protected readonly policyLabel = policyLabel;

  /** The first policy is chosen when the list arrives. */
  protected readonly policies = toSignal(
    this.bookingService
      .policies()
      .pipe(tap((list) => this.form.controls.policyId.setValue(list[0]?.id ?? 0))),
    { initialValue: [] },
  );
  private readonly startDate = toSignal(this.form.controls.startDate.valueChanges, {
    initialValue: '',
  });
  private readonly policyId = toSignal(this.form.controls.policyId.valueChanges, {
    initialValue: 0,
  });

  /** What the client gets back, for the date and the policy chosen now. */
  protected readonly refund = computed(() => {
    const policy = this.policies().find((p) => p.id === this.policyId());
    const startDate = this.startDate();
    const offer = this.offer();
    if (!policy || !offer || !startDate || startDate < today()) {
      return null;
    }
    return {
      possible: isRefundable(startDate, policy) && policy.refundPercent > 0,
      until: refundDeadline(startDate, policy),
      amount: (offer.price * this.count() * policy.refundPercent) / 100,
    };
  });

  private newTraveler() {
    return this.fb.group({
      fullName: ['', Validators.required],
      age: ['', [Validators.required, Validators.min(0), Validators.max(120)]],
    });
  }

  protected add(): void {
    this.travelers.push(this.newTraveler());
    this.count.set(this.travelers.length);
  }

  protected remove(index: number): void {
    this.travelers.removeAt(index);
    this.count.set(this.travelers.length);
  }

  protected book(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.sending.set(true);
    const { startDate, policyId, travelers: rows } = this.form.getRawValue();
    const travelers = rows.map((t) => ({ fullName: t.fullName, age: Number(t.age) }));
    const request = {
      offerId: this.offerId(),
      travelers,
      startDate,
      cancellationPolicyId: policyId,
    };
    this.bookingService.create(request).subscribe({
      next: (booking) => this.router.navigate(['/checkout', booking.id]),
      error: (e) => {
        this.sending.set(false);
        this.toast.error(e);
      },
    });
  }
}
