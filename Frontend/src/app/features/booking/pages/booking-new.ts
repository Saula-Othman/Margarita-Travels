import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { catchError, of, switchMap } from 'rxjs';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { Scene } from '../../../shared/ui/scene';
import { ToastService } from '../../../shared/ui/toast';
import { SeatsLeft } from '../../cataloge/components/seats-left';
import { OfferService } from '../../cataloge/offer.service';
import { BookingService } from '../booking.service';

@Component({
  selector: 'app-booking-new',
  imports: [ReactiveFormsModule, RouterLink, Icon, Scene, SeatsLeft, Empty, TndPipe],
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

  protected readonly form = this.fb.group({ travelers: this.fb.array([this.newTraveler()]) });
  protected readonly travelers = this.form.controls.travelers;
  /** Number of travelers, as a signal so the total follows. */
  protected readonly count = signal(1);
  protected readonly sending = signal(false);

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
    if (this.travelers.invalid) {
      this.travelers.markAllAsTouched();
      return;
    }
    this.sending.set(true);
    const travelers = this.travelers
      .getRawValue()
      .map((t) => ({ fullName: t.fullName, age: Number(t.age) }));
    this.bookingService.create({ offerId: this.offerId(), travelers }).subscribe({
      next: (booking) => this.router.navigate(['/checkout', booking.id]),
      error: (e) => {
        this.sending.set(false);
        this.toast.error(e);
      },
    });
  }
}
