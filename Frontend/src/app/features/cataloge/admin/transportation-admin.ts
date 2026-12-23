import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Confirm } from '../../../shared/ui/confirm';
import { Icon } from '../../../shared/ui/icon';
import { Modal } from '../../../shared/ui/modal';
import { ToastService } from '../../../shared/ui/toast';
import { TRANSPORT_MODES, TransportMode, Transportation } from '../cataloge.models';
import { SeatsLeft } from '../components/seats-left';
import { DestinationService } from '../destination.service';
import { TransportationService } from '../transportation.service';

/** Same rules as the Cataloge service: two different cities, and an arrival after the departure. */
function validRoute(group: AbstractControl): ValidationErrors | null {
  const {
    departureDestinationId: from,
    arrivalDestinationId: to,
    departureTime,
    arrivalTime,
  } = group.value;
  const errors: ValidationErrors = {};
  if (Number(from) && Number(from) === Number(to)) {
    errors['sameCity'] = true;
  }
  if (departureTime && arrivalTime && arrivalTime <= departureTime) {
    errors['times'] = true;
  }
  return Object.keys(errors).length ? errors : null;
}

/** ISO date to the local format of <input type="datetime-local">. */
function toLocalInput(iso: string): string {
  const date = new Date(iso);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

@Component({
  selector: 'app-transportation-admin',
  imports: [ReactiveFormsModule, DatePipe, Icon, Modal, Confirm, SeatsLeft, TndPipe],
  templateUrl: './transportation-admin.html',
})
export class TransportationAdmin {
  private readonly service = inject(TransportationService);
  private readonly toast = inject(ToastService);

  protected readonly modes = TRANSPORT_MODES;
  protected readonly destinations = toSignal(inject(DestinationService).list(), {
    initialValue: [],
  });
  protected readonly trips = signal<Transportation[]>([]);
  protected readonly formOpen = signal(false);
  protected readonly editing = signal<Transportation | null>(null);
  protected readonly toDelete = signal<Transportation | null>(null);

  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      mode: ['PLANE' as TransportMode, Validators.required],
      company: ['', Validators.required],
      departureDestinationId: [0, Validators.min(1)],
      arrivalDestinationId: [0, Validators.min(1)],
      departureTime: ['', Validators.required],
      arrivalTime: ['', Validators.required],
      price: [0, [Validators.required, Validators.min(1)]],
      availableSeats: [0, [Validators.required, Validators.min(0)]],
    },
    { validators: validRoute },
  );

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.search().subscribe((trips) => this.trips.set(trips));
  }

  protected modeOf(mode: TransportMode) {
    return this.modes.find((m) => m.value === mode)!;
  }

  protected openForm(trip: Transportation | null): void {
    this.editing.set(trip);
    this.form.reset(
      trip
        ? {
            ...trip,
            departureDestinationId: trip.departureDestination.id,
            arrivalDestinationId: trip.arrivalDestination.id,
            departureTime: toLocalInput(trip.departureTime),
            arrivalTime: toLocalInput(trip.arrivalTime),
          }
        : {},
    );
    this.formOpen.set(true);
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const request = {
      ...value,
      departureDestinationId: Number(value.departureDestinationId),
      arrivalDestinationId: Number(value.arrivalDestinationId),
      departureTime: new Date(value.departureTime).toISOString(),
      arrivalTime: new Date(value.arrivalTime).toISOString(),
    };
    const trip = this.editing();
    (trip ? this.service.update(trip.id, request) : this.service.create(request)).subscribe({
      next: () => {
        this.toast.success(trip ? 'Trip saved' : 'Trip added');
        this.formOpen.set(false);
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
  }

  protected remove(): void {
    this.service.delete(this.toDelete()!.id).subscribe({
      next: () => {
        this.toast.success('Trip deleted');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toDelete.set(null);
  }
}
